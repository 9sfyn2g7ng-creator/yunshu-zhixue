package com.yunshu.zhixue.modules.analytics.mapper;

import com.yunshu.zhixue.modules.analytics.mapper.row.ActivityRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.CourseViewRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.ExamStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.InterviewStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.PracticeStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.StageCompletionRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.StudentStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.TrendRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 看板聚合查询。全部直接读取原始业务表，不维护汇总表。
 */
@Mapper
public interface DashboardMapper {

    @Select("""
            SELECT COUNT(*) AS total_registered,
                   COALESCE(SUM(status IN ('active','disabled')), 0) AS active_students,
                   COALESCE(SUM(status = 'cancelled'), 0) AS cancelled_students,
                   COALESCE(SUM(created_at >= #{start} AND created_at < #{end}), 0) AS new_students
            FROM student
            """)
    StudentStatsRow selectStudentStats(@Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    @Select("""
            SELECT COUNT(DISTINCT CASE
                     WHEN login_at >= #{dayStart} AND login_at < #{dayEnd} THEN student_id END) AS dau,
                   COUNT(DISTINCT CASE
                     WHEN login_at >= #{weekStart} AND login_at < #{dayEnd} THEN student_id END) AS wau
            FROM student_login_log
            WHERE login_at >= #{weekStart} AND login_at < #{dayEnd}
            """)
    ActivityRow selectActivity(@Param("weekStart") LocalDateTime weekStart,
                               @Param("dayStart") LocalDateTime dayStart,
                               @Param("dayEnd") LocalDateTime dayEnd);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE lr.completed_at >= #{start} AND lr.completed_at &lt; #{end}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            </script>
            """)
    long countCompletedCourses(@Param("start") LocalDateTime start,
                               @Param("end") LocalDateTime end,
                               @Param("directionId") Long directionId,
                               @Param("stageId") Long stageId);

    @Select("""
            <script>
            WITH stage_required AS (
              SELECT c.stage_id, COUNT(*) AS total_required
              FROM course c
              WHERE c.status = 'online' AND c.is_required = 1
              GROUP BY c.stage_id
            ),
            started_students AS (
              SELECT DISTINCT u.stage_id, u.student_id
              FROM (
                SELECT c.stage_id AS stage_id, lr.student_id
                FROM learning_record lr
                JOIN course c ON c.id = lr.course_id
                UNION ALL
                SELECT CASE WHEN p.course_id IS NOT NULL THEN pc.stage_id ELSE p.stage_id END AS stage_id,
                       p.student_id
                FROM practice_session p
                LEFT JOIN course pc ON pc.id = p.course_id
                WHERE p.course_id IS NOT NULL OR p.stage_id IS NOT NULL
              ) u
              WHERE u.stage_id IS NOT NULL
            ),
            completed_counts AS (
              SELECT c.stage_id, lr.student_id, COUNT(DISTINCT c.id) AS done
              FROM learning_record lr
              JOIN course c ON c.id = lr.course_id
              WHERE c.status = 'online' AND c.is_required = 1 AND lr.completed_at IS NOT NULL
              GROUP BY c.stage_id, lr.student_id
            )
            SELECT ls.id AS stage_id, ld.id AS direction_id, ld.name AS direction_name,
                   sr.total_required,
                   COUNT(DISTINCT st.student_id) AS started_students,
                   COUNT(DISTINCT CASE WHEN cc.done = sr.total_required THEN st.student_id END)
                     AS completed_students
            FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id
            JOIN stage_required sr ON sr.stage_id = ls.id
            LEFT JOIN started_students st ON st.stage_id = ls.id
            LEFT JOIN completed_counts cc ON cc.stage_id = ls.id AND cc.student_id = st.student_id
            WHERE ld.status = 'online' AND ls.status = 'online'
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            GROUP BY ls.id, ld.id, ld.name, sr.total_required, ld.sort_order, ls.sort_order
            ORDER BY ld.sort_order, ls.sort_order
            </script>
            """)
    List<StageCompletionRow> selectStageCompletion(@Param("directionId") Long directionId,
                                                   @Param("stageId") Long stageId);

    @Select("""
            <script>
            SELECT COALESCE(SUM(CASE WHEN p.mode &lt;&gt; 'exam' THEN 1 ELSE 0 END), 0) AS practice_count,
                   COALESCE(SUM(CASE WHEN p.mode = 'exam' THEN 1 ELSE 0 END), 0) AS exam_count
            FROM practice_session p
            LEFT JOIN course pc ON pc.id = p.course_id
            LEFT JOIN learning_stage ls ON ls.id = COALESCE(p.stage_id, pc.stage_id)
            LEFT JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE p.status = 'submitted'
              AND p.submitted_at >= #{start} AND p.submitted_at &lt; #{end}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            </script>
            """)
    PracticeStatsRow selectPracticeStats(@Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end,
                                         @Param("directionId") Long directionId,
                                         @Param("stageId") Long stageId);

    @Select("""
            <script>
            SELECT ROUND(AVG(x.score_pct), 1) AS avg_score,
                   ROUND(SUM(CASE WHEN x.score_pct &gt;= 60 THEN 1 ELSE 0 END)
                         / NULLIF(COUNT(*), 0) * 100, 1) AS pass_rate
            FROM (
              SELECT p.id,
                     SUM(a.score) / NULLIF(SUM(a.max_score), 0) * 100 AS score_pct
              FROM practice_session p
              JOIN practice_answer a ON a.session_id = p.id
              LEFT JOIN course pc ON pc.id = p.course_id
              LEFT JOIN learning_stage ls ON ls.id = COALESCE(p.stage_id, pc.stage_id)
              LEFT JOIN learning_direction ld ON ld.id = ls.direction_id
              WHERE p.mode = 'exam'
                AND p.status = 'submitted'
                AND p.grading_status = 'completed'
                AND p.submitted_at >= #{start} AND p.submitted_at &lt; #{end}
                AND a.score IS NOT NULL
              <if test="directionId != null"> AND ld.id = #{directionId}</if>
              <if test="stageId != null"> AND ls.id = #{stageId}</if>
              GROUP BY p.id
            ) x
            </script>
            """)
    ExamStatsRow selectExamStats(@Param("start") LocalDateTime start,
                                 @Param("end") LocalDateTime end,
                                 @Param("directionId") Long directionId,
                                 @Param("stageId") Long stageId);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM wrong_question wq
            JOIN question q ON q.id = wq.question_id
            JOIN course c ON c.id = q.course_id
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE 1 = 1
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            </script>
            """)
    long countWrongQuestions(@Param("directionId") Long directionId,
                             @Param("stageId") Long stageId);

