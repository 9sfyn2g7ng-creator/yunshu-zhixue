package com.yunshu.zhixue.modules.question.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.question.entity.Question;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /**
     * 题目下架时同步移出错题本（2026-12-05 确认）。
     */
    @Delete("DELETE FROM wrong_question WHERE question_id = #{questionId}")
    int deleteWrongQuestions(@Param("questionId") Long questionId);
}