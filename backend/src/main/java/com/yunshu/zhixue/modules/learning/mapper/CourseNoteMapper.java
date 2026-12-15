package com.yunshu.zhixue.modules.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.learning.entity.CourseNote;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CourseNoteMapper extends BaseMapper<CourseNote> {

    @Select("""
            <script>
            SELECT c.id, c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, lr.last_page, lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   n.content AS note_content, n.page AS note_page, n.updated_at AS note_updated_at,
                   CASE WHEN lr.completed_at IS NOT NULL THEN 1 ELSE 0 END AS is_completed,
                   ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name
            FROM course_note n
            JOIN course c ON c.id = n.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = n.student_id
            LEFT JOIN course_favorite cf ON cf.course_id = c.id AND cf.student_id = n.student_id
            WHERE n.student_id = #{studentId}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="keyword != null and keyword != ''">
              AND (c.name LIKE CONCAT('%', #{keyword}, '%')
                   OR n.content LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY n.updated_at DESC, n.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<HomeCourseRow> selectNotes(@Param("studentId") Long studentId,
                                    @Param("directionId") Long directionId,
                                    @Param("stageId") Long stageId,
                                    @Param("keyword") String keyword,
                                    @Param("offset") long offset,
                                    @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM course_note n
            JOIN course c ON c.id = n.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            WHERE n.student_id = #{studentId}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="keyword != null and keyword != ''">
              AND (c.name LIKE CONCAT('%', #{keyword}, '%')
                   OR n.content LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            </script>
            """)
    long countNotes(@Param("studentId") Long studentId,
                    @Param("directionId") Long directionId,
                    @Param("stageId") Long stageId,
                    @Param("keyword") String keyword);

    @Select("""
            SELECT c.id, c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, lr.last_page, lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   n.content AS note_content, n.page AS note_page, n.updated_at AS note_updated_at,
                   CASE WHEN lr.completed_at IS NOT NULL THEN 1 ELSE 0 END AS is_completed,
                   ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name
            FROM course_note n
            JOIN course c ON c.id = n.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = n.student_id
            LEFT JOIN course_favorite cf ON cf.course_id = c.id AND cf.student_id = n.student_id
            WHERE n.student_id = #{studentId} AND n.course_id = #{courseId}
            LIMIT 1
            """)
    HomeCourseRow selectNote(@Param("studentId") Long studentId,
                             @Param("courseId") Long courseId);
}