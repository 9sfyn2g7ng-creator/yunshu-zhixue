package com.yunshu.zhixue.modules.practice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.practice.entity.PracticeSession;
import com.yunshu.zhixue.modules.practice.mapper.row.PracticeSessionSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PracticeSessionMapper extends BaseMapper<PracticeSession> {

    @Select("""
            <script>
            SELECT s.* FROM (
              SELECT ps.id, ps.mode, ps.title, ps.question_count, ps.status, ps.grading_status,
                     ps.elapsed_ms + CASE
                       WHEN ps.timer_state = 'running' AND ps.last_resumed_at IS NOT NULL
                       THEN TIMESTAMPDIFF(MICROSECOND, ps.last_resumed_at, NOW(3)) DIV 1000
                       ELSE 0 END AS elapsed_ms,
                     ps.submitted_at, ps.created_at, ps.last_activity_at,
                     COALESCE((SELECT COUNT(*) FROM practice_answer pa
                               WHERE pa.session_id = ps.id AND pa.is_correct = 1), 0) AS correct_count,
                     COALESCE((SELECT SUM(pa.score) FROM practice_answer pa
                               WHERE pa.session_id = ps.id), 0) AS score_sum,
                     COALESCE((SELECT SUM(pa.max_score) FROM practice_answer pa
                               WHERE pa.session_id = ps.id), 0) AS max_sum
              FROM practice_session ps
              LEFT JOIN course c ON c.id = ps.course_id
              LEFT JOIN learning_stage ls ON ls.id = COALESCE(ps.stage_id, c.stage_id)
              WHERE ps.student_id = #{studentId}
              <if test="status != null"> AND ps.status = #{status}</if>
              <if test="mode == 'all'"> AND ps.mode &lt;&gt; 'wrong'</if>
              <if test="mode != null and mode != 'all'"> AND ps.mode = #{mode}</if>
              <if test="directionId != null"> AND ls.direction_id = #{directionId}</if>
              <if test="stageId != null"> AND ls.id = #{stageId}</if>
              <if test="courseId != null"> AND ps.course_id = #{courseId}</if>
              <if test="questionCount != null"> AND ps.question_count = #{questionCount}</if>
              <if test="startAt != null"> AND ps.created_at &gt;= #{startAt}</if>
              <if test="endAtExclusive != null"> AND ps.created_at &lt; #{endAtExclusive}</if>
                AND (ps.status &lt;&gt; 'in_progress' OR EXISTS (
                  SELECT 1 FROM practice_answer pa2
                  WHERE pa2.session_id = ps.id AND pa2.answer_value IS NOT NULL
                ))
            ) s
            <choose>
              <when test="sort == 'result_desc'">
                ORDER BY CASE WHEN s.status = 'submitted' THEN 0 ELSE 1 END,
                         COALESCE(CASE WHEN s.mode = 'exam'
                                       THEN s.score_sum / NULLIF(s.max_sum, 0)
                                       ELSE s.correct_count / NULLIF(s.question_count, 0)
                                  END, 0) DESC,
                         s.last_activity_at DESC, s.id DESC
              </when>
              <when test="sort == 'result_asc'">
                ORDER BY CASE WHEN s.status = 'submitted' THEN 0 ELSE 1 END,
                         COALESCE(CASE WHEN s.mode = 'exam'
                                       THEN s.score_sum / NULLIF(s.max_sum, 0)
                                       ELSE s.correct_count / NULLIF(s.question_count, 0)
                                  END, 0) ASC,
                         s.last_activity_at DESC, s.id DESC
              </when>
              <otherwise>
                ORDER BY s.last_activity_at DESC, s.id DESC
              </otherwise>
            </choose>
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<PracticeSessionSummaryRow> selectSummaries(@Param("studentId") Long studentId,
                                                    @Param("status") String status,
                                                    @Param("mode") String mode,
                                                    @Param("directionId") Long directionId,
                                                    @Param("stageId") Long stageId,
                                                    @Param("courseId") Long courseId,
                                                    @Param("questionCount") Integer questionCount,
                                                    @Param("startAt") LocalDateTime startAt,
                                                    @Param("endAtExclusive") LocalDateTime endAtExclusive,
                                                    @Param("sort") String sort,
                                                    @Param("offset") long offset,
                                                    @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM practice_session ps
            LEFT JOIN course c ON c.id = ps.course_id
            LEFT JOIN learning_stage ls ON ls.id = COALESCE(ps.stage_id, c.stage_id)
            WHERE ps.student_id = #{studentId}
            <if test="status != null"> AND ps.status = #{status}</if>
            <if test="mode == 'all'"> AND ps.mode &lt;&gt; 'wrong'</if>
            <if test="mode != null and mode != 'all'"> AND ps.mode = #{mode}</if>
            <if test="directionId != null"> AND ls.direction_id = #{directionId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            <if test="courseId != null"> AND ps.course_id = #{courseId}</if>
            <if test="questionCount != null"> AND ps.question_count = #{questionCount}</if>
            <if test="startAt != null"> AND ps.created_at &gt;= #{startAt}</if>
            <if test="endAtExclusive != null"> AND ps.created_at &lt; #{endAtExclusive}</if>
              AND (ps.status &lt;&gt; 'in_progress' OR EXISTS (
                SELECT 1 FROM practice_answer pa2
                WHERE pa2.session_id = ps.id AND pa2.answer_value IS NOT NULL
              ))
            </script>
            """)
    long countSummaries(@Param("studentId") Long studentId,
                        @Param("status") String status,
                        @Param("mode") String mode,
                        @Param("directionId") Long directionId,
                        @Param("stageId") Long stageId,
                        @Param("courseId") Long courseId,
                        @Param("questionCount") Integer questionCount,
                        @Param("startAt") LocalDateTime startAt,
                        @Param("endAtExclusive") LocalDateTime endAtExclusive);

    /**
     * 顺序练习续刷：同一学员 + 同一范围 + 同一题量存在未提交会话时返回该会话。
     */
    @Select("""
            <script>
            SELECT * FROM practice_session
            WHERE student_id = #{studentId}
              AND mode = #{mode}
              AND order_type = 'sequence'
              AND question_count = #{count}
              AND status = 'in_progress'
              AND (expires_at IS NULL OR expires_at &gt; #{now})
            <if test="stageId != null"> AND stage_id = #{stageId}</if>
            <if test="courseId != null"> AND course_id = #{courseId}</if>
            ORDER BY last_activity_at DESC, id DESC
            LIMIT 1
            </script>
            """)
    PracticeSession selectResumable(@Param("studentId") Long studentId,
                                    @Param("mode") String mode,
                                    @Param("stageId") Long stageId,
                                    @Param("courseId") Long courseId,
                                    @Param("count") int count,
                                    @Param("now") LocalDateTime now);
}