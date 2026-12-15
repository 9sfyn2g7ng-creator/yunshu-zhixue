package com.yunshu.zhixue.modules.practice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.practice.entity.PracticeSessionQuestion;
import com.yunshu.zhixue.modules.practice.mapper.row.SessionQuestionRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PracticeSessionQuestionMapper extends BaseMapper<PracticeSessionQuestion> {

    @Select("""
            SELECT psq.sort_order, q.id AS question_id, q.course_id, q.type, q.stem,
                   q.options AS options_json, q.answer AS answer_json, q.explanation,
                   q.difficulty, q.score_points AS score_points_json,
                   pa.id AS answer_id, pa.answer_value AS answer_value_json,
                   pa.updated_at AS answer_saved_at,
                   pa.score, pa.max_score, pa.is_correct,
                   pa.score_point_hits AS score_point_hits_json, pa.ai_comment, pa.judged_at
            FROM practice_session_question psq
            JOIN question q ON q.id = psq.question_id
            LEFT JOIN practice_answer pa
              ON pa.session_id = psq.session_id AND pa.question_id = psq.question_id
            WHERE psq.session_id = #{sessionId}
            ORDER BY psq.sort_order
            """)
    List<SessionQuestionRow> selectSessionQuestions(@Param("sessionId") Long sessionId);
}