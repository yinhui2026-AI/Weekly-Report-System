package com.weeklyreport.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName(value = "report_item", autoResultMap = true)
public class ReportItem {

    @TableId(type = IdType.AUTO)
    private Long itemId;

    private Long reportId;

    /** 商机编号；无商机行为传 "NONE" */
    private String opportunityCode;

    /** 工作类型枚举值：ANALYSIS / DESIGN / DEV / DEPLOY / SUPPORT / OTHER */
    private String workType;

    /** 工时，精度 0.5h */
    private BigDecimal workHours;

    /** 本周进展（≥15字符） */
    private String progressDetail;

    /** 下阶段计划 */
    private String nextPlan;

    /**
     * 商机快照 JSON（由后端在校验商机时主动写入，前端不传）
     * 存储时使用 String，Jackson 负责序列化/反序列化
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object opportunitySnapshot;

    @TableLogic
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ---------- workType 枚举常量 ----------
    public static final String TYPE_ANALYSIS = "ANALYSIS";
    public static final String TYPE_DESIGN   = "DESIGN";
    public static final String TYPE_DEV      = "DEV";
    public static final String TYPE_DEPLOY   = "DEPLOY";
    public static final String TYPE_SUPPORT  = "SUPPORT";
    public static final String TYPE_OTHER    = "OTHER";

    /** 无商机标记 */
    public static final String NO_OPPORTUNITY = "NONE";
}
