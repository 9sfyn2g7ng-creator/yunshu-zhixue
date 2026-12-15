package com.yunshu.zhixue.modules.content.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.mapper.ContentQueryMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.row.ContentOptionRows.CourseOption;
import com.yunshu.zhixue.modules.content.mapper.row.ContentOptionRows.StageOption;
import com.yunshu.zhixue.modules.content.service.CourseExcelService.CourseImportRow;
import com.yunshu.zhixue.modules.content.service.CourseExcelService.ParseResult;
import com.yunshu.zhixue.modules.content.service.CourseExcelService.RowError;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.platform.file.ExportFileService;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportBatchResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportErrorRowResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportResultResponse;
import com.yunshu.zhixue.modules.platform.imports.entity.ImportBatch;
import com.yunshu.zhixue.modules.platform.imports.entity.ImportErrorRow;
import com.yunshu.zhixue.modules.platform.imports.mapper.ImportBatchMapper;
import com.yunshu.zhixue.modules.platform.imports.mapper.ImportErrorRowMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseImportService {

    public static final String TYPE_COURSE = "course";
    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final CourseExcelService excelService;
    private final CourseMapper courseMapper;
    private final ContentQueryMapper queryMapper;
    private final ImportBatchMapper importBatchMapper;
    private final ImportErrorRowMapper importErrorRowMapper;
    private final FileAssetMapper fileAssetMapper;
    private final S3StorageService storage;
    private final ExportFileService exportFileService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public byte[] template() {
        return excelService.template();
    }

    public ImportResultResponse importFile(Long fileId, AuthPrincipal principal,
                                           HttpServletRequest httpRequest) {
        FileAsset file = requireImportFile(fileId);
        byte[] content = storage.download(file.getStoragePath());

        ImportBatch batch = new ImportBatch();
        batch.setImportType(TYPE_COURSE);
        batch.setStatus("running");
        batch.setFileId(fileId);
        batch.setTotalRows(0);
        batch.setSuccessRows(0);
        batch.setErrorRows(0);
        batch.setCreatedBy(principal.id());
        batch.setStartedAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        importBatchMapper.insert(batch);

        try {
            Set<Long> stageIds = queryMapper.selectStageOptions().stream()
                    .map(StageOption::getId).collect(Collectors.toSet());
            Set<String> existingNameKeys = queryMapper.selectCourseOptions().stream()
                    .map(option -> CourseExcelService.nameKey(option.getStageId(), option.getName()))
                    .collect(Collectors.toCollection(HashSet::new));
            ParseResult parsed = excelService.parse(content, stageIds, existingNameKeys);

            batch.setTotalRows(parsed.totalRows());
            batch.setSuccessRows(parsed.rows().size());
            batch.setErrorRows(parsed.errors().size());
            batch.setFinishedAt(LocalDateTime.now(TimeUtil.SHANGHAI));

            if (parsed.fatalMessage() != null) {
                batch.setStatus("failed");
                importBatchMapper.updateById(batch);
                audit(principal, batch, httpRequest);
                return new ImportResultResponse(toBatchResponse(batch, parsed.fatalMessage()), List.of());
            }

            for (CourseImportRow row : parsed.rows()) {
                Course course = new Course();
                course.setStageId(row.stageId());
                course.setName(row.name());
                course.setDescription(row.description());
                course.setBilibiliUrl(row.bilibiliUrl());
                course.setBvid(row.bvid());
                course.setDurationSeconds(row.durationSeconds());
                course.setVideoCount(row.videoCount());
                course.setUpName(row.upName());
                course.setDifficulty(row.difficulty());
                course.setTagsJson(row.tagsJson());
                course.setIsRequired(row.isRequired());
                course.setSortOrder(row.sortOrder());
                course.setStatus("draft");
                course.setCreatedBy(principal.id());
                course.setUpdatedBy(principal.id());
                courseMapper.insert(course);
            }

            for (RowError error : parsed.errors()) {
                ImportErrorRow row = new ImportErrorRow();
                row.setBatchId(batch.getId());
                row.setRowNo(error.rowNo());
                row.setErrorsJson(writeJson(error.errors()));
                row.setRawDataJson(error.rawData());
                importErrorRowMapper.insert(row);
            }

            String message;
            if (parsed.errors().isEmpty()) {
                batch.setStatus("succeeded");
                message = "导入完成，共 " + parsed.rows().size() + " 门课程已保存为草稿";
            } else if (!parsed.rows().isEmpty()) {
                batch.setStatus("partial");
                message = "部分行导入失败：成功 " + parsed.rows().size()
                        + " 门，失败 " + parsed.errors().size() + " 行";
            } else {
                batch.setStatus("failed");
                message = "导入失败：所有数据行均未通过校验";
            }

            if (!parsed.errors().isEmpty()) {
                var stored = exportFileService.store(
                        principal,
                        "导入错误_课程_" + LocalDateTime.now(TimeUtil.SHANGHAI).format(STAMP) + ".xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "xlsx",
                        excelService.errorReport(parsed.errors()));
                batch.setErrorReportFileId(Long.valueOf(stored.id()));
            }

            importBatchMapper.updateById(batch);
            audit(principal, batch, httpRequest);
            return new ImportResultResponse(
                    toBatchResponse(batch, message),
                    parsed.errors().stream().map(this::toErrorResponse).toList());
        } catch (RuntimeException ex) {
            log.error("Course import failed, batchId={}", batch.getId(), ex);
            batch.setStatus("failed");
            batch.setFinishedAt(LocalDateTime.now(TimeUtil.SHANGHAI));
            importBatchMapper.updateById(batch);
            audit(principal, batch, httpRequest);
            return new ImportResultResponse(toBatchResponse(batch, "导入失败，请检查文件内容"),
                    List.of());
        }
    }

    private FileAsset requireImportFile(Long fileId) {
        FileAsset file = fileAssetMapper.selectById(fileId);
        if (file == null || !"import_file".equals(file.getCategory())) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "请先上传 .xlsx 导入文件");
        }
        String name = file.getOriginalName() == null ? "" : file.getOriginalName().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".xlsx")) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID, "只支持 .xlsx 文件");
        }
        if (file.getSizeBytes() != null && file.getSizeBytes() > MAX_FILE_BYTES) {
            throw BusinessException.unprocessable(ErrorCode.FILE_TOO_LARGE, "导入文件不能超过 5MB");
        }
        return file;
    }

    private ImportBatchResponse toBatchResponse(ImportBatch batch, String message) {
        String errorReportUrl = null;
        if (batch.getErrorReportFileId() != null) {
            FileAsset file = fileAssetMapper.selectById(batch.getErrorReportFileId());
            if (file != null) {
                errorReportUrl = storage.presignedGetUrl(file.getStoragePath());
            }
        }
        return new ImportBatchResponse(
                String.valueOf(batch.getId()),
                batch.getImportType(),
                batch.getStatus(),
                batch.getTotalRows() == null ? 0 : batch.getTotalRows(),
                batch.getSuccessRows() == null ? 0 : batch.getSuccessRows(),
                batch.getErrorRows() == null ? 0 : batch.getErrorRows(),
                batch.getErrorReportFileId() == null ? null : String.valueOf(batch.getErrorReportFileId()),
                errorReportUrl,
                message,
                TimeUtil.toOffset(batch.getStartedAt()),
                TimeUtil.toOffset(batch.getFinishedAt()));
    }

    private ImportErrorRowResponse toErrorResponse(RowError error) {
        return new ImportErrorRowResponse(
                error.rowNo(),
                objectMapper.valueToTree(error.errors()),
                readJson(error.rawData()));
    }

    private JsonNode readJson(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return objectMapper.readTree(value);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private void audit(AuthPrincipal principal, ImportBatch batch, HttpServletRequest request) {
        String detail = null;
        try {
            detail = objectMapper.writeValueAsString(Map.of(
                    "import_type", batch.getImportType(),
                    "total_rows", batch.getTotalRows() == null ? 0 : batch.getTotalRows(),
                    "success_rows", batch.getSuccessRows() == null ? 0 : batch.getSuccessRows(),
                    "error_rows", batch.getErrorRows() == null ? 0 : batch.getErrorRows()));
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize course import audit detail, batchId={}", batch.getId());
        }
        auditLogService.record(principal.id(), "import", "import",
                String.valueOf(batch.getId()), detail, request);
    }
}