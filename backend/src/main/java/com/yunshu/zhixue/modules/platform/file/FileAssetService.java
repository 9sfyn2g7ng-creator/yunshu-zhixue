package com.yunshu.zhixue.modules.platform.file;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.config.AppProperties;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传：类别 / 类型 / 大小校验，S3 兼容存储，返回短期签名 URL。
 */
@Service
@RequiredArgsConstructor
public class FileAssetService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy/MM");

    private static final Set<String> IMAGE_MIME = Set.of(
            "image/jpeg", "image/png", "image/webp");
    private static final Set<String> QUESTION_IMAGE_MIME = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");
    private static final Set<String> XLSX_MIME = Set.of(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/octet-stream");

    private static final Map<String, String> EXTENSION_BY_MIME = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx");

    private static final Map<String, Rule> RULES = Map.of(
            "avatar", new Rule(IMAGE_MIME, Set.of("jpg", "jpeg", "png", "webp"), 2L * 1024 * 1024, true, false),
            "course_cover", new Rule(IMAGE_MIME, Set.of("jpg", "jpeg", "png", "webp"),
                    5L * 1024 * 1024, false, true),
            "question_image", new Rule(QUESTION_IMAGE_MIME, Set.of("jpg", "jpeg", "png", "webp", "gif"),
                    5L * 1024 * 1024, false, true),
            "import_file", new Rule(XLSX_MIME, Set.of("xlsx"), 5L * 1024 * 1024, false, true)
    );

    private final FileAssetMapper fileAssetMapper;
    private final S3StorageService storage;
    private final AppProperties properties;

    public FileAssetResponse upload(AuthPrincipal principal, String category, MultipartFile file) {
        Rule rule = requireRule(principal, category);
        if (file == null || file.isEmpty()) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "请选择要上传的文件");
        }
        if (file.getSize() > rule.maxBytes()) {
            throw BusinessException.unprocessable(ErrorCode.FILE_TOO_LARGE,
                    "文件大小超出限制：" + (rule.maxBytes() / 1024 / 1024) + "MB");
        }

        String originalName = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        if (!rule.extensions().contains(extensionOf(originalName))) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "不支持的文件扩展名");
        }
        String mimeType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        if (!rule.mimeTypes().contains(mimeType)) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "不支持的文件类型");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw BusinessException.badRequest(ErrorCode.FILE_INVALID, "文件读取失败，请重试");
        }
        return store(principal, category, rule, originalName, mimeType, bytes);
    }

    /**
     * 服务端生成的文件（如 B 站封面转存）与普通上传共用校验和存储逻辑。
     */
    public FileAssetResponse storeBytes(AuthPrincipal principal, String category, String originalName,
                                        String mimeType, byte[] bytes) {
        Rule rule = requireRule(principal, category);
        if (bytes == null || bytes.length == 0) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "文件内容为空");
        }
        if (bytes.length > rule.maxBytes()) {
            throw BusinessException.unprocessable(ErrorCode.FILE_TOO_LARGE,
                    "文件大小超出限制：" + (rule.maxBytes() / 1024 / 1024) + "MB");
        }
        if (mimeType == null || !rule.mimeTypes().contains(mimeType)) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "不支持的文件类型");
        }

        String name = originalName == null || originalName.isBlank() ? "file" : originalName.trim();
        if (!rule.extensions().contains(extensionOf(name))) {
            String extension = EXTENSION_BY_MIME.get(mimeType);
            if (extension == null || !rule.extensions().contains(extension)) {
                throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "不支持的文件扩展名");
            }
            int dot = name.lastIndexOf('.');
            name = (dot > 0 ? name.substring(0, dot) : name) + "." + extension;
        }
        return store(principal, category, rule, name, mimeType, bytes);
    }

    private Rule requireRule(AuthPrincipal principal, String category) {
        Rule rule = RULES.get(category);
        if (rule == null) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID,
                    "不支持的文件类别，或该类别只能由服务端生成");
        }
        boolean allowed = principal.isAdmin() ? rule.adminAllowed() : rule.studentAllowed();
        if (!allowed) {
            throw BusinessException.forbidden(ErrorCode.FORBIDDEN, "当前角色不能上传该类别文件");
        }
        return rule;
    }

    private FileAssetResponse store(AuthPrincipal principal, String category, Rule rule,
                                    String originalName, String mimeType, byte[] bytes) {
        String storagePath = category + "/" + LocalDate.now(TimeUtil.SHANGHAI).format(MONTH)
                + "/" + UUID.randomUUID().toString().replace("-", "") + "." + extensionOf(originalName);
        storage.upload(storagePath, bytes, mimeType);

        FileAsset asset = new FileAsset();
        asset.setCategory(category);
        asset.setStoragePath(storagePath);
        asset.setOriginalName(originalName.length() > 255 ? originalName.substring(0, 255) : originalName);
        asset.setMimeType(mimeType);
        asset.setSizeBytes((long) bytes.length);
        asset.setSha256(sha256(bytes));
        asset.setAccessScope("course_cover".equals(category) ? "public" : "private");
        if (principal.isAdmin()) {
            asset.setAdminUserId(principal.id());
        } else {
            asset.setStudentId(principal.id());
        }
        fileAssetMapper.insert(asset);

        OffsetDateTime expiresAt = OffsetDateTime.now(TimeUtil.SHANGHAI)
                .plus(properties.getStorage().getPresignTtl());
        return new FileAssetResponse(
                String.valueOf(asset.getId()),
                category,
                asset.getOriginalName(),
                mimeType,
                (long) bytes.length,
                asset.getAccessScope(),
                storage.presignedGetUrl(storagePath),
                expiresAt);
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 计算失败", ex);
        }
    }

    private record Rule(Set<String> mimeTypes, Set<String> extensions, long maxBytes,
                        boolean studentAllowed, boolean adminAllowed) {
    }
}