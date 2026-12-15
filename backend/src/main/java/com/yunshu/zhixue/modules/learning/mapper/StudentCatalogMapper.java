package com.yunshu.zhixue.modules.learning.mapper;

import com.yunshu.zhixue.modules.learning.mapper.row.DirectionCourseRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StudentCatalogMapper {

    @Select("""
            SELECT ls.id AS stage_id, ls.name AS stage_name, ls.description AS stage_description,
                   ls.sort_order AS stage_sort,
                   ld.id AS direction_id, ld.name AS direction_name,
                   c.id AS course_id, c.name AS course_name, c.description AS course_description,
                   c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid, c.duration_seconds, c.video_count,
                   c.up_name, c.difficulty, c.tags, c.is_required, c.sort_order AS course_sort,
                   lr.last_page, lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   CASE WHEN c.id IS NOT NULL AND lr.completed_at IS NOT NULL THEN 1 ELSE 0 END
                     AS is_completed
            FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN course c ON c.stage_id = ls.id AND c.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = #{studentId}
            LEFT JOIN course_favorite cf ON cf.course_id = c.id AND cf.student_id = #{studentId}
            WHERE ls.status = 'online' AND ld.id = #{directionId}
            ORDER BY ls.sort_order, ls.id, c.sort_order, c.id
            """)
    List<DirectionCourseRow> selectDirectionCourses(@Param("studentId") Long studentId,
                                                    @Param("directionId") Long directionId);
}