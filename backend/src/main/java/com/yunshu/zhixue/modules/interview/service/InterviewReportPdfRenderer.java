package com.yunshu.zhixue.modules.interview.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.pdf.ReportFontProvider;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 面试报告 PDF 渲染。页眉平台名、页脚报告编号与页码，不包含手机号 / 邮箱等敏感信息。
 */
@Service
@RequiredArgsConstructor
public class InterviewReportPdfRenderer {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int MAX_TEXT = 4000;

    private final ReportFontProvider fontProvider;

    public byte[] render(InterviewReportResponse report, String platformName) {
        BaseFont baseFont = fontProvider.font();
        Font titleFont = new Font(baseFont, 20, Font.BOLD, new Color(16, 24, 40));
        Font h2Font = new Font(baseFont, 13, Font.BOLD, new Color(42, 120, 214));
        Font labelFont = new Font(baseFont, 9, Font.NORMAL, new Color(102, 112, 133));
        Font bodyFont = new Font(baseFont, 10.5f, Font.NORMAL, new Color(16, 24, 40));
        Font smallFont = new Font(baseFont, 9, Font.NORMAL, new Color(71, 84, 103));
        Font scoreFont = new Font(baseFont, 18, Font.BOLD, new Color(42, 120, 214));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 42, 42, 52, 52);
        try {
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new ReportPageEvent(baseFont, platformName, report.reportNo()));
            document.addTitle("AI 面试报告 " + report.reportNo());
            document.addAuthor(platformName);
            document.addSubject("AI 面试能力报告");
            document.open();

            Paragraph title = new Paragraph(new Chunk("AI 面试报告", titleFont));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(4);
            document.add(title);

            Paragraph number = new Paragraph(new Chunk("报告编号：" + report.reportNo(), smallFont));
            number.setAlignment(Element.ALIGN_CENTER);
            number.setSpacingAfter(6);
            document.add(number);

            Paragraph meta = new Paragraph(new Chunk(
                    safe(report.directionName()) + " · " + difficulty(report.difficulty())
                            + " · " + safe(report.position()) + " · " + safe(report.round()),
                    smallFont));
            meta.setAlignment(Element.ALIGN_CENTER);
            meta.setSpacingAfter(16);
            document.add(meta);

            PdfPTable scores = new PdfPTable(4);
            scores.setWidthPercentage(100);
            scores.setSpacingAfter(12);
            addScoreCell(scores, "总分", report.totalScore(), scoreFont);
            addScoreCell(scores, "基础知识", report.basicScore(), scoreFont);
            addScoreCell(scores, "项目经验", report.projectScore(), scoreFont);
            addScoreCell(scores, "表达逻辑", report.expressionScore(), scoreFont);
            document.add(scores);

            Paragraph time = new Paragraph(new Chunk(
                    "交卷时间：" + time(report.submittedAt()) + "    生成时间：" + time(report.generatedAt()),
                    smallFont));
            time.setSpacingAfter(12);
            document.add(time);

            addSection(document, "优势", report.strengths(), labelFont, bodyFont);
            addSection(document, "不足", report.weaknesses(), labelFont, bodyFont);
            addSection(document, "建议", report.suggestions(), labelFont, bodyFont);

            document.newPage();
            Paragraph reviewTitle = new Paragraph(new Chunk("逐题点评", h2Font));
            reviewTitle.setSpacingAfter(8);
            document.add(reviewTitle);

