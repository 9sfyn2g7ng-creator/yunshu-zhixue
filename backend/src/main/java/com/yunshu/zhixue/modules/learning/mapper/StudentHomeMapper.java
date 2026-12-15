package com.yunshu.zhixue.modules.learning.mapper;

import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeDirectionRow;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeSummaryRow;
import com.yunshu.zhixue.modules.learning.mapper.row.LearningActivityRow;
import com.yunshu.zhixue.modules.learning.mapper.row.PracticeActivityRow;
import com.yunshu.zhixue.modules.learning.mapper.row.StageProgressRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 学员首页 / 学习记录查询。只读取已上架内容。
 */
@Mapper
public interface StudentHomeMapper {

    @Select("""
            SELECT ld.id, ld.name, ld.description,
                   (SELECT COUNT(*) FROM learning_stage ls
                    WHERE ls.direction_id = ld.id AND ls.status = 'online') AS stage_count,
                   (SELECT COUNT(*) FROM course c
                    JOIN learning_stage ls2 ON ls2.id = c.stage_id
                    WHERE ls2.direction_id = ld.id AND ls2.status = 'online'
                      AND c.status = 'online' AND c.is_required = 1) AS course_count,
                   (SELECT COUNT(DISTINCT lr.course_id) FROM learning_record lr
                    JOIN course c2 ON c2.id = lr.course_id
                    JOIN learning_stage ls3 ON ls3.id = c2.stage_id
                    WHERE lr.student_id = #{studentId} AND lr.completed_at IS NOT NULL
                      AND c2.status = 'online' AND c2.is_required = 1
                      AND ls3.direction_id = ld.id) AS completed_courses
            FROM learning_direction ld
            WHERE ld.status = 'online'
            ORDER BY ld.sort_order, ld.id
            """)
    List<HomeDirectionRow> selectDirections(@Param("studentId") Long studentId);

    @Select("""
            SELECT c.id, c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, lr.last_page,
                   lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   CASE WHEN lr.completed_at IS NOT NULL THEN 1 ELSE 0 END AS is_completed,
                   ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name
            FROM recommended_course rc
            JOIN course c ON c.id = rc.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = #{studentId}
            LEFT JOIN course_favorite cf ON cf.course_id = c.id AND cf.student_id = #{studentId}
            ORDER BY rc.sort_order, rc.id
            """)
    List<HomeCourseRow> selectRecommendedCourses(@Param("studentId") Long studentId);

    @Select("""
            SELECT c.id, c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, lr.last_page,
                   lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   CASE WHEN lr.completed_at IS NOT NULL THEN 1 ELSE 0 END AS is_completed,
                   ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = #{studentId}
            LEFT JOIN course_favorite cf ON cf.course_id = c.id AND cf.student_id = #{studentId}
            WHERE c.id = #{courseId} AND c.status = 'online'
            """)
    HomeCourseRow selectCourse(@Param("studentId") Long studentId,
                               @Param("courseId") Long courseId);

    @Select("""
            SELECT lr.course_id, lr.last_viewed_at, lr.completed_at,
                   GREATEST(
                     COALESCE(lr.last_viewed_at, CAST('1970-01-01 00:00:00' AS DATETIME)),
                     COALESCE(lr.completed_at, CAST('1970-01-01 00:00:00' AS DATETIME))
                   ) AS activity_at
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            WHERE lr.student_id = #{studentId}
            ORDER BY activity_at DESC, lr.id DESC
            LIMIT 1
            """)
    LearningActivityRow selectLatestLearningActivity(@Param("studentId") Long studentId);

    @Select("""
            SELECT p.course_id, p.stage_id, p.last_activity_at AS activity_at
            FROM practice_session p
            WHERE p.student_id = #{studentId}
            ORDER BY p.last_activity_at DESC, p.id DESC
            LIMIT 1
            """)
    PracticeActivityRow selectLatestPracticeActivity(@Param("studentId") Long studentId);

    @Select("""
            <script>
            SELECT c.id
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id
              AND lr.student_id = #{studentId} AND lr.completed_at IS NOT NULL
            WHERE c.status = 'online' AND c.is_required = 1 AND lr.id IS NULL
            <if test="stageId != null"> AND c.stage_id = #{stageId}</if>
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            ORDER BY ld.sort_order, ls.sort_order, c.sort_order, c.id
            LIMIT 1
            </script>
            """)
    Long selectFirstIncompleteCourse(@Param("studentId") Long studentId,
                                     @Param("stageId") Long stageId,
                                     @Param("directionId") Long directionId);

