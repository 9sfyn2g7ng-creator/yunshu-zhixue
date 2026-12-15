package com.yunshu.zhixue.modules.practice.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record WrongQuestionGroupsResponse(List<WrongGroup> groups) {

    public record WrongGroup(
            String courseId,
            String courseName,
            int count,
            List<WrongQuestionItem> questions
    ) {
    }

    public record WrongQuestionItem(WrongQuestionPublic question, OffsetDateTime lastWrongAt) {
    }

    public record WrongQuestionPublic(String id, String type, String stem) {
    }
}