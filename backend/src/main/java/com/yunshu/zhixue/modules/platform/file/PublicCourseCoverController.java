package com.yunshu.zhixue.modules.platform.file;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

/**
 * 课程封面是公开课程元数据，允许未登录的 img / 分享页直接访问；
 * 这里只对 course_cover 类别签发短期跳转，不暴露其他私有文件。
 */
@Tag(name = "公开课程封面")
@RestController
@RequestMapping("/api/v1/course-covers")
@RequiredArgsConstructor
public class PublicCourseCoverController {

    private static final Set<String> ALLOWED_COVER_HOSTS = Set.of(
            "hdslb.com", "bilibili.com", "biliimg.com");
    private static final int MAX_COVER_BYTES = 8 * 1024 * 1024;

    private final FileAssetMapper fileAssetMapper;
    private final S3StorageService storage;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Operation(summary = "获取课程封面")
    @GetMapping("/{id}")
    public ResponseEntity<Void> cover(@PathVariable Long id) {
        FileAsset asset = fileAssetMapper.selectById(id);
        if (asset == null || !"course_cover".equals(asset.getCategory())) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "课程封面不存在");
        }
        String url = storage.presignedGetUrl(asset.getStoragePath());
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(url))
                .build();
    }

    /**
     * 代理 B 站封面：B 站 CDN 会校验 Referer，浏览器直连会被 403。
     * 仅允许 B 站图片域名，避免把接口变成任意 URL 代理。
     */
    @Operation(summary = "代理 B 站课程封面")
    @GetMapping("/external")
    public ResponseEntity<byte[]> externalCover(@RequestParam("url") String url) {
        URI uri = allowedCoverUri(url);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(8))
                .header("Referer", "https://www.bilibili.com/")
                .header("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                                + "(KHTML, like Gecko) Chrome/124.0 Safari/537.36")
                .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != HttpStatus.OK.value()) {
                response.body().close();
                throw BusinessException.unavailable(
                        ErrorCode.FILE_DOWNLOAD_FAILED, "封面加载失败");
            }
            if (!isAllowedHost(response.uri().getHost())) {
                response.body().close();
                throw BusinessException.badRequest(
                        ErrorCode.VALIDATION_ERROR, "封面地址不允许");
            }
            String contentType = response.headers()
                    .firstValue(HttpHeaders.CONTENT_TYPE).orElse("");
            if (!contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
                response.body().close();
                throw BusinessException.badRequest(
                        ErrorCode.FILE_DOWNLOAD_FAILED, "封面格式不支持");
            }
            long contentLength = response.headers()
                    .firstValueAsLong(HttpHeaders.CONTENT_LENGTH).orElse(-1L);
            if (contentLength > MAX_COVER_BYTES) {
                response.body().close();
                throw BusinessException.badRequest(
                        ErrorCode.FILE_TOO_LARGE, "封面文件过大");
            }
            byte[] body;
            try (InputStream input = response.body()) {
                body = input.readNBytes(MAX_COVER_BYTES + 1);
            }
            if (body.length == 0 || body.length > MAX_COVER_BYTES) {
                throw BusinessException.unavailable(
                        ErrorCode.FILE_DOWNLOAD_FAILED, "封面加载失败");
            }
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, contentType)
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(1))
                            .cachePublic()
                            .immutable())
                    .body(body);
        } catch (IOException ex) {
            throw BusinessException.unavailable(
                    ErrorCode.FILE_DOWNLOAD_FAILED, "封面加载失败");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw BusinessException.unavailable(
                    ErrorCode.FILE_DOWNLOAD_FAILED, "封面加载失败");
        }
    }

    private URI allowedCoverUri(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "封面地址不能为空");
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            boolean http = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            int port = uri.getPort();
            boolean defaultPort = port == -1 || port == 80 || port == 443;
            if (!http || uri.getUserInfo() != null || !defaultPort
                    || !isAllowedHost(uri.getHost())) {
                throw BusinessException.badRequest(
                        ErrorCode.VALIDATION_ERROR, "封面地址不允许");
            }
            return uri;
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "封面地址不合法");
        }
    }

    private boolean isAllowedHost(String rawHost) {
        if (!StringUtils.hasText(rawHost)) {
            return false;
        }
        String host = rawHost.toLowerCase(Locale.ROOT);
        return ALLOWED_COVER_HOSTS.stream()
                .anyMatch(suffix -> host.equals(suffix) || host.endsWith("." + suffix));
    }
}