package com.yunshu.zhixue.common.api;

/**
 * 字段级错误详情。
 */
public record ErrorDetail(String field, String message) {
}