package com.yunshu.zhixue.modules.content.mapper;

import com.yunshu.zhixue.modules.content.mapper.row.ContentCourseRow;
import com.yunshu.zhixue.modules.content.mapper.row.ContentDirectionRow;
import com.yunshu.zhixue.modules.content.mapper.row.ContentOptionRows.CourseOption;
import com.yunshu.zhixue.modules.content.mapper.row.ContentOptionRows.DirectionOption;
import com.yunshu.zhixue.modules.content.mapper.row.ContentOptionRows.StageOption;
import com.yunshu.zhixue.modules.content.mapper.row.ContentStageRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 内容管理列表 / 选项查询。包含派生数量与推荐标记。
 */
@Mapper
public interface ContentQueryMapper {

    @Select("""
            <script>
            SELECT COUNT(*) FROM learning_direction ld
            WHERE 1 = 1
            <if test="status != null"> AND ld.status = #{status}</if>
            <if test="keyword != null"> AND ld.name LIKE CONCAT('%', #{keyword}, '%')</if>
            </script>
            """)
    long countDirections(@Param("status") String status, @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT ld.id, ld.name, ld.description, ld.sort_order, ld.status,
                   ld.created_by, ld.updated_by, ld.reviewed_by, ld.reviewed_at,
                   ld.reject_reason, ld.created_at, ld.updated_at,
                   (SELECT COUNT(*) FROM learning_stage ls
                    WHERE ls.direction_id = ld.id) AS stage_count,
                   (SELECT COUNT(*) FROM course c
                    JOIN learning_stage ls2 ON ls2.id = c.stage_id
                    WHERE ls2.direction_id = ld.id) AS course_count
            FROM learning_direction ld
            WHERE 1 = 1
            <if test="status != null"> AND ld.status = #{status}</if>
            <if test="keyword != null"> AND ld.name LIKE CONCAT('%', #{keyword}, '%')</if>
            ORDER BY ld.sort_order, ld.id
            LIMIT #{pageSize} OFFSET #{offset}
            </script>
            """)
    List<ContentDirectionRow> selectDirections(@Param("status") String status,
                                               @Param("keyword") String keyword,
                                               @Param("offset") int offset,
                                               @Param("pageSize") int pageSize);

    @Select("""
            <script>
            SELECT COUNT(*) FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE 1 = 1
            <if test="status != null"> AND ls.status = #{status}</if>
            <if test="directionId != null"> AND ls.direction_id = #{directionId}</if>
            <if test="keyword != null">
              AND (ls.name LIKE CONCAT('%', #{keyword}, '%')
                   OR ld.name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            </script>
            """)
    long countStages(@Param("status") String status, @Param("directionId") Long directionId,
                     @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT ls.id, ls.direction_id, ld.name AS direction_name, ls.name, ls.description,
                   ls.sort_order, ls.status, ls.created_by, ls.updated_by, ls.reviewed_by,
                   ls.reviewed_at, ls.reject_reason, ls.created_at, ls.updated_at,
                   (SELECT COUNT(*) FROM course c WHERE c.stage_id = ls.id) AS course_count
            FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE 1 = 1
            <if test="status != null"> AND ls.status = #{status}</if>
            <if test="directionId != null"> AND ls.direction_id = #{directionId}</if>
            <if test="keyword != null">
              AND (ls.name LIKE CONCAT('%', #{keyword}, '%')
                   OR ld.name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY ld.sort_order, ld.id, ls.sort_order, ls.id
            LIMIT #{pageSize} OFFSET #{offset}
            </script>
            """)
    List<ContentStageRow> selectStages(@Param("status") String status,
                                       @Param("directionId") Long directionId,
                                       @Param("keyword") String keyword,
                                       @Param("offset") int offset,
                                       @Param("pageSize") int pageSize);

    @Select("""
            <script>
            SELECT COUNT(*) FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE 1 = 1
            <if test="status != null"> AND c.status = #{status}</if>
            <if test="stageId != null"> AND c.stage_id = #{stageId}</if>
            <if test="directionId != null"> AND ls.direction_id = #{directionId}</if>
            <if test="difficulty != null"> AND c.difficulty = #{difficulty}</if>
            <if test="keyword != null">
              AND (c.name LIKE CONCAT('%', #{keyword}, '%')
                   OR c.bvid LIKE CONCAT('%', #{keyword}, '%')
                   OR ls.name LIKE CONCAT('%', #{keyword}, '%')
                   OR ld.name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            </script>
            """)
    long countCourses(@Param("status") String status, @Param("stageId") Long stageId,
                      @Param("directionId") Long directionId, @Param("difficulty") String difficulty,
                      @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT c.id, c.stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, c.sort_order, c.status,
                   EXISTS (SELECT 1 FROM recommended_course rc WHERE rc.course_id = c.id)
                     AS is_recommended,
                   c.created_by, c.updated_by, c.reviewed_by, c.reviewed_at,
                   c.reject_reason, c.created_at, c.updated_at
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE 1 = 1
            <if test="status != null"> AND c.status = #{status}</if>
            <if test="stageId != null"> AND c.stage_id = #{stageId}</if>
            <if test="directionId != null"> AND ls.direction_id = #{directionId}</if>
            <if test="difficulty != null"> AND c.difficulty = #{difficulty}</if>
            <if test="keyword != null">
              AND (c.name LIKE CONCAT('%', #{keyword}, '%')
                   OR c.bvid LIKE CONCAT('%', #{keyword}, '%')
                   OR ls.name LIKE CONCAT('%', #{keyword}, '%')
                   OR ld.name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY ld.sort_order, ld.id, ls.sort_order, ls.id, c.sort_order, c.id
            LIMIT #{pageSize} OFFSET #{offset}
            </script>
            """)
    List<ContentCourseRow> selectCourses(@Param("status") String status,
                                         @Param("stageId") Long stageId,
                                         @Param("directionId") Long directionId,
                                         @Param("difficulty") String difficulty,
                                         @Param("keyword") String keyword,
                                         @Param("offset") int offset,
                                         @Param("pageSize") int pageSize);

    @Select("""
            SELECT ld.id, ld.name, ld.description, ld.sort_order, ld.status,
                   ld.created_by, ld.updated_by, ld.reviewed_by, ld.reviewed_at,
                   ld.reject_reason, ld.created_at, ld.updated_at,
                   (SELECT COUNT(*) FROM learning_stage ls
                    WHERE ls.direction_id = ld.id) AS stage_count,
                   (SELECT COUNT(*) FROM course c
                    JOIN learning_stage ls2 ON ls2.id = c.stage_id
                    WHERE ls2.direction_id = ld.id) AS course_count
            FROM learning_direction ld
            WHERE ld.id = #{id}
            """)
    ContentDirectionRow selectDirectionById(@Param("id") Long id);

    @Select("""
            SELECT ls.id, ls.direction_id, ld.name AS direction_name, ls.name, ls.description,
                   ls.sort_order, ls.status, ls.created_by, ls.updated_by, ls.reviewed_by,
                   ls.reviewed_at, ls.reject_reason, ls.created_at, ls.updated_at,
                   (SELECT COUNT(*) FROM course c WHERE c.stage_id = ls.id) AS course_count
            FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE ls.id = #{id}
            """)
    ContentStageRow selectStageById(@Param("id") Long id);

    @Select("""
            SELECT c.id, c.stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, c.sort_order, c.status,
                   EXISTS (SELECT 1 FROM recommended_course rc WHERE rc.course_id = c.id)
                     AS is_recommended,
                   c.created_by, c.updated_by, c.reviewed_by, c.reviewed_at,
                   c.reject_reason, c.created_at, c.updated_at
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE c.id = #{id}
            """)
    ContentCourseRow selectCourseById(@Param("id") Long id);

    @Select("SELECT id, name, status, sort_order FROM learning_direction ORDER BY sort_order, id")
    List<DirectionOption> selectDirectionOptions();

    @Select("""
            SELECT ls.id, ls.name, ls.direction_id, ld.name AS direction_name,
                   ls.status, ls.sort_order
            FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id
            ORDER BY ld.sort_order, ld.id, ls.sort_order, ls.id
            """)
    List<StageOption> selectStageOptions();

    @Select("""
            SELECT c.id, c.name, c.stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   c.cover_url, c.cover_file_id, c.status, c.sort_order
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            ORDER BY ld.sort_order, ld.id, ls.sort_order, ls.id, c.sort_order, c.id
            """)
    List<CourseOption> selectCourseOptions();

    @Select("SELECT course_id FROM recommended_course ORDER BY sort_order, id")
    List<Long> selectRecommendedCourseIds();
}