            List<InterviewReportResponse.QuestionReview> reviews = report.questionReviews() == null
                    ? List.of() : report.questionReviews();
            for (int i = 0; i < reviews.size(); i++) {
                InterviewReportResponse.QuestionReview review = reviews.get(i);
                Paragraph head = new Paragraph();
                head.add(new Chunk("第 " + (i + 1) + " 题", h2Font));
                head.add(new Chunk("    " + score(review.score()) + " 分",
                        new Font(baseFont, 11, Font.BOLD, new Color(42, 120, 214))));
                head.setSpacingBefore(i == 0 ? 2 : 16);
                head.setSpacingAfter(6);
                document.add(head);

                addSection(document, "题目", review.questionText(), labelFont, bodyFont);
                addSection(document, "你的回答", review.answerText(), labelFont, bodyFont);
                if (review.followUpQuestion() != null && !review.followUpQuestion().isBlank()) {
                    addSection(document, "AI 追问",
                            review.followUpQuestion(), labelFont, bodyFont);
                    if (review.followUpAnswer() != null && !review.followUpAnswer().isBlank()) {
                        addSection(document, "追问回答", review.followUpAnswer(), labelFont, bodyFont);
                    }
                }
                addSection(document, "点评", review.comment(), labelFont, bodyFont);
                addSection(document, "参考答案", review.referenceAnswer(), labelFont, smallFont);
            }

            document.close();
            return output.toByteArray();
        } catch (RuntimeException ex) {
            try {
                document.close();
            } catch (Exception ignored) {
                // ignore
            }
            throw new BusinessException(ErrorCode.INTERVIEW_REPORT_PDF_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE, "报告 PDF 生成失败，请稍后重试");
        }
    }

    private void addScoreCell(PdfPTable table, String label, BigDecimal value, Font scoreFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBackgroundColor(new Color(246, 248, 251));
        cell.setPadding(12);
        Paragraph paragraph = new Paragraph();
        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.add(new Chunk(score(value), scoreFont));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(label, new Font(scoreFont.getBaseFont(), 9,
                Font.NORMAL, new Color(102, 112, 133))));
        cell.addElement(paragraph);
        table.addCell(cell);
    }

    private void addSection(Document document, String label, String text,
                            Font labelFont, Font bodyFont) throws DocumentException {
        Paragraph labelParagraph = new Paragraph(new Chunk(label, labelFont));
        labelParagraph.setSpacingBefore(8);
        labelParagraph.setSpacingAfter(2);
        document.add(labelParagraph);

        String value = safe(text);
        Paragraph body = new Paragraph();
        body.setLeading(16);
        body.setSpacingAfter(2);
        String[] lines = value.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                body.add(Chunk.NEWLINE);
            }
            if (!lines[i].isEmpty()) {
                body.add(new Chunk(lines[i], bodyFont));
            }
        }
        if (body.isEmpty()) {
            body.add(new Chunk("—", bodyFont));
        }
        document.add(body);
    }

    private String score(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private String difficulty(String value) {
        if ("basic".equals(value)) return "基础";
        if ("advanced".equals(value)) return "进阶";
        return safe(value);
    }

    private String time(java.time.OffsetDateTime value) {
        return value == null ? "—" : value.format(TIME);
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }
        String trimmed = value.trim();
        return trimmed.length() <= MAX_TEXT ? trimmed : trimmed.substring(0, MAX_TEXT) + "…";
    }

    private static final class ReportPageEvent extends PdfPageEventHelper {
        private final BaseFont font;
        private final String platformName;
        private final String reportNo;

        private ReportPageEvent(BaseFont font, String platformName, String reportNo) {
            this.font = font;
            this.platformName = platformName;
            this.reportNo = reportNo;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Font footerFont = new Font(font, 8, Font.NORMAL, new Color(152, 162, 179));
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase(platformName + " · AI 面试报告", footerFont),
                    42, PageSize.A4.getHeight() - 30, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase("报告编号：" + reportNo, footerFont), 42, 28, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("第 " + writer.getPageNumber() + " 页", footerFont),
                    PageSize.A4.getWidth() - 42, 28, 0);
            canvas.saveState();
            canvas.setColorStroke(new Color(230, 232, 239));
            canvas.moveTo(42, PageSize.A4.getHeight() - 38);
            canvas.lineTo(PageSize.A4.getWidth() - 42, PageSize.A4.getHeight() - 38);
            canvas.stroke();
            canvas.restoreState();
        }
    }
}