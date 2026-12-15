package com.yunshu.zhixue.common.api;

import java.util.List;

/**
 * 通用分页结果，供后续列表接口复用。
 */
public record PageResult<T>(List<T> items, long total, int page, int pageSize) {

    public static <T> PageResult<T> of(List<T> items, long total, int page, int pageSize) {
        return new PageResult<>(items, total, page, pageSize);
    }
}