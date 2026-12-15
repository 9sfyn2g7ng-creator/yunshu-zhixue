package com.yunshu.zhixue.modules.question.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.config.AppProperties;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.platform.file.ExportFileService;
import com.yunshu.zhixue.modules.platform.imports.dto.DownloadLinkResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportBatchResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportErrorRowResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportResultResponse;
import com.yunshu.zhixue.modules.platform.imports.entity.ImportBatch;
import com.yunshu.zhixue.modules.platform.imports.entity.ImportErrorRow;
import com.yunshu.zhixue.modules.platform.imports.mapper.ImportBatchMapper;
import com.yunshu.zhixue.modules.platform.imports.mapper.ImportErrorRowMapper;
import com.yunshu.zhixue.modules.question.entity.InterviewQuestion;
import com.yunshu.zhixue.modules.question.entity.Question;
import com.yunshu.zhixue.modules.question.mapper.InterviewQuestionMapper;
import com.yunshu.zhixue.modules.question.mapper.QuestionBankOptionsMapper;
import com.yunshu.zhixue.modules.question.mapper.QuestionMapper;
import com.yunshu.zhixue.modules.question.mapper.row.CourseOptionRow;
import com.yunshu.zhixue.modules.question.mapper.row.DirectionOptionRow;
import com.yunshu.zhixue.modules.question.service.QuestionExcelService.FieldError;
import com.yunshu.zhixue.modules.question.service.QuestionExcelService.InterviewRow;
import com.yunshu.zhixue.modules.question.service.QuestionExcelService.ParseResult;
import com.yunshu.zhixue.modules.question.service.QuestionExcelService.PracticeRow;
import com.yunshu.zhixue.modules.question.service.QuestionExcelService.RowError;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 题库 Excel 同步导入：生成批次、逐行校验、正确行入库为草稿、错误行报告。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionImportService {

    public static final String TYPE_QUESTION = "question";
    public static final String TYPE_INTERVIEW_QUESTION = "interview_question";

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final QuestionExcelService excelService;
    private final QuestionMapper questionMapper;
    private final InterviewQuestionMapper interviewQuestionMapper;
    private final ImportBatchMapper importBatchMapper;
    private final ImportErrorRowMapper importErrorRowMapper;
    private final QuestionBankOptionsMapper optionsMapper;
    private final FileAssetMapper fileAssetMapper;
    private final S3StorageService storage;
    private final ExportFileService exportFileService;
    private final AuditLogService auditLogService;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public byte[] template(String importType) {
        if (TYPE_QUESTION.equals(importType)) {
            return excelService.practiceTemplate();
        }
        if (TYPE_INTERVIEW_QUESTION.equals(importType)) {
            return excelService.interviewTemplate();
        }
        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "导入类型不合法");
    }

    public ImportResultResponse importFile(String importType, Long fileId, AuthPrincipal principal,
                                           HttpServletRequest httpRequest) {
        normalizeImportType(importType);
        FileAsset file = requireImportFile(fileId);
        byte[] content = storage.download(file.getStoragePath());

        ImportBatch batch = new ImportBatch();
        batch.setImportType(importType);
        batch.setStatus("running");
        batch.setFileId(fileId);
        batch.setTotalRows(0);
        batch.setSuccessRows(0);
        batch.setErrorRows(0);
        batch.setCreatedBy(principal.id());
        batch.setStartedAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        importBatchMapper.insert(batch);

        try {
            ImportResultResponse result = TYPE_QUESTION.equals(importType)
                    ? importPractice(batch, content, principal, httpRequest)
                    : importInterview(batch, content, principal, httpRequest);
            return result;
        } catch (RuntimeException ex) {
            log.error("Question import failed, batchId={}", batch.getId(), ex);
            batch.setStatus("failed");
            batch.setFinishedAt(LocalDateTime.now(TimeUtil.SHANGHAI));
            importBatchMapper.updateById(batch);
            audit(principal, batch, httpRequest);
            return new ImportResultResponse(toBatchResponse(batch, "导入失败，请检查文件内容"),
                    List.of());
        }
    }

    public ImportBatchResponse getBatch(Long id) {
        ImportBatch batch = requireBatch(id);
        return toBatchResponse(batch, messageFor(batch));
    }

    public PageResult<ImportErrorRowResponse> errors(Long id, int page, int pageSize) {
        requireBatch(id);
        int normalizedPage = page <= 0 ? 1 : page;
        int normalizedSize = pageSize <= 0
                ? DEFAULT_PAGE_SIZE
                : Math.min(pageSize, MAX_PAGE_SIZE);
        long total = importErrorRowMapper.selectCount(new LambdaQueryWrapper<ImportErrorRow>()
                .eq(ImportErrorRow::getBatchId, id));
        List<ImportErrorRowResponse> items = importErrorRowMapper.selectList(
                        new LambdaQueryWrapper<ImportErrorRow>()
                                .eq(ImportErrorRow::getBatchId, id)
                                .orderByAsc(ImportErrorRow::getRowNo)
                                .last("LIMIT " + normalizedSize + " OFFSET "
                                        + (normalizedPage - 1) * normalizedSize))
                .stream()
                .map(row -> new ImportErrorRowResponse(
                        row.getRowNo(),
                        readJson(row.getErrorsJson()),
                        readJson(row.getRawDataJson())))
                .toList();
        return PageResult.of(items, total, normalizedPage, normalizedSize);
    }

    public DownloadLinkResponse errorReport(Long id) {
        ImportBatch batch = requireBatch(id);
        if (batch.getErrorReportFileId() == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "该批次没有错误报告");
        }
        FileAsset file = fileAssetMapper.selectById(batch.getErrorReportFileId());
        if (file == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "错误报告文件不存在");
        }
        OffsetDateTime expiresAt = OffsetDateTime.now(TimeUtil.SHANGHAI)
                .plus(properties.getStorage().getPresignTtl());
        return new DownloadLinkResponse(
                String.valueOf(file.getId()),
                storage.presignedGetUrl(file.getStoragePath()),
                expiresAt);
    }

    private ImportResultResponse importPractice(ImportBatch batch, byte[] content,
                                                AuthPrincipal principal,
                                                HttpServletRequest httpRequest) {
        Set<Long> courseIds = optionsMapper.selectCourses().stream()
                .map(CourseOptionRow::getId)
                .collect(Collectors.toSet());
        ParseResult<PracticeRow> parsed = excelService.parsePractice(content, courseIds);
        return finishImport(batch, parsed, principal, httpRequest, () -> {
            for (PracticeRow row : parsed.rows()) {
                Question question = new Question();
                question.setCourseId(row.courseId());
                question.setType(row.value().type());
                question.setStem(row.value().stem());
                question.setOptionsJson(row.value().optionsJson());
                question.setAnswerJson(row.value().answerJson());
                question.setExplanation(row.value().explanation());
                question.setDifficulty(row.value().difficulty());
                question.setScorePointsJson(row.value().scorePointsJson());
                question.setStatus("draft");
                question.setCreatedBy(principal.id());
                question.setUpdatedBy(principal.id());
                questionMapper.insert(question);
            }
        }, "刷题题目");
    }

    private ImportResultResponse importInterview(ImportBatch batch, byte[] content,
                                                 AuthPrincipal principal,
                                                 HttpServletRequest httpRequest) {
        Set<Long> directionIds = optionsMapper.selectDirections().stream()
                .map(DirectionOptionRow::getId)
                .collect(Collectors.toSet());
        ParseResult<InterviewRow> parsed = excelService.parseInterview(content, directionIds);
        return finishImport(batch, parsed, principal, httpRequest, () -> {
            for (InterviewRow row : parsed.rows()) {
                InterviewQuestion question = new InterviewQuestion();
                question.setDirectionId(row.directionId());
                question.setPosition(row.value().position());
                question.setDifficulty(row.value().difficulty());
                question.setRound(row.value().round());
                question.setQuestionText(row.value().questionText());
                question.setReferenceAnswer(row.value().referenceAnswer());
                question.setFollowUpHint(row.value().followUpHint());
                question.setStatus("draft");
                question.setCreatedBy(principal.id());
                question.setUpdatedBy(principal.id());
                interviewQuestionMapper.insert(question);
            }
        }, "面试题目");
    }

    private <T> ImportResultResponse finishImport(ImportBatch batch, ParseResult<T> parsed,
                                                  AuthPrincipal principal,
                                                  HttpServletRequest httpRequest,
                                                  Runnable inserter, String label) {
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

        inserter.run();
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
            message = "导入完成，共 " + parsed.rows().size() + " 条已保存为草稿";
        } else if (!parsed.rows().isEmpty()) {
            batch.setStatus("partial");
            message = "部分行导入失败：成功 " + parsed.rows().size()
                    + " 条，失败 " + parsed.errors().size() + " 条";
        } else {
            batch.setStatus("failed");
            message = "导入失败：所有数据行均未通过校验";
        }

        if (!parsed.errors().isEmpty()) {
            byte[] report = excelService.errorReport(parsed.errors());
            var stored = exportFileService.store(
                    principal,
                    "导入错误_" + label + "_" + LocalDateTime.now(TimeUtil.SHANGHAI).format(STAMP) + ".xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "xlsx",
                    report);
            batch.setErrorReportFileId(Long.valueOf(stored.id()));
        }

        importBatchMapper.updateById(batch);
        audit(principal, batch, httpRequest);
        return new ImportResultResponse(
                toBatchResponse(batch, message),
                parsed.errors().stream().map(this::toErrorResponse).toList());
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

    private ImportBatch requireBatch(Long id) {
        ImportBatch batch = importBatchMapper.selectById(id);
        if (batch == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "导入批次不存在");
        }
        return batch;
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

    private String messageFor(ImportBatch batch) {
        return switch (batch.getStatus()) {
            case "succeeded" -> "导入完成";
            case "partial" -> "部分行导入失败";
            case "failed" -> "导入失败";
            case "running" -> "导入处理中";
            default -> "等待处理";
        };
    }

    private ImportErrorRowResponse toErrorResponse(RowError error) {
        return new ImportErrorRowResponse(
                error.rowNo(),
                objectMapper.valueToTree(error.errors()),
                readJson(error.rawData()));
    }

    private void normalizeImportType(String importType) {
        if (!TYPE_QUESTION.equals(importType) && !TYPE_INTERVIEW_QUESTION.equals(importType)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "导入类型不合法");
        }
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
            log.warn("Failed to serialize import audit detail, batchId={}", batch.getId());
        }
        auditLogService.record(principal.id(), "import", "import", String.valueOf(batch.getId()),
                detail, request);
    }
}