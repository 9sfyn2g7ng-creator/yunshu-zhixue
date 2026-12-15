package com.yunshu.zhixue.modules.content.mapper.row;

import lombok.Data;

public final class ContentOptionRows {

    private ContentOptionRows() {
    }

    @Data
    public static class DirectionOption {
        private Long id;
        private String name;
        private String status;
        private Integer sortOrder;
    }

    @Data
    public static class StageOption {
        private Long id;
        private String name;
        private Long directionId;
        private String directionName;
        private String status;
        private Integer sortOrder;
    }

    @Data
    public static class CourseOption {
        private Long id;
        private String name;
        private Long stageId;
        private String stageName;
        private Long directionId;
        private String directionName;
        private String coverUrl;
        private Long coverFileId;
        private String status;
        private Integer sortOrder;
    }
}