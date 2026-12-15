package com.yunshu.zhixue.modules.question.mapper;

import com.yunshu.zhixue.modules.question.mapper.row.CourseOptionRow;
import com.yunshu.zhixue.modules.question.mapper.row.DirectionOptionRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 题库表单需要的方向 / 课程选项。只读，不承担内容管理职责。
 */
@Mapper
public interface QuestionBankOptionsMapper {

    @Select("SELECT id, name, status FROM learning_direction ORDER BY sort_order, id")
    List<DirectionOptionRow> selectDirections();

    @Select("""
            SELECT c.id, c.name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   ls.id AS stage_id, ls.name AS stage_name,
                   c.status
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            ORDER BY ld.sort_order, ls.sort_order, c.sort_order, c.id
            """)
    List<CourseOptionRow> selectCourses();

    @Select("""
            SELECT c.id, c.name,
                   ld.id AS direction_id, ld.name AS direction_name,
                   ls.id AS stage_id, ls.name AS stage_name,
                   c.status
            FROM course c
            JOIN learning_stage ls ON ls.id = c.stage_id
            JOIN learning_direction ld ON ld.id = ls.direction_id
            WHERE c.id = #{id}
            """)
    CourseOptionRow selectCourseById(@Param("id") Long id);

    @Select("SELECT id, name, status FROM learning_direction WHERE id = #{id}")
    DirectionOptionRow selectDirectionById(@Param("id") Long id);
}