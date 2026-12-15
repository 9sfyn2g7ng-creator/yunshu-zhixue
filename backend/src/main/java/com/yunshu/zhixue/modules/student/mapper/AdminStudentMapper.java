package com.yunshu.zhixue.modules.student.mapper;

import com.yunshu.zhixue.modules.student.mapper.row.AdminInterviewSessionRow;
import com.yunshu.zhixue.modules.student.mapper.row.AdminLearningRecordRow;
import com.yunshu.zhixue.modules.student.mapper.row.AdminPracticeSessionRow;
import com.yunshu.zhixue.modules.student.mapper.row.InterviewSummaryRow;
import com.yunshu.zhixue.modules.student.mapper.row.PracticeSummaryRow;
import com.yunshu.zhixue.modules.student.mapper.row.StudentCountRow;
import com.yunshu.zhixue.modules.student.mapper.row.StudentDirectionProgressRow;
import com.yunshu.zhixue.modules.student.mapper.row.StudentStatusCountRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * 后台学员列表 / 详情聚合查询。派生数据一律从学习、练习、面试原始记录计算。
 */
@Mapper
public interface AdminStudentMapper {

    @Select("SELECT status, COUNT(*) AS total FROM student GROUP BY status")
    List<StudentStatusCountRow> countByStatus();

    @Select("""
            <script>
            SELECT lr.student_id, COUNT(DISTINCT c.id) AS total
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id
            WHERE lr.student_id IN
              <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
              AND lr.completed_at IS NOT NULL
              AND c.status = 'online'
            GROUP BY lr.student_id
            </script>
            """)
    List<StudentCountRow> countCompletedCourses(@Param("ids") List<Long> ids);

    @Select("""
            <script>
            SELECT student_id, COUNT(*) AS total
            FROM practice_session
            WHERE student_id IN
              <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
              AND status = 'submitted'
            GROUP BY student_id
            </script>
            """)
    List<StudentCountRow> countPracticeSessions(@Param("ids") List<Long> ids);

    @Select("""
            <script>
            SELECT student_id, COUNT(*) AS total
            FROM interview_session
            WHERE student_id IN
              <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY student_id
            </script>
            """)
    List<StudentCountRow> countInterviewSessions(@Param("ids") List<Long> ids);

    /**
     * 每个学员最近产生学习活动的方向，以及该方向必修课完成进度。
     */
    @Select("""
            <script>
            SELECT q.student_id, q.direction_id, d.name AS direction_name, q.last_activity_at,
                   COUNT(DISTINCT c.id) AS total_required,
                   COUNT(DISTINCT CASE WHEN lr2.completed_at IS NOT NULL THEN c.id END) AS completed_required
            FROM (
              SELECT g.student_id, g.direction_id, g.last_activity_at,
                     ROW_NUMBER() OVER (
                       PARTITION BY g.student_id
                       ORDER BY g.last_activity_at DESC, g.direction_id ASC
                     ) AS rn
              FROM (
                SELECT lr.student_id, ls.direction_id,
                       GREATEST(
                         COALESCE(MAX(lr.last_viewed_at), CAST('1970-01-01 00:00:00' AS DATETIME)),
                         COALESCE(MAX(lr.completed_at), CAST('1970-01-01 00:00:00' AS DATETIME))
                       ) AS last_activity_at
                FROM learning_record lr
                JOIN course c0 ON c0.id = lr.course_id
                JOIN learning_stage ls ON ls.id = c0.stage_id
                WHERE lr.student_id IN
                  <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
                GROUP BY lr.student_id, ls.direction_id
              ) g
            ) q
            JOIN learning_direction d ON d.id = q.direction_id
            LEFT JOIN learning_stage s ON s.direction_id = q.direction_id
            LEFT JOIN course c ON c.stage_id = s.id AND c.status = 'online' AND c.is_required = 1
            LEFT JOIN learning_record lr2 ON lr2.course_id = c.id AND lr2.student_id = q.student_id
            WHERE q.rn = 1
            GROUP BY q.student_id, q.direction_id, d.name, q.last_activity_at
            </script>
            """)
    List<StudentDirectionProgressRow> selectDirectionProgress(@Param("ids") List<Long> ids);

    /**
     * 单个学员各方向 / 阶段的必修课完成进度，用于详情页。
     */
    @Select("""
            SELECT ld.id AS direction_id, ld.name AS direction_name,
                   ls.id AS stage_id, ls.name AS stage_name,
                   COUNT(DISTINCT c.id) AS total_required,
                   COUNT(DISTINCT CASE WHEN lr.completed_at IS NOT NULL THEN c.id END) AS completed_required
            FROM learning_direction ld
            JOIN learning_stage ls ON ls.direction_id = ld.id AND ls.status = 'online'
            JOIN course c ON c.stage_id = ls.id AND c.status = 'online' AND c.is_required = 1
            LEFT JOIN learning_record lr ON lr.course_id = c.id AND lr.student_id = #{studentId}
            WHERE ld.status = 'online'
            GROUP BY ld.id, ld.name, ls.id, ls.name, ld.sort_order, ls.sort_order
            ORDER BY ld.sort_order, ls.sort_order, ls.id
            """)
    List<StudentDirectionProgressRow> selectStageProgress(@Param("studentId") Long studentId);

