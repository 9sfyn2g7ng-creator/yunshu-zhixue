package com.yunshu.zhixue.modules.content.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.content.dto.BilibiliPreviewResponse;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.platform.file.FileAssetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 读取 B 站公开视频信息，供后台新增课程时一键填充。
 * 只做读取和封面转存，不自动决定阶段、难度、必修、排序和标签。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BilibiliCourseService {

    private static final String VIEW_API = "https://api.bilibili.com/x/web-interface/view";
    private static final String BILIBILI_HOME = "https://www.bilibili.com/";
    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0 Safari/537.36";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(4);
    private static final Duration API_TIMEOUT = Duration.ofSeconds(8);
    private static final long MAX_COVER_BYTES = 5L * 1024 * 1024;
    private static final int MAX_NAME_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;
    private static final int MAX_UP_NAME_LENGTH = 100;
    private static final int MAX_COVER_URL_LENGTH = 500;

    private static final Set<String> VIDEO_HOSTS = Set.of("bilibili.com", "b23.tv", "bili2233.cn");
    private static final Set<String> COVER_HOSTS = Set.of("hdslb.com", "bilibili.com", "biliimg.com");
    private static final Pattern BVID_PATTERN = Pattern.compile("(?i)BV[0-9A-Za-z]{10}");
    private static final Pattern AID_PATTERN = Pattern.compile("(?i)(?:^|[/?&=])av(\\d+)");

    private final ObjectMapper objectMapper;
    private final FileAssetService fileAssetService;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public BilibiliPreviewResponse preview(String rawUrl, AuthPrincipal principal) {
        VideoRef ref = resolve(rawUrl);
        JsonNode data = fetchVideo(ref);

        String bvid = text(data, "bvid");
        String canonicalUrl = StringUtils.hasText(bvid)
                ? "https://www.bilibili.com/video/" + bvid
                : "https://www.bilibili.com/video/av" + data.path("aid").asLong();
        List<String> warnings = new ArrayList<>();

        String name = truncate(text(data, "title"), MAX_NAME_LENGTH,
                "课程名称超过 " + MAX_NAME_LENGTH + " 字，已截断", warnings);
        String description = truncate(text(data, "desc"), MAX_DESCRIPTION_LENGTH,
                "课程简介超过 " + MAX_DESCRIPTION_LENGTH + " 字，已截断", warnings);
        String upName = truncate(text(data, "owner", "name"), MAX_UP_NAME_LENGTH,
                "UP 主名称超过 " + MAX_UP_NAME_LENGTH + " 字，已截断", warnings);

        Cover cover = storeCover(text(data, "pic"), bvid, principal, warnings);
        String category = text(data, "tname");
        if (StringUtils.hasText(category)) {
            warnings.add("B 站分区：" + category + "，未自动加入课程标签");
        }
        warnings.add("所属阶段、难度、是否必修、排序、标签仍需手动确认");

        return new BilibiliPreviewResponse(
                canonicalUrl,
                bvid,
                name,
                description,
                upName,
                cover.externalUrl(),
                cover.fileId() == null ? null : String.valueOf(cover.fileId()),
                cover.imageUrl(),
                durationSeconds(data),
                videoCount(data),
                category,
                warnings);
    }

    private VideoRef resolve(String rawUrl) {
        String input = rawUrl == null ? "" : rawUrl.trim();
        if (input.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "请输入 B 站链接");
        }

        String bvid = findBvid(input);
        if (bvid != null) {
            return new VideoRef(bvid, null);
        }
        Long aid = findAid(input);
        if (aid != null) {
            return new VideoRef(null, aid);
        }

        URI uri = parseUri(input);
        if (!isAllowedHost(uri.getHost(), VIDEO_HOSTS)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "仅支持 B 站视频链接、b23.tv 短链或 BV / av 号");
        }

        if (isShortHost(uri.getHost())) {
            URI resolved = followRedirect(uri);
            bvid = findBvid(resolved.toString());
            if (bvid != null) {
                return new VideoRef(bvid, null);
            }
            aid = findAid(resolved.toString());
            if (aid != null) {
                return new VideoRef(null, aid);
            }
        }

        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                "无法识别 B 站视频，请粘贴视频页链接或 BV 号");
    }

    private JsonNode fetchVideo(VideoRef ref) {
        String query = ref.bvid() != null
                ? "bvid=" + URLEncoder.encode(ref.bvid(), StandardCharsets.UTF_8)
                : "aid=" + ref.aid();
        HttpRequest request = HttpRequest.newBuilder(URI.create(VIEW_API + "?" + query))
                .timeout(API_TIMEOUT)
                .header(HttpHeaders.USER_AGENT, USER_AGENT)
                .header(HttpHeaders.REFERER, BILIBILI_HOME)
                .header(HttpHeaders.ACCEPT, "application/json, text/plain, */*")
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != HttpStatus.OK.value()) {
                throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                        "B 站接口暂时不可用，请稍后重试");
            }
            JsonNode root = objectMapper.readTree(response.body());
            int code = root.path("code").asInt(-1);
            if (code != 0) {
                String message = root.path("message").asText("");
                if (code == -400) {
                    throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                            "B 站链接无效，请检查 BV 号或视频地址");
                }
                if (code == -404 || code == 62002 || code == 62004 || code == 62012) {
                    throw BusinessException.notFound(ErrorCode.NOT_FOUND,
                            "视频不存在、已下架或不可见");
                }
                log.warn("Bilibili view api failed code={} message={}", code, message);
                throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                        "B 站信息读取失败" + (message.isBlank() ? "" : "：" + message));
            }
            JsonNode data = root.path("data");
            if (data.isMissingNode() || data.isNull()) {
                throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                        "B 站未返回视频信息");
            }
            return data;
        } catch (IOException ex) {
            log.warn("Bilibili view api request failed: {}", ex.getMessage());
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "B 站接口连接失败，请稍后重试");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "B 站接口请求被中断");
        }
    }

    private Cover storeCover(String rawPic, String bvid, AuthPrincipal principal, List<String> warnings) {
        if (!StringUtils.hasText(rawPic)) {
            return Cover.empty();
        }
        String url = rawPic.startsWith("//") ? "https:" + rawPic : rawPic.trim();
        if (url.startsWith("http://")) {
            url = "https://" + url.substring("http://".length());
        }
        String fallbackUrl = url.length() <= MAX_COVER_URL_LENGTH ? url : null;

        try {
            URI uri = URI.create(url);
            if (!isAllowedHost(uri.getHost(), COVER_HOSTS)) {
                warnings.add("封面地址不是 B 站图片域名，未自动转存");
                return new Cover(fallbackUrl, null, null);
            }
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(API_TIMEOUT)
                    .header(HttpHeaders.USER_AGENT, USER_AGENT)
                    .header(HttpHeaders.REFERER, BILIBILI_HOME)
                    .header(HttpHeaders.ACCEPT, "image/avif,image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream input = response.body()) {
                if (response.statusCode() != HttpStatus.OK.value()) {
                    warnings.add("封面下载失败，已回退为 B 站外链");
                    return new Cover(fallbackUrl, null, null);
                }
                String contentType = response.headers()
                        .firstValue(HttpHeaders.CONTENT_TYPE).orElse("")
                        .toLowerCase(Locale.ROOT);
                int semicolon = contentType.indexOf(';');
                if (semicolon >= 0) {
                    contentType = contentType.substring(0, semicolon).trim();
                }
                if (!contentType.startsWith("image/")) {
                    warnings.add("封面不是图片格式，已回退为 B 站外链");
                    return new Cover(fallbackUrl, null, null);
                }
                long contentLength = response.headers()
                        .firstValueAsLong(HttpHeaders.CONTENT_LENGTH).orElse(-1L);
                if (contentLength > MAX_COVER_BYTES) {
                    warnings.add("封面超过 5MB，已回退为 B 站外链");
                    return new Cover(fallbackUrl, null, null);
                }
                byte[] bytes = input.readNBytes((int) MAX_COVER_BYTES + 1);
                if (bytes.length == 0 || bytes.length > MAX_COVER_BYTES) {
                    warnings.add("封面下载失败，已回退为 B 站外链");
                    return new Cover(fallbackUrl, null, null);
                }
                String extension = extensionForMime(contentType);
                if (extension == null) {
                    warnings.add("封面格式暂不支持转存，已回退为 B 站外链");
                    return new Cover(fallbackUrl, null, null);
                }
                String originalName = (StringUtils.hasText(bvid) ? bvid : "bilibili-cover")
                        + "." + extension;
                FileAssetResponse asset = fileAssetService.storeBytes(
                        principal, "course_cover", originalName, contentType, bytes);
                return new Cover(null, Long.valueOf(asset.id()),
                        "/api/v1/course-covers/" + asset.id());
            }
        } catch (BusinessException ex) {
            log.warn("Bilibili cover store failed bvid={} reason={}", bvid, ex.getMessage());
            warnings.add("封面转存失败，已回退为 B 站外链");
        } catch (IOException ex) {
            log.warn("Bilibili cover download failed bvid={} reason={}", bvid, ex.getMessage());
            warnings.add("封面下载失败，已回退为 B 站外链");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            warnings.add("封面下载被中断，已回退为 B 站外链");
        }
        return new Cover(fallbackUrl, null, null);
    }

    private URI followRedirect(URI uri) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(API_TIMEOUT)
                .header(HttpHeaders.USER_AGENT, USER_AGENT)
                .GET()
                .build();
        try {
            HttpResponse<Void> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.discarding());
            return response.uri();
        } catch (IOException ex) {
            log.warn("Bilibili short link resolve failed: {}", ex.getMessage());
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "B 站短链解析失败，请改用完整视频链接");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "B 站短链解析被中断");
        }
    }

    private int durationSeconds(JsonNode data) {
        int duration = Math.max(data.path("duration").asInt(0), 0);
        JsonNode pages = data.path("pages");
        if (pages.isArray() && !pages.isEmpty()) {
            int sum = 0;
            for (JsonNode page : pages) {
                sum += Math.max(page.path("duration").asInt(0), 0);
            }
            if (sum > 0) {
                duration = sum;
            }
        }
        return duration;
    }

    private int videoCount(JsonNode data) {
        int count = data.path("videos").asInt(0);
        JsonNode pages = data.path("pages");
        if (count <= 0 && pages.isArray()) {
            count = pages.size();
        }
        return Math.max(count, 0);
    }

    private String text(JsonNode node, String... fields) {
        JsonNode current = node;
        for (String field : fields) {
            if (current == null || current.isNull()) {
                return null;
            }
            current = current.get(field);
        }
        return current == null || current.isNull() ? null : current.asText();
    }

    private String truncate(String value, int maxLength, String warning, List<String> warnings) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLength) {
            return value;
        }
        warnings.add(warning);
        return value.substring(0, maxLength);
    }

    private String findBvid(String value) {
        Matcher matcher = BVID_PATTERN.matcher(value);
        return matcher.find() ? matcher.group() : null;
    }

    private Long findAid(String value) {
        Matcher matcher = AID_PATTERN.matcher(value);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Long.parseLong(matcher.group(1));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private URI parseUri(String input) {
        try {
            URI uri = URI.create(input.contains("://") ? input : "https://" + input);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                throw new IllegalArgumentException("unsupported scheme");
            }
            return uri;
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "B 站链接格式不正确");
        }
    }

    private boolean isShortHost(String host) {
        return host != null && host.toLowerCase(Locale.ROOT).endsWith("b23.tv");
    }

    private boolean isAllowedHost(String rawHost, Set<String> allowed) {
        if (!StringUtils.hasText(rawHost)) {
            return false;
        }
        String host = rawHost.toLowerCase(Locale.ROOT);
        return allowed.stream()
                .anyMatch(suffix -> host.equals(suffix) || host.endsWith("." + suffix));
    }

    private String extensionForMime(String mimeType) {
        return switch (mimeType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> null;
        };
    }

    private record VideoRef(String bvid, Long aid) {
    }

    private record Cover(String externalUrl, Long fileId, String imageUrl) {
        static Cover empty() {
            return new Cover(null, null, null);
        }
    }
}