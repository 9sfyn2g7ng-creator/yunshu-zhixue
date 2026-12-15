package com.yunshu.zhixue.modules.practice.mapper;

import com.yunshu.zhixue.modules.practice.mapper.row.PracticeScopeRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PracticeScopeMapper {

    @Select("""
            SELECT ls.id AS stage_id, ls.name AS stage_name, ls.status AS stage_status,
                   ld.id AS direction_id, ld.name AS direction_name, ld.status AS direction_status,
                   NULL AS course_id, NULL AS course_name, NULL AS course_status
            FROM learning_stage ls
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE ls.id = #{stageId}
            """)
    PracticeScopeRow selectStage(@Param("stageId") Long stageId);

    @Select("""
            SELECT ls.id AS stage_id, ls.name AS stage_name, ls.status AS stage_status,
                   ld.id AS direction_id, ld.name AS direction_name, ld.status AS direction_status,
                   c.id AS course_id, c.name AS course_name, c.status AS course_status
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE c.id = #{courseId}
            """)
    PracticeScopeRow selectCourse(@Param("courseId") Long courseId);
}