    @Select("""
            <script>
            SELECT COUNT(*) AS interview_count,
                   ROUND(AVG(r.total_score), 1) AS avg_total_score,
                   ROUND(AVG(r.basic_score), 1) AS avg_basic_score,
                   ROUND(AVG(r.project_score), 1) AS avg_project_score,
                   ROUND(AVG(r.expression_score), 1) AS avg_expression_score,
                   COALESCE(SUM(r.download_count), 0) AS report_download_count
            FROM interview_session s
            LEFT JOIN interview_report r ON r.session_id = s.id
            JOIN learning_direction ld ON ld.id = s.direction_id
            WHERE s.submitted_at >= #{start} AND s.submitted_at &lt; #{end}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            </script>
            """)
    InterviewStatsRow selectInterviewStats(@Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end,
                                           @Param("directionId") Long directionId);

    @Select("""
            SELECT DATE(login_at) AS day, COUNT(DISTINCT student_id) AS value
            FROM student_login_log
            WHERE login_at >= #{start} AND login_at < #{end}
            GROUP BY DATE(login_at)
            ORDER BY day
            """)
    List<TrendRow> selectActiveTrend(@Param("start") LocalDateTime start,
                                     @Param("end") LocalDateTime end);

    @Select("""
            <script>
            SELECT DATE(p.submitted_at) AS day, COUNT(*) AS value
            FROM practice_session p
            LEFT JOIN course pc ON pc.id = p.course_id
            LEFT JOIN learning_stage ls ON ls.id = COALESCE(p.stage_id, pc.stage_id)
            LEFT JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE p.status = 'submitted'
              AND p.submitted_at >= #{start} AND p.submitted_at &lt; #{end}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            GROUP BY DATE(p.submitted_at)
            ORDER BY day
            </script>
            """)
    List<TrendRow> selectPracticeTrend(@Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end,
                                       @Param("directionId") Long directionId,
                                       @Param("stageId") Long stageId);

    @Select("""
            <script>
            SELECT DATE(s.submitted_at) AS day, COUNT(*) AS value
            FROM interview_session s
            JOIN learning_direction ld ON ld.id = s.direction_id
            WHERE s.submitted_at >= #{start} AND s.submitted_at &lt; #{end}
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            GROUP BY DATE(s.submitted_at)
            ORDER BY day
            </script>
            """)
    List<TrendRow> selectInterviewTrend(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end,
                                        @Param("directionId") Long directionId);

    @Select("""
            <script>
            SELECT c.id AS course_id, c.name AS course_name,
                   ld.name AS direction_name, ls.name AS stage_name,
                   COUNT(DISTINCT lr.student_id) AS viewer_count,
                   COUNT(DISTINCT CASE WHEN lr.completed_at IS NOT NULL THEN lr.student_id END)
                     AS completed_count
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id AND ls.status = 'online'
            JOIN learning_direction ld ON ld.id = ls.direction_id AND ld.status = 'online'
            LEFT JOIN learning_record lr ON lr.course_id = c.id
            WHERE c.status = 'online'
            <if test="directionId != null"> AND ld.id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            GROUP BY c.id, c.name, ld.id, ld.name, ls.id, ls.name
            ORDER BY viewer_count DESC, c.id
            LIMIT 10
            </script>
            """)
    List<CourseViewRow> selectCourseViews(@Param("directionId") Long directionId,
                                          @Param("stageId") Long stageId);

    @Select("SELECT direction_id FROM learning_stage WHERE id = #{stageId}")
    Long selectStageDirectionId(@Param("stageId") Long stageId);
}