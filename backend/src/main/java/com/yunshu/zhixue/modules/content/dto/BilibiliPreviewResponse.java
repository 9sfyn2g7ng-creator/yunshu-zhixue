package com.yunshu.zhixue.modules.content.dto;

import java.util.List;

/**
 * B 站视频信息预览。只返回可自动填充的字段，阶段 / 难度 / 必修 / 排序 / 标签仍需人工选择。
 */
public record BilibiliPreviewResponse(
        String bilibiliUrl,
        String bvid,
        String name,
        String description,
        String upName,
        String coverUrl,
        String coverFileId,
        String coverImageUrl,
        Integer durationSeconds,
        Integer videoCount,
        String category,
        List<String> warnings
) {
}