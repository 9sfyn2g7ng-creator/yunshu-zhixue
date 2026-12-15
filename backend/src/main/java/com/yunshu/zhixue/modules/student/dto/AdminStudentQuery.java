package com.yunshu.zhixue.modules.student.dto;

public record AdminStudentQuery(String keyword, String status, int page, int pageSize) {
}