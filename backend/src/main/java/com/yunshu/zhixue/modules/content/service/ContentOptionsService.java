package com.yunshu.zhixue.modules.content.service;

import com.yunshu.zhixue.modules.content.dto.ContentOptionsResponse;
import com.yunshu.zhixue.modules.content.mapper.ContentQueryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ContentOptionsService {

    private final ContentQueryMapper queryMapper;

    public ContentOptionsResponse options() {
        return new ContentOptionsResponse(
                queryMapper.selectDirectionOptions().stream()
                        .map(row -> new ContentOptionsResponse.DirectionOption(
                                String.valueOf(row.getId()), row.getName(), row.getStatus(),
                                row.getSortOrder() == null ? 0 : row.getSortOrder()))
                        .toList(),
                queryMapper.selectStageOptions().stream()
                        .map(row -> new ContentOptionsResponse.StageOption(
                                String.valueOf(row.getId()), row.getName(),
                                String.valueOf(row.getDirectionId()), row.getDirectionName(),
                                row.getStatus(), row.getSortOrder() == null ? 0 : row.getSortOrder()))
                        .toList(),
                queryMapper.selectCourseOptions().stream()
                        .map(row -> new ContentOptionsResponse.CourseOption(
                                String.valueOf(row.getId()), row.getName(),
                                String.valueOf(row.getStageId()), row.getStageName(),
                                String.valueOf(row.getDirectionId()), row.getDirectionName(),
                                coverImageUrl(row.getCoverFileId(), row.getCoverUrl()),
                                row.getStatus(), row.getSortOrder() == null ? 0 : row.getSortOrder()))
                        .toList());
    }

    private String coverImageUrl(Long coverFileId, String coverUrl) {
        return coverFileId == null ? coverUrl : "/api/v1/course-covers/" + coverFileId;
    }
}