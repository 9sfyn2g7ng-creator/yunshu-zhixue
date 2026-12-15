package com.yunshu.zhixue.modules.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.learning.entity.StudentStudyDay;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface StudentStudyDayMapper extends BaseMapper<StudentStudyDay> {

    @Insert("""
            INSERT IGNORE INTO student_study_day (student_id, study_date)
            VALUES (#{studentId}, #{studyDate})
            """)
    int insertIgnore(@Param("studentId") Long studentId,
                     @Param("studyDate") LocalDate studyDate);

    @Select("""
            SELECT COUNT(DISTINCT study_date)
            FROM student_study_day
            WHERE student_id = #{studentId}
              AND study_date BETWEEN #{startDate} AND #{endDate}
            """)
    int countDays(@Param("studentId") Long studentId,
                  @Param("startDate") LocalDate startDate,
                  @Param("endDate") LocalDate endDate);

    @Select("""
            SELECT DISTINCT study_date
            FROM student_study_day
            WHERE student_id = #{studentId}
            ORDER BY study_date
            """)
    List<LocalDate> selectStudyDates(@Param("studentId") Long studentId);
}