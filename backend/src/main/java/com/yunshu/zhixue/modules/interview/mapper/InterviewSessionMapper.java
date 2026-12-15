package com.yunshu.zhixue.modules.interview.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.interview.entity.InterviewSession;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewSessionSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InterviewSessionMapper extends BaseMapper<InterviewSession> {

    @Select("""
            <script>
            SELECT s.id, s.direction_id, d.name AS direction_name, s.difficulty, s.position, s.round,
                   s.status, r.total_score, s.started_at, s.submitted_at, s.created_at
            FROM interview_session s
            JOIN learning_direction d ON d.id = s.direction_id
            LEFT JOIN interview_report r ON r.session_id = s.id
            WHERE s.student_id = #{studentId}
            <if test="status != null"> AND s.status = #{status}</if>
            <if test="directionId != null"> AND s.direction_id = #{directionId}</if>
            ORDER BY s.created_at DESC, s.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<InterviewSessionSummaryRow> selectSummaries(@Param("studentId") Long studentId,
                                                     @Param("status") String status,
                                                     @Param("directionId") Long directionId,
                                                     @Param("offset") long offset,
                                                     @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM interview_session s
            WHERE s.student_id = #{studentId}
            <if test="status != null"> AND s.status = #{status}</if>
            <if test="directionId != null"> AND s.direction_id = #{directionId}</if>
            </script>
            """)
    long countSummaries(@Param("studentId") Long studentId,
                        @Param("status") String status,
                        @Param("directionId") Long directionId);
}