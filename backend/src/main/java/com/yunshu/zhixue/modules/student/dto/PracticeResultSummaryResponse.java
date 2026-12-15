package com.yunshu.zhixue.modules.student.dto;

import java.math.BigDecimal;

/**
 * 练习 / 模考结果摘要；仅已提交会话返回，不含答案与解析。
 */
public record PracticeResultSummaryResponse(
        Integer correctCount,
        Integer accuracy,
        BigDecimal score,
        Integer total
) {
}