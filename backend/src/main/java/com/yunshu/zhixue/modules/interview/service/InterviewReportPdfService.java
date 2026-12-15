package com.yunshu.zhixue.modules.interview.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.config.AppProperties;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportPdfResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportStatusResponse;
import com.yunshu.zhixue.modules.interview.entity.InterviewReport;
import com.yunshu.zhixue.modules.interview.mapper.InterviewReportMapper;
import com.yunshu.zhixue.modules.platform.file.ExportFileService;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * 面试报告 PDF：首次下载生成并写入 file_asset(report_pdf)，后续复用文件、每次重新签发短期 URL。
 */
@Service
@RequiredArgsConstructor
public class InterviewReportPdfService {

    private final InterviewSessionService sessionService;
    private final InterviewReportMapper reportMapper;
    private final FileAssetMapper fileAssetMapper;
    private final S3StorageService storage;
    private final ExportFileService exportFileService;
    private final InterviewReportPdfRenderer renderer;
    private final SystemSettingService systemSettingService;
    private final AppProperties properties;

    @Transactional
    public InterviewReportPdfResponse download(Long studentId, Long sessionId) {
        InterviewReportStatusResponse status = sessionService.report(studentId, sessionId);
        if ("generating".equals(status.status())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_REPORT_NOT_READY, "报告正在生成中");
        }
        if (!"completed".equals(status.status()) || status.report() == null) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_REPORT_FAILED, "报告尚未生成完成");
        }

        InterviewReport report = reportMapper.selectOne(new LambdaQueryWrapper<InterviewReport>()
                .eq(InterviewReport::getSessionId, sessionId));
        if (report == null) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_REPORT_FAILED, "报告尚未生成完成");
        }

        if (report.getPdfFileId() != null) {
            FileAsset asset = fileAssetMapper.selectById(report.getPdfFileId());
            if (asset != null) {
                incrementDownload(report);
                return sign(asset);
            }
        }

        byte[] pdf = renderer.render(status.report(), systemSettingService.platformName());
        String fileName = "AI面试报告-" + report.getReportNo() + ".pdf";
        FileAssetResponse stored = exportFileService.storeForStudent(studentId, "report_pdf",
                fileName, "application/pdf", "pdf", pdf);
        report.setPdfFileId(Long.valueOf(stored.id()));
        incrementDownload(report);
        return new InterviewReportPdfResponse(stored.id(), stored.signedUrl(), stored.expiresAt());
    }

    private InterviewReportPdfResponse sign(FileAsset asset) {
        String url = storage.presignedGetUrl(asset.getStoragePath());
        OffsetDateTime expiresAt = OffsetDateTime.now(TimeUtil.SHANGHAI)
                .plus(properties.getStorage().getPresignTtl());
        return new InterviewReportPdfResponse(String.valueOf(asset.getId()), url, expiresAt);
    }

    private void incrementDownload(InterviewReport report) {
        int current = report.getDownloadCount() == null ? 0 : report.getDownloadCount();
        report.setDownloadCount(current + 1);
        reportMapper.updateById(report);
    }
}