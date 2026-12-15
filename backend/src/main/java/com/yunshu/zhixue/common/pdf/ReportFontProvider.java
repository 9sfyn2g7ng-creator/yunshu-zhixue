package com.yunshu.zhixue.common.pdf;

import com.lowagie.text.pdf.BaseFont;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 报告 PDF 中文字体：优先配置，其次内置 OFL 字体，最后尝试系统字体。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportFontProvider {

    private static final String BUNDLED_FONT = "/fonts/LXGWWenKaiLite-Regular.ttf";
    private static final long MIN_BUNDLED_SIZE = 5_000_000L;

    private final AppProperties properties;
    private volatile BaseFont font;

    @PostConstruct
    void init() {
        try {
            font = loadFont();
            if (font != null) {
                log.info("报告 PDF 中文字体已加载");
            }
        } catch (Exception ex) {
            log.warn("报告 PDF 中文字体加载失败：{}", ex.getMessage());
        }
    }

    public boolean isAvailable() {
        return font != null;
    }

    public BaseFont font() {
        if (font == null) {
            throw new BusinessException(ErrorCode.INTERVIEW_REPORT_PDF_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PDF 中文字体不可用，请配置 PDF_FONT_PATH 或安装中文字体");
        }
        return font;
    }

    private BaseFont loadFont() {
        for (String candidate : candidates()) {
            if (!StringUtils.hasText(candidate)) {
                continue;
            }
            String path = normalizeTtc(candidate.trim());
            try {
                BaseFont loaded = BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                log.info("报告 PDF 使用字体：{}", path);
                return loaded;
            } catch (Exception ex) {
                log.debug("字体不可用：{} ({})", path, ex.getMessage());
            }
        }
        return null;
    }

    private List<String> candidates() {
        List<String> list = new ArrayList<>();
        list.add(properties.getPdf().getFontPath());
        String bundled = extractBundledFont();
        if (bundled != null) {
            list.add(bundled);
        }
        list.add("C:/Windows/Fonts/simhei.ttf");
        list.add("C:/Windows/Fonts/msyh.ttc");
        list.add("C:/Windows/Fonts/simsun.ttc");
        list.add("/usr/share/fonts/truetype/wqy/wqy-microhei.ttc");
        list.add("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc");
        list.add("/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc");
        list.add("/usr/share/fonts/truetype/arphic/uming.ttc");
        return list.stream().filter(this::exists).toList();
    }

    private boolean exists(String path) {
        if (!StringUtils.hasText(path)) {
            return false;
        }
        String bare = path.contains(",") ? path.substring(0, path.indexOf(',')) : path;
        return Files.isReadable(Paths.get(bare));
    }

    private String normalizeTtc(String path) {
        if (path.toLowerCase(Locale.ROOT).endsWith(".ttc") && !path.contains(",")) {
            return path + ",0";
        }
        return path;
    }

    private String extractBundledFont() {
        try (InputStream input = ReportFontProvider.class.getResourceAsStream(BUNDLED_FONT)) {
            if (input == null) {
                return null;
            }
            byte[] bytes = input.readAllBytes();
            if (bytes.length < MIN_BUNDLED_SIZE) {
                log.warn("内置中文字体不完整（{} bytes），跳过", bytes.length);
                return null;
            }
            Path temp = Files.createTempFile("yunshu-report-font-", ".ttf");
            temp.toFile().deleteOnExit();
            Files.copy(new java.io.ByteArrayInputStream(bytes), temp, StandardCopyOption.REPLACE_EXISTING);
            return temp.toAbsolutePath().toString();
        } catch (Exception ex) {
            log.warn("内置中文字体读取失败：{}", ex.getMessage());
            return null;
        }
    }
}