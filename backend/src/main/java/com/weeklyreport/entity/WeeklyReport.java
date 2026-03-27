package com.weeklyreport.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("weekly_report")
public class WeeklyReport {

    @TableId(type = IdType.AUTO)
    private Long reportId;

    private String employeeId;

    /** 周期标识，如 2026-W12 */
    private String cycleInfo;

    /**
     * 周报状态
     * 0-草稿  1-待审核  2-已驳回  3-已通过
     */
    private Integer status;

    /** 员工提交锁定的瞬时时间，草稿时为 null */
    private LocalDateTime submitTime;

    @TableLogic
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ---------- 状态常量 ----------
    public static final int STATUS_DRAFT    = 0;
    public static final int STATUS_PENDING  = 1;
    public static final int STATUS_REJECTED = 2;
    public static final int STATUS_APPROVED = 3;
}
