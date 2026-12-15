package com.yunshu.zhixue.modules.platform.file;

import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.config.AppProperties;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;

/**
 * 服务端生成文件的统一入库与签名下载：导出 CSV 等由服务端生成的内容，
 * 统一写入 file_asset（category=other）并返回短期签名 URL。
 */
@Service
@RequiredArgsConstructor
public class ExportFileService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy/MM");
    private static final DateTimeFormatter OBJECT_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final FileAssetMapper fileAssetMapper;
    private final S3StorageService storage;
    private final AppProperties properties;

    public FileAssetResponse store(AuthPrincipal principal, String originalName, String mimeType,
                                   String extension, byte[] content) {
        return storeAsset("other", principal.id(), null, originalName, mimeType, extension, content);
    }

    /**
     * 服务端生成、归属于学员的文件（如面试报告 PDF）。
     */
    public FileAssetResponse storeForStudent(Long studentId, String category, String originalName,
                                             String mimeType, String extension, byte[] content) {
        return storeAsset(category, studentId, null, originalName, mimeType, extension, content);
    }

    private FileAssetResponse storeAsset(String category, Long studentId, Long adminUserId,
                                         String originalName, String mimeType,
                                         String extension, byte[] content) {
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        String objectName = "export-" + now.format(OBJECT_STAMP)
                + "-" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
        String storagePath = "export/" + LocalDate.now(TimeUtil.SHANGHAI).format(MONTH)
                + "/" + objectName;
        storage.upload(storagePath, content, mimeType);

        FileAsset asset = new FileAsset();
        asset.setCategory(category);
        asset.setStoragePath(storagePath);
        asset.setOriginalName(truncate(originalName, 255));
        asset.setMimeType(mimeType);
        asset.setSizeBytes((long) content.length);
        asset.setSha256(sha256(content));
        asset.setAccessScope("private");
        asset.setStudentId(studentId);
        asset.setAdminUserId(adminUserId);
        fileAssetMapper.insert(asset);

        OffsetDateTime expiresAt = OffsetDateTime.now(TimeUtil.SHANGHAI)
                .plus(properties.getStorage().getPresignTtl());
        return new FileAssetResponse(
                String.valueOf(asset.getId()),
                asset.getCategory(),
                asset.getOriginalName(),
                mimeType,
                content.length,
                asset.getAccessScope(),
                storage.presignedGetUrl(storagePath),
                expiresAt);
    }

    private String truncate(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 计算失败", ex);
        }
    }
}