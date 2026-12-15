package com.yunshu.zhixue.modules.interview.mapper;

import com.yunshu.zhixue.modules.interview.mapper.row.InterviewCandidateRow;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewDirectionRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InterviewQueryMapper {

    @Select("""
            SELECT id, name, status
            FROM learning_direction
            WHERE id = #{directionId}
            """)
    InterviewDirectionRow selectDirection(@Param("directionId") Long directionId);

    /**
     * 同方向全部已上架面试题；按方向 / 岗位 / 难度 / 轮次在应用层优先匹配。
     */
    @Select("""
            SELECT id, position, round, difficulty
            FROM interview_question
            WHERE direction_id = #{directionId} AND status = 'online'
            """)
    List<InterviewCandidateRow> selectCandidates(@Param("directionId") Long directionId);
}