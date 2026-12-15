package com.yunshu.zhixue.modules.content.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.ErrorDetail;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CourseExcelService {

    public static final int MAX_ROWS = 500;

    private static final String[] HEADERS = {
            "阶段ID", "课程名称", "课程简介", "B站链接", "BV号", "总时长(秒)", "P数", "UP主",
            "难度", "标签", "是否必修", "排序"
    };
    private static final int[] WIDTHS = {10, 28, 40, 45, 16, 12, 8, 18, 10, 30, 10, 8};

    private final ObjectMapper objectMapper;

    public byte[] template() {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("课程");
            writeHeader(sheet, HEADERS);
            for (int i = 0; i < WIDTHS.length; i++) {
                sheet.setColumnWidth(i, WIDTHS[i] * 256);
            }
            sheet.createFreezePane(0, 1);

            Sheet notes = workbook.createSheet("填写说明");
            String[][] instructions = {
                    {"阶段ID", "必填，数据库中的阶段 ID；可在内容管理阶段列表中查看。"},
                    {"课程名称", "必填，最长 200 字符；同一阶段下不能重名。"},
                    {"课程简介", "选填，最长 5000 字符。"},
                    {"B站链接", "必填，课程对应的具体 B 站视频 / 合集链接，以 http/https 开头。"},
                    {"BV号", "选填，最长 32 字符。"},
                    {"总时长(秒)", "选填，非负整数。"},
                    {"P数", "选填，非负整数，默认 0。"},
                    {"UP主", "选填，最长 100 字符。"},
                    {"难度", "必填，基础 / 进阶。"},
                    {"标签", "选填，多个标签用 | 分隔，最多 20 个，每个 ≤50 字符。"},
                    {"是否必修", "选填，是 / 否 或 1 / 0，默认 是。"},
                    {"排序", "选填，越小越前，默认 0。"}
            };
            Row title = notes.createRow(0);
            createCell(title, 0, "字段");
            createCell(title, 1, "填写规则");
            for (int i = 0; i < instructions.length; i++) {
                Row row = notes.createRow(i + 1);
                createCell(row, 0, instructions[i][0]);
                createCell(row, 1, instructions[i][1]);
            }
            notes.setColumnWidth(0, 18 * 256);
            notes.setColumnWidth(1, 90 * 256);

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("生成课程导入模板失败", ex);
        }
    }

    public ParseResult parse(byte[] content, Set<Long> stageIds, Set<String> existingNameKeys) {
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                return new ParseResult(0, List.of(), List.of(), "模板缺少工作表");
            }
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                return new ParseResult(0, List.of(), List.of(), "模板表头为空，请下载最新模板");
            }
            DataFormatter formatter = new DataFormatter(Locale.CHINA);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            for (int i = 0; i < HEADERS.length; i++) {
                if (!HEADERS[i].equals(cellText(headerRow, i, formatter, evaluator))) {
                    return new ParseResult(0, List.of(), List.of(), "模板表头不匹配，请下载最新模板");
                }
            }

            List<CourseImportRow> valid = new ArrayList<>();
            List<RowError> errors = new ArrayList<>();
            Set<String> fileKeys = new java.util.HashSet<>();
            int total = 0;
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isBlankRow(row, HEADERS.length, formatter, evaluator)) {
                    continue;
                }
                total++;
                if (total > MAX_ROWS) {
                    return new ParseResult(total, List.of(), List.of(),
                            "单次最多导入 " + MAX_ROWS + " 行");
                }
                Map<String, String> raw = rawRow(row, formatter, evaluator);
                String rawJson = toJson(raw);
                try {
                    CourseImportRow parsed = parseRow(raw, stageIds, existingNameKeys, fileKeys);
                    valid.add(parsed);
                } catch (BusinessException ex) {
                    errors.add(new RowError(i + 1, List.of(toFieldError(ex)), rawJson));
                } catch (RuntimeException ex) {
                    errors.add(new RowError(i + 1,
                            List.of(new FieldError("row", "该行数据无法解析")), rawJson));
                }
            }
            if (total == 0) {
                return new ParseResult(0, List.of(), List.of(), "没有可导入的数据行");
            }
            return new ParseResult(total, valid, errors, null);
        } catch (IOException ex) {
            return new ParseResult(0, List.of(), List.of(), "文件不是有效的 .xlsx 文件");
        }
    }

    public byte[] errorReport(List<RowError> errors) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("错误明细");
            String[] headers = {"行号", "字段", "错误信息", "原始数据"};
            writeHeader(sheet, headers);
            int rowIndex = 1;
            for (RowError error : errors) {
                for (FieldError fieldError : error.errors()) {
                    Row row = sheet.createRow(rowIndex++);
                    createCell(row, 0, String.valueOf(error.rowNo()));
                    createCell(row, 1, fieldError.field());
                    createCell(row, 2, fieldError.message());
                    createCell(row, 3, truncate(error.rawData(), 500));
                }
            }
            sheet.setColumnWidth(0, 8 * 256);
            sheet.setColumnWidth(1, 18 * 256);
            sheet.setColumnWidth(2, 50 * 256);
            sheet.setColumnWidth(3, 80 * 256);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("生成导入错误报告失败", ex);
        }
    }

    private CourseImportRow parseRow(Map<String, String> raw, Set<Long> stageIds,
                                     Set<String> existingNameKeys, Set<String> fileKeys) {
        Long stageId = parseId(raw.get("阶段ID"), "阶段ID");
        if (!stageIds.contains(stageId)) {
            throw rowError("阶段ID", "阶段不存在");
        }
        String name = requireText(raw.get("课程名称"), "课程名称", "课程名称不能为空", 200);
        String key = nameKey(stageId, name);
        if (existingNameKeys.contains(key) || fileKeys.contains(key)) {
            throw rowError("课程名称", "同一阶段下课程名称已存在");
        }
        String bilibiliUrl = requireText(raw.get("B站链接"), "B站链接", "B站链接不能为空", 500);
        if (!bilibiliUrl.startsWith("http://") && !bilibiliUrl.startsWith("https://")) {
            throw rowError("B站链接", "B站链接格式不正确");
        }
        String description = optionalText(raw.get("课程简介"), "课程简介", 5000);
        String bvid = optionalText(raw.get("BV号"), "BV号", 32);
        Integer duration = parseOptionalInt(raw.get("总时长(秒)"), "总时长(秒)");
        Integer videoCount = parseOptionalInt(raw.get("P数"), "P数");
        String upName = optionalText(raw.get("UP主"), "UP主", 100);
        String difficulty = normalizeDifficulty(raw.get("难度"));
        String tagsJson = parseTags(raw.get("标签"));
        boolean isRequired = parseRequired(raw.get("是否必修"));
        Integer sortOrder = parseOptionalInt(raw.get("排序"), "排序");
        fileKeys.add(key);
        return new CourseImportRow(
                stageId,
                name,
                description,
                bilibiliUrl,
                bvid,
                duration,
                videoCount == null ? 0 : videoCount,
                upName,
                difficulty,
                tagsJson,
                isRequired,
                sortOrder == null ? 0 : sortOrder);
    }

    public static String nameKey(Long stageId, String name) {
        return stageId + "\u0000" + name.trim().toLowerCase(Locale.ROOT);
    }

    private String parseTags(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        List<String> tags = new ArrayList<>();
        for (String part : value.split("[|｜,，、]")) {
            String tag = part.trim();
            if (tag.isEmpty()) {
                continue;
            }
            if (tag.length() > 50) {
                throw rowError("标签", "单个标签不能超过 50 字符");
            }
            tags.add(tag);
        }
        if (tags.size() > 20) {
            throw rowError("标签", "标签最多 20 个");
        }
        if (tags.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(tags);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("课程标签序列化失败", ex);
        }
    }

    private boolean parseRequired(String value) {
        if (!StringUtils.hasText(value)) {
            return true;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (List.of("1", "是", "必修", "true", "yes").contains(normalized)) {
            return true;
        }
        if (List.of("0", "否", "选修", "false", "no").contains(normalized)) {
            return false;
        }
        throw rowError("是否必修", "是否必修只能填 是 / 否");
    }

    private String normalizeDifficulty(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if ("基础".equals(normalized)) {
            return "basic";
        }
        if ("进阶".equals(normalized)) {
            return "advanced";
        }
        if ("basic".equals(normalized) || "advanced".equals(normalized)) {
            return normalized;
        }
        throw rowError("难度", "难度只能是基础或进阶");
    }

    private Integer parseOptionalInt(String value, String field) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            int number = Integer.parseInt(value.trim());
            if (number < 0) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException ex) {
            throw rowError(field, field + "必须是非负整数");
        }
    }

    private Long parseId(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw rowError(field, field + "不能为空");
        }
        try {
            long id = Long.parseLong(value.trim());
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException ex) {
            throw rowError(field, field + "必须是数字 ID");
        }
    }

    private String requireText(String value, String field, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw rowError(field, message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw rowError(field, field + "不能超过 " + maxLength + " 字符");
        }
        return trimmed;
    }

    private String optionalText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw rowError(field, field + "不能超过 " + maxLength + " 字符");
        }
        return trimmed;
    }

    private BusinessException rowError(String field, String message) {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST,
                message, List.of(new ErrorDetail(field, message)));
    }

    private FieldError toFieldError(BusinessException ex) {
        if (!ex.getDetails().isEmpty()) {
            return new FieldError(ex.getDetails().get(0).field(), ex.getDetails().get(0).message());
        }
        return new FieldError("row", ex.getMessage());
    }

    private void writeHeader(Sheet sheet, String[] headers) {
        CellStyle style = sheet.getWorkbook().createCellStyle();
        Font font = sheet.getWorkbook().createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
        row.setHeightInPoints(24);
    }

    private void createCell(Row row, int index, String value) {
        row.createCell(index).setCellValue(value == null ? "" : value);
    }

    private Map<String, String> rawRow(Row row, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<String, String> raw = new LinkedHashMap<>();
        for (int i = 0; i < HEADERS.length; i++) {
            raw.put(HEADERS[i], cellText(row, i, formatter, evaluator));
        }
        return raw;
    }

    private String cellText(Row row, int index, DataFormatter formatter, FormulaEvaluator evaluator) {
        Cell cell = row.getCell(index);
        return cell == null ? "" : formatter.formatCellValue(cell, evaluator).trim();
    }

    private boolean isBlankRow(Row row, int count, DataFormatter formatter,
                               FormulaEvaluator evaluator) {
        for (int i = 0; i < count; i++) {
            if (StringUtils.hasText(cellText(row, i, formatter, evaluator))) {
                return false;
            }
        }
        return true;
    }

    private String toJson(Map<String, String> raw) {
        try {
            return objectMapper.writeValueAsString(raw);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    public record FieldError(String field, String message) {
    }

    public record RowError(int rowNo, List<FieldError> errors, String rawData) {
    }

    public record CourseImportRow(
            Long stageId,
            String name,
            String description,
            String bilibiliUrl,
            String bvid,
            Integer durationSeconds,
            int videoCount,
            String upName,
            String difficulty,
            String tagsJson,
            boolean isRequired,
            int sortOrder
    ) {
    }

    public record ParseResult(int totalRows, List<CourseImportRow> rows, List<RowError> errors,
                              String fatalMessage) {
    }
}