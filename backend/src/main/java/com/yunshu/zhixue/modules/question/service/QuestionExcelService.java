package com.yunshu.zhixue.modules.question.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.modules.question.service.QuestionFieldValidator.NormalizedInterview;
import com.yunshu.zhixue.modules.question.service.QuestionFieldValidator.NormalizedPractice;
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
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 题库 Excel 模板、解析与错误报告。同步解析，单次最多 500 个数据行。
 */
@Service
@RequiredArgsConstructor
public class QuestionExcelService {

    public static final int MAX_ROWS = 500;

    private static final String[] PRACTICE_HEADERS = {
            "课程ID", "题型", "题干", "选项", "答案", "解析", "难度", "得分点"
    };
    private static final String[] INTERVIEW_HEADERS = {
            "方向ID", "岗位", "难度", "轮次", "题目", "参考答案", "追问提示"
    };

    private final QuestionFieldValidator validator;
    private final ObjectMapper objectMapper;

    public byte[] practiceTemplate() {
        return buildTemplate("刷题题目", PRACTICE_HEADERS, new int[]{12, 10, 50, 40, 18, 40, 10, 30},
                new String[][]{
                        {"课程ID", "必填，数据库中的课程 ID；可在新增题目弹窗的课程下拉中查看。"},
                        {"题型", "判断 / 单选 / 多选 / 简答。"},
                        {"题干", "必填，最长 5000 字符，支持 Markdown。"},
                        {"选项", "多个选项用 | 分隔；单选 / 多选 2-8 个；判断可留空；简答留空。"},
                        {"答案", "判断填 正确 / 错误；单选填 A-H；多选填 A,C；简答填参考答案。"},
                        {"解析", "选填，最长 5000 字符。"},
                        {"难度", "基础 / 进阶。"},
                        {"得分点", "仅简答必填，3-5 个，用 | 分隔。"}
                });
    }

    public byte[] interviewTemplate() {
        return buildTemplate("面试题目", INTERVIEW_HEADERS, new int[]{12, 18, 10, 12, 50, 50, 40},
                new String[][]{
                        {"方向ID", "必填，数据库中的方向 ID。"},
                        {"岗位", "必填，最长 100 字符。"},
                        {"难度", "基础 / 进阶。"},
                        {"轮次", "必填，最长 20 字符，如 初试 / 复试。"},
                        {"题目", "必填，最长 5000 字符。"},
                        {"参考答案", "必填，最长 5000 字符。"},
                        {"追问提示", "选填，最长 2000 字符。"}
                });
    }

    public ParseResult<PracticeRow> parsePractice(byte[] content, Set<Long> courseIds) {
        return parse(content, PRACTICE_HEADERS, "刷题题目", (row, formatter, evaluator) -> {
            Map<String, String> raw = rawRow(row, PRACTICE_HEADERS, formatter, evaluator);
            Long courseId = parseId(raw.get("课程ID"), "课程ID");
            if (courseId == null) {
                return null;
            }
            if (!courseIds.contains(courseId)) {
                throw rowError("课程ID", "课程不存在");
            }
            String type = validator.normalizeType(raw.get("题型"));
            if ("short".equals(type) && StringUtils.hasText(raw.get("选项"))) {
                throw rowError("选项", "简答题不需要选项");
            }
            ArrayNode options = parseOptions(raw.get("选项"));
            JsonNode answer = textNode(raw.get("答案"));
            ArrayNode scorePoints = "short".equals(type) ? parseList(raw.get("得分点")) : null;
            NormalizedPractice normalized = validator.validatePractice(
                    type,
                    raw.get("题干"),
                    options,
                    answer,
                    raw.get("解析"),
                    raw.get("难度"),
                    scorePoints);
            return new PracticeRow(courseId, normalized);
        });
    }