    @Select("""
            SELECT ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   (SELECT COUNT(*) FROM course c2
                    WHERE c2.stage_id = ls.id AND c2.status = 'online'
                      AND c2.is_required = 1) AS total_required,
                   (SELECT COUNT(*) FROM learning_record lr
                    JOIN course c3 ON c3.id = lr.course_id
                    WHERE lr.student_id = #{studentId} AND lr.completed_at IS NOT NULL
                      AND c3.stage_id = ls.id AND c3.status = 'online'
                      AND c3.is_required = 1) AS completed_required
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            WHERE c.id = #{courseId} AND c.status = 'online'
            """)
    StageProgressRow selectStageProgress(@Param("studentId") Long studentId,
                                         @Param("courseId") Long courseId);

    @Select("""
            SELECT
              (SELECT COUNT(DISTINCT lr.course_id) FROM learning_record lr
               JOIN course c ON c.id = lr.course_id
               WHERE lr.student_id = #{studentId} AND lr.completed_at IS NOT NULL
                 AND c.status = 'online' AND c.is_required = 1) AS completed_courses,
              (SELECT COUNT(*) FROM practice_session
               WHERE student_id = #{studentId} AND status = 'submitted') AS practice_count,
              (SELECT COUNT(*) FROM wrong_question
               WHERE student_id = #{studentId}) AS wrong_count,
              (SELECT COUNT(*) FROM interview_session
               WHERE student_id = #{studentId}) AS interview_count
            """)
    HomeSummaryRow selectSummary(@Param("studentId") Long studentId);

    @Select("""
            <script>
            SELECT c.id, c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, lr.last_page, lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   CASE WHEN lr.completed_at IS NOT NULL THEN 1 ELSE 0 END AS is_completed,
                   ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN course_favorite cf ON cf.course_id = c.id AND cf.student_id = lr.student_id
            WHERE lr.student_id = #{studentId}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="status == 'completed'"> AND lr.completed_at IS NOT NULL</if>
            <if test="status == 'learning'"> AND lr.completed_at IS NULL</if>
            <if test="keyword != null and keyword != ''">
              AND c.name LIKE CONCAT('%', #{keyword}, '%')
            </if>
            ORDER BY GREATEST(
                       COALESCE(lr.last_viewed_at, CAST('1970-01-01 00:00:00' AS DATETIME)),
                       COALESCE(lr.completed_at, CAST('1970-01-01 00:00:00' AS DATETIME))
                     ) DESC, lr.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<HomeCourseRow> selectLearningHistory(@Param("studentId") Long studentId,
                                              @Param("directionId") Long directionId,
                                              @Param("stageId") Long stageId,
                                              @Param("status") String status,
                                              @Param("keyword") String keyword,
                                              @Param("offset") long offset,
                                              @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            WHERE lr.student_id = #{studentId}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="status == 'completed'"> AND lr.completed_at IS NOT NULL</if>
            <if test="status == 'learning'"> AND lr.completed_at IS NULL</if>
            <if test="keyword != null and keyword != ''">
              AND c.name LIKE CONCAT('%', #{keyword}, '%')
            </if>
            </script>
            """)
    long countLearningHistory(@Param("studentId") Long studentId,
                              @Param("directionId") Long directionId,
                              @Param("stageId") Long stageId,
                              @Param("status") String status,
                              @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT c.id, c.name, c.description, c.cover_url, c.cover_file_id, c.bilibili_url, c.bvid,
                   c.duration_seconds, c.video_count, c.up_name, c.difficulty, c.tags,
                   c.is_required, lr.last_page, lr.last_viewed_at, lr.completed_at,
                   cf.id AS favorite_id, cf.created_at AS favorited_at,
                   CASE WHEN lr.completed_at IS NOT NULL THEN 1 ELSE 0 END AS is_completed,
                   ls.id AS stage_id, ls.name AS stage_name,
                   ld.id AS direction_id, ld.name AS direction_name
            FROM course_favorite cf
            JOIN course c ON c.id = cf.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = cf.student_id
            WHERE cf.student_id = #{studentId}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="keyword != null and keyword != ''">
              AND c.name LIKE CONCAT('%', #{keyword}, '%')
            </if>
            ORDER BY cf.created_at DESC, cf.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<HomeCourseRow> selectFavorites(@Param("studentId") Long studentId,
                                        @Param("directionId") Long directionId,
                                        @Param("stageId") Long stageId,
                                        @Param("keyword") String keyword,
                                        @Param("offset") long offset,
                                        @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM course_favorite cf
            JOIN course c ON c.id = cf.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            WHERE cf.student_id = #{studentId}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="keyword != null and keyword != ''">
              AND c.name LIKE CONCAT('%', #{keyword}, '%')
            </if>
            </script>
            """)
    long countFavorites(@Param("studentId") Long studentId,
                        @Param("directionId") Long directionId,
                        @Param("stageId") Long stageId,
                        @Param("keyword") String keyword);
}