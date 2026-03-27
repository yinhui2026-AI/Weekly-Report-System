package com.weeklyreport.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.weeklyreport.entity.ReportItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ReportItemMapper extends BaseMapper<ReportItem> {

    /** 查询某个商机在某员工本年度的最近一期 nextPlan */
    List<ReportItem> selectActiveProjectsForEmployee(@Param("employeeId") String employeeId,
                                                     @Param("year") int year);
}