    public ParseResult<InterviewRow> parseInterview(byte[] content, Set<Long> directionIds) {
        return parse(content, INTERVIEW_HEADERS, "面试题目", (row, formatter, evaluator) -> {
            Map<String, String> raw = rawRow(row, INTERVIEW_HEADERS, formatter, evaluator);
            Long directionId = parseId(raw.get("方向ID"), "方向ID");
            if (directionId == null) {
                return null;
            }
            if (!directionIds.contains(directionId)) {
                throw rowError("方向ID", "方向不存在");
            }
            NormalizedInterview normalized = validator.validateInterview(
                    raw.get("岗位"),
                    raw.get("难度"),
                    raw.get("轮次"),
                    raw.get("题目"),
                    raw.get("参考答案"),
                    raw.get("追问提示"));
            return new InterviewRow(directionId, normalized);
        });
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

    private <T> ParseResult<T> parse(byte[] content, String[] headers, String sheetName,
                                     RowParser<T> parser) {
        try (Workbook workbook = new XSSFWorkbook(new java.io.ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                return new ParseResult<>(0, List.of(), List.of(), "模板缺少工作表");
            }
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                return new ParseResult<>(0, List.of(), List.of(), "模板表头为空，请下载最新模板");
            }
            DataFormatter formatter = new DataFormatter(Locale.CHINA);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            for (int i = 0; i < headers.length; i++) {
                String actual = cellText(headerRow, i, formatter, evaluator);
                if (!headers[i].equals(actual)) {
                    return new ParseResult<>(0, List.of(), List.of(),
                            "模板表头不匹配，请下载最新模板");
                }
            }

            List<RowData<T>> rows = new ArrayList<>();
            int total = 0;
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isBlankRow(row, headers.length, formatter, evaluator)) {
                    continue;
                }
                total++;
                if (total > MAX_ROWS) {
                    return new ParseResult<>(total, List.of(), List.of(),
                            "单次最多导入 " + MAX_ROWS + " 行");
                }
                Map<String, String> raw = rawRow(row, headers, formatter, evaluator);
                String rawJson = toJson(raw);
                try {
                    T parsed = parser.parse(row, formatter, evaluator);
                    rows.add(new RowData<>(i + 1, parsed, rawJson, null));
                } catch (BusinessException ex) {
                    FieldError error = toFieldError(ex);
                    rows.add(new RowData<>(i + 1, null, rawJson,
                            new RowError(i + 1, List.of(error), rawJson)));
                } catch (RuntimeException ex) {
                    rows.add(new RowData<>(i + 1, null, rawJson,
                            new RowError(i + 1, List.of(new FieldError("row", "该行数据无法解析")), rawJson)));
                }
            }
            if (total == 0) {
                return new ParseResult<>(0, List.of(), List.of(), "没有可导入的数据行");
            }
            List<T> valid = rows.stream().filter(item -> item.value() != null).map(RowData::value).toList();
            List<RowError> errors = rows.stream().filter(item -> item.error() != null)
                    .map(RowData::error).toList();
            return new ParseResult<>(total, valid, errors, null);
        } catch (IOException ex) {
            return new ParseResult<>(0, List.of(), List.of(), "文件不是有效的 .xlsx 文件");
        }
    }

    private byte[] buildTemplate(String sheetName, String[] headers, int[] widths,
                                 String[][] instructions) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            writeHeader(sheet, headers);
            for (int i = 0; i < widths.length; i++) {
                sheet.setColumnWidth(i, widths[i] * 256);
            }
            sheet.createFreezePane(0, 1);

            Sheet notes = workbook.createSheet("填写说明");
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
            throw new IllegalStateException("生成 Excel 模板失败", ex);
        }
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

    private Map<String, String> rawRow(Row row, String[] headers, DataFormatter formatter,
                                       FormulaEvaluator evaluator) {
        Map<String, String> raw = new LinkedHashMap<>();
        for (int i = 0; i < headers.length; i++) {
            raw.put(headers[i], cellText(row, i, formatter, evaluator));
        }
        return raw;
    }

    private String cellText(Row row, int index, DataFormatter formatter, FormulaEvaluator evaluator) {
        Cell cell = row.getCell(index);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell, evaluator).trim();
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

    private ArrayNode parseOptions(String value) {
        ArrayNode parsed = parseList(value);
        return parsed == null || parsed.isEmpty() ? null : parsed;
    }

    private ArrayNode parseList(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        ArrayNode array = objectMapper.createArrayNode();
        for (String part : value.split("[|｜]")) {
            if (StringUtils.hasText(part)) {
                array.add(part.trim());
            }
        }
        return array.isEmpty() ? null : array;
    }

    private JsonNode textNode(String value) {
        return StringUtils.hasText(value) ? new TextNode(value.trim()) : null;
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

    private BusinessException rowError(String field, String message) {
        return new BusinessException(
                com.yunshu.zhixue.common.error.ErrorCode.VALIDATION_ERROR,
                org.springframework.http.HttpStatus.BAD_REQUEST,
                message,
                List.of(new com.yunshu.zhixue.common.api.ErrorDetail(field, message)));
    }

    private FieldError toFieldError(BusinessException ex) {
        if (!ex.getDetails().isEmpty()) {
            return new FieldError(ex.getDetails().get(0).field(), ex.getDetails().get(0).message());
        }
        return new FieldError("row", ex.getMessage());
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

    public record PracticeRow(Long courseId, NormalizedPractice value) {
    }

    public record InterviewRow(Long directionId, NormalizedInterview value) {
    }

    public record ParseResult<T>(int totalRows, List<T> rows, List<RowError> errors,
                                 String fatalMessage) {
    }

    private record RowData<T>(int rowNo, T value, String rawJson, RowError error) {
    }

    @FunctionalInterface
    private interface RowParser<T> {
        T parse(Row row, DataFormatter formatter, FormulaEvaluator evaluator);
    }
}