    @Select("""
            SELECT COALESCE(SUM(CASE WHEN mode <> 'exam' THEN 1 ELSE 0 END), 0) AS practice_count,
                   COALESCE(SUM(CASE WHEN mode = 'exam' THEN 1 ELSE 0 END), 0) AS exam_count
            FROM practice_session
            WHERE student_id = #{studentId} AND status = 'submitted'
            """)
    PracticeSummaryRow selectPracticeSummary(@Param("studentId") Long studentId);

    @Select("""
            SELECT ROUND(AVG(x.score_pct), 1) AS avg_score
            FROM (
              SELECT s.id, SUM(a.score) / NULLIF(SUM(a.max_score), 0) * 100 AS score_pct
              FROM practice_session s
              JOIN practice_answer a ON a.session_id = s.id
              WHERE s.student_id = #{studentId}
                AND s.mode = 'exam'
                AND s.status = 'submitted'
                AND s.grading_status = 'completed'
                AND a.score IS NOT NULL
              GROUP BY s.id
            ) x
            """)
    BigDecimal selectExamAvgScore(@Param("studentId") Long studentId);

    @Select("SELECT COUNT(*) FROM wrong_question WHERE student_id = #{studentId}")
    long countWrongQuestions(@Param("studentId") Long studentId);

    @Select("""
            SELECT COUNT(*) AS interview_count, ROUND(AVG(r.total_score), 1) AS avg_total_score
            FROM interview_session s
            LEFT JOIN interview_report r ON r.session_id = s.id
            WHERE s.student_id = #{studentId}
            """)
    InterviewSummaryRow selectInterviewSummary(@Param("studentId") Long studentId);

    @Select("""
            SELECT r.id
            FROM interview_session s
            JOIN interview_report r ON r.session_id = s.id
            WHERE s.student_id = #{studentId}
            ORDER BY r.generated_at DESC, r.id DESC
            LIMIT 1
            """)
    Long selectLatestReportId(@Param("studentId") Long studentId);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id
            WHERE lr.student_id = #{studentId}
            <if test="status != null and status == 'completed'">
              AND lr.completed_at IS NOT NULL
            </if>
            <if test="status != null and status == 'viewed'">
              AND lr.last_viewed_at IS NOT NULL AND lr.completed_at IS NULL
            </if>
            </script>
            """)
    long countLearningRecords(@Param("studentId") Long studentId, @Param("status") String status);

    @Select("""
            <script>
            SELECT c.id AS course_id, c.name AS course_name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   ls.id AS stage_id, ls.name AS stage_name,
                   lr.last_viewed_at, lr.completed_at
            FROM learning_record lr
            JOIN course c ON c.id = lr.course_id
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE lr.student_id = #{studentId}
            <if test="status != null and status == 'completed'">
              AND lr.completed_at IS NOT NULL
            </if>
            <if test="status != null and status == 'viewed'">
              AND lr.last_viewed_at IS NOT NULL AND lr.completed_at IS NULL
            </if>
            ORDER BY GREATEST(
                       COALESCE(lr.last_viewed_at, CAST('1970-01-01 00:00:00' AS DATETIME)),
                       COALESCE(lr.completed_at, CAST('1970-01-01 00:00:00' AS DATETIME))
                     ) DESC,
                     lr.id DESC
            LIMIT #{pageSize} OFFSET #{offset}
            </script>
            """)
    List<AdminLearningRecordRow> selectLearningRecords(@Param("studentId") Long studentId,
                                                       @Param("status") String status,
                                                       @Param("offset") int offset,
                                                       @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM practice_session WHERE student_id = #{studentId}")
    long countPracticeSessionRows(@Param("studentId") Long studentId);

    @Select("""
            SELECT s.id, s.mode, s.title, s.question_count, s.status, s.grading_status, s.elapsed_ms,
                   s.submitted_at, s.created_at, s.last_activity_at,
                   COALESCE(SUM(CASE WHEN a.is_correct = 1 THEN 1 ELSE 0 END), 0) AS correct_count,
                   SUM(a.score) AS total_score,
                   SUM(a.max_score) AS total_max
            FROM practice_session s
            LEFT JOIN practice_answer a ON a.session_id = s.id
            WHERE s.student_id = #{studentId}
            GROUP BY s.id, s.mode, s.title, s.question_count, s.status, s.grading_status, s.elapsed_ms,
                     s.submitted_at, s.created_at, s.last_activity_at
            ORDER BY s.created_at DESC, s.id DESC
            LIMIT #{pageSize} OFFSET #{offset}
            """)
    List<AdminPracticeSessionRow> selectPracticeSessionRows(@Param("studentId") Long studentId,
                                                            @Param("offset") int offset,
                                                            @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM interview_session WHERE student_id = #{studentId}")
    long countInterviewSessionRows(@Param("studentId") Long studentId);

    @Select("""
            SELECT s.id, s.direction_id, d.name AS direction_name, s.difficulty, s.position, s.round,
                   s.status, r.total_score, s.started_at, s.submitted_at, s.created_at
            FROM interview_session s
            JOIN learning_direction d ON d.id = s.direction_id
            LEFT JOIN interview_report r ON r.session_id = s.id
            WHERE s.student_id = #{studentId}
            ORDER BY s.created_at DESC, s.id DESC
            LIMIT #{pageSize} OFFSET #{offset}
            """)
    List<AdminInterviewSessionRow> selectInterviewSessionRows(@Param("studentId") Long studentId,
                                                              @Param("offset") int offset,
                                                              @Param("pageSize") int pageSize);
}