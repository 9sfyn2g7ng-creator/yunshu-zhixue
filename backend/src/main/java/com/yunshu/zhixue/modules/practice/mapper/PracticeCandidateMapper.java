package com.yunshu.zhixue.modules.practice.mapper;

import com.yunshu.zhixue.modules.practice.mapper.row.QuestionCandidateRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * 组题候选与错题范围查询；只暴露抽题必要字段，答案字段不参与组题。
 */
@Mapper
public interface PracticeCandidateMapper {

    @Select("""
            SELECT q.id, q.course_id, q.type, q.difficulty
            FROM question q
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            WHERE q.status = 'online' AND c.stage_id = #{stageId}
            """)
    List<QuestionCandidateRow> selectStageCandidates(@Param("stageId") Long stageId);

    @Select("""
            SELECT q.id, q.course_id, q.type, q.difficulty
            FROM question q
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            WHERE q.status = 'online' AND q.course_id = #{courseId}
            """)
    List<QuestionCandidateRow> selectCourseCandidates(@Param("courseId") Long courseId);

    /**
     * 该阶段内学员已作答过的题目；模考优先抽取未做过的题。
     */
    @Select("""
            SELECT DISTINCT pa.question_id
            FROM practice_answer pa
            JOIN practice_session ps ON ps.id = pa.session_id
            WHERE ps.student_id = #{studentId}
              AND ps.stage_id = #{stageId}
              AND ps.status = 'submitted'
              AND pa.answer_value IS NOT NULL
            """)
    List<Long> selectDoneQuestionIds(@Param("studentId") Long studentId,
                                     @Param("stageId") Long stageId);

    @Select("""
            <script>
            SELECT q.id, q.course_id, q.type, q.difficulty
            FROM wrong_question w
            JOIN question q ON q.id = w.question_id AND q.status = 'online'
            JOIN course c ON c.id = q.course_id AND c.status = 'online'
            WHERE w.student_id = #{studentId}
            <if test="courseId != null"> AND c.id = #{courseId}</if>
            <if test="questionIds != null and questionIds.size() > 0">
              AND q.id IN
              <foreach collection="questionIds" item="questionId" open="(" separator="," close=")">
                #{questionId}
              </foreach>
            </if>
            ORDER BY w.last_wrong_at DESC
            </script>
            """)
    List<QuestionCandidateRow> selectWrongCandidates(@Param("studentId") Long studentId,
                                                     @Param("courseId") Long courseId,
                                                     @Param("questionIds") Collection<Long> questionIds);

    /**
     * 从已提交会话中提取错题（答错或未作答）。
     */
    @Select("""
            SELECT pa.question_id
            FROM practice_answer pa
            WHERE pa.session_id = #{sessionId}
              AND (pa.is_correct = 0 OR pa.answer_value IS NULL)
            """)
    List<Long> selectWrongQuestionIds(@Param("sessionId") Long sessionId);
}