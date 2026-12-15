package com.yunshu.zhixue.modules.practice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.practice.entity.PracticeAnswer;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PracticeAnswerMapper extends BaseMapper<PracticeAnswer> {

    @Select("""
            SELECT * FROM practice_answer
            WHERE session_id = #{sessionId}
            ORDER BY id
            """)
    List<PracticeAnswer> selectBySession(@Param("sessionId") Long sessionId);

    /**
     * 作答保存幂等：同一会话 + 题目只保留一行。
     */
    @Insert("""
            INSERT INTO practice_answer (session_id, question_id, answer_value, max_score)
            VALUES (#{sessionId}, #{questionId}, #{answerValue}, 1.00)
            ON DUPLICATE KEY UPDATE
              answer_value = VALUES(answer_value),
              updated_at = CURRENT_TIMESTAMP(3)
            """)
    int upsertAnswer(@Param("sessionId") Long sessionId,
                     @Param("questionId") Long questionId,
                     @Param("answerValue") String answerValue);
}