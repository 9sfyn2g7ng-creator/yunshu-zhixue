package com.yunshu.zhixue.modules.question.service;

import com.yunshu.zhixue.modules.question.dto.QuestionBankOptionsResponse;
import com.yunshu.zhixue.modules.question.mapper.QuestionBankOptionsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QuestionBankOptionsService {

    private final QuestionBankOptionsMapper optionsMapper;

    public QuestionBankOptionsResponse options() {
        List<QuestionBankOptionsResponse.DirectionOption> directions =
                optionsMapper.selectDirections().stream()
                        .map(row -> new QuestionBankOptionsResponse.DirectionOption(
                                String.valueOf(row.getId()), row.getName(), row.getStatus()))
                        .toList();
        List<QuestionBankOptionsResponse.CourseOption> courses =
                optionsMapper.selectCourses().stream()
                        .map(row -> new QuestionBankOptionsResponse.CourseOption(
                                String.valueOf(row.getId()),
                                row.getName(),
                                String.valueOf(row.getDirectionId()),
                                row.getDirectionName(),
                                String.valueOf(row.getStageId()),
                                row.getStageName(),
                                row.getStatus()))
                        .toList();
        return new QuestionBankOptionsResponse(directions, courses);
    }
}