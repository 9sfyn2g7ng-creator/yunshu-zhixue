package com.yunshu.zhixue.modules.interview.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.interview.entity.InterviewSessionQuestion;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewQuestionRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InterviewSessionQuestionMapper extends BaseMapper<InterviewSessionQuestion> {

    @Select("""
            SELECT sq.id AS session_question_id, sq.sort_order, sq.question_id,
                   sq.parent_id, sq.question_type,
                   COALESCE(sq.question_text, q.question_text) AS question_text,
                   COALESCE(q.difficulty, pq.difficulty) AS difficulty,
                   COALESCE(q.position, pq.position) AS position,
                   COALESCE(q.round, pq.round) AS round,
                   COALESCE(sq.reference_answer, q.reference_answer) AS reference_answer,
                   COALESCE(q.follow_up_hint, pq.follow_up_hint) AS follow_up_hint,
                   a.id AS answer_id, a.answer_text, a.follow_up_question, a.follow_up_answer,
                   a.score, a.comment, a.answered_at, a.follow_up_answered_at
            FROM interview_session_question sq
            LEFT JOIN interview_question q ON q.id = sq.question_id
            LEFT JOIN interview_session_question psq ON psq.id = sq.parent_id
            LEFT JOIN interview_question pq ON pq.id = psq.question_id
            LEFT JOIN interview_answer a ON a.session_question_id = sq.id
            WHERE sq.session_id = #{sessionId}
            ORDER BY sq.sort_order
            """)
    List<InterviewQuestionRow> selectSessionQuestions(@Param("sessionId") Long sessionId);
}