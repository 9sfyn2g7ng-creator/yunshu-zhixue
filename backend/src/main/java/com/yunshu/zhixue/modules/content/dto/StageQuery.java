package com.yunshu.zhixue.modules.content.dto;

public record StageQuery(String keyword, String status, Long directionId, int page, int pageSize) {
}