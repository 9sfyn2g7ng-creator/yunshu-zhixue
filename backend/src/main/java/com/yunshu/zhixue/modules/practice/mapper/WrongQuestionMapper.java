package com.yunshu.zhixue.modules.practice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.practice.entity.WrongQuestion;
import com.yunshu.zhixue.modules.practice.mapper.row.WrongQuestionDetailRow;
import com.yunshu.zhixue.modules.practice.mapper.row.WrongQuestionDiagnosisRow;
import com.yunshu.zhixue.modules.practice.mapper.row.WrongQuestionRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> {

    @Insert("""
            INSERT INTO wrong_question (student_id, question_id, last_wrong_at)
            VALUES (#{studentId}, #{questionId}, #{wrongAt})
            ON DUPLICATE KEY UPDATE
              last_wrong_at = VALUES(last_wrong_at),
              updated_at = CURRENT_TIMESTAMP(3)
            """)
    int upsert(@Param("studentId") Long studentId,
               @Param("questionId") Long questionId,
               @Param("wrongAt") LocalDateTime wrongAt);

    @Select("""
            <script>
            SELECT w.question_id, q.type, q.stem, c.id AS course_id, c.name AS course_name,
                   w.last_wrong_at
            FROM wrong_question w
            JOIN question q ON q.id = w.question_id AND q.status = 'online'
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            WHERE w.student_id = #{studentId}
            <if test="courseId != null"> AND c.id = #{courseId}</if>
            ORDER BY w.last_wrong_at DESC, w.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<WrongQuestionRow> selectPage(@Param("studentId") Long studentId,
                                      @Param("courseId") Long courseId,
                                      @Param("offset") long offset,
                                      @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM wrong_question w
            JOIN question q ON q.id = w.question_id AND q.status = 'online'
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            WHERE w.student_id = #{studentId}
            <if test="courseId != null"> AND c.id = #{courseId}</if>
            </script>
            """)
    long countPage(@Param("studentId") Long studentId,
                   @Param("courseId") Long courseId);

    @Select("""
            SELECT w.question_id, q.course_id, c.name AS course_name, q.type, q.stem,
                   q.options AS options_json, q.answer AS answer_json, q.explanation,
                   q.difficulty, q.score_points AS score_points_json, w.last_wrong_at
            FROM wrong_question w
            JOIN question q ON q.id = w.question_id AND q.status = 'online'
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            WHERE w.student_id = #{studentId} AND w.question_id = #{questionId}
            """)
    WrongQuestionDetailRow selectDetail(@Param("studentId") Long studentId,
                                        @Param("questionId") Long questionId);

    /**
     * 学员在该题上的最近一次作答，用于 AI 错题讲解。
     */
    @Select("""
            SELECT pa.answer_value
            FROM practice_answer pa
            JOIN practice_session ps ON ps.id = pa.session_id
            WHERE ps.student_id = #{studentId}
              AND pa.question_id = #{questionId}
              AND pa.answer_value IS NOT NULL
            ORDER BY pa.judged_at DESC, pa.updated_at DESC, pa.id DESC
            LIMIT 1
            """)
    String selectLatestAnswer(@Param("studentId") Long studentId,
                              @Param("questionId") Long questionId);

    /**
     * AI 薄弱点诊断的错题样本，最多取 200 条，避免一次把全部错题送进模型。
     */
    @Select("""
            <script>
            SELECT q.id AS question_id, q.type, q.difficulty, q.stem,
                   c.id AS course_id, c.name AS course_name,
                   ls.id AS stage_id, ls.name AS stage_name
            FROM wrong_question w
            JOIN question q ON q.id = w.question_id AND q.status = 'online'
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            JOIN learning_stage ls ON ls.id = c.stage_id
            WHERE w.student_id = #{studentId}
            <if test="courseId != null"> AND c.id = #{courseId}</if>
            <if test="stageId != null"> AND ls.id = #{stageId}</if>
            ORDER BY w.last_wrong_at DESC, q.id DESC
            LIMIT #{limit}
            </script>
            """)
    List<WrongQuestionDiagnosisRow> selectForDiagnosis(@Param("studentId") Long studentId,
                                                       @Param("courseId") Long courseId,
                                                       @Param("stageId") Long stageId,
                                                       @Param("limit") int limit);
}