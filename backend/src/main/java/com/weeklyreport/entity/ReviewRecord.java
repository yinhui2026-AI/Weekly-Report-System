package com.weeklyreport.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("review_record")
public class ReviewRecord {

    @TableId(type = IdType.AUTO)
    private Long recordId;

    private Long reportId;
    private String reviewerId;

    /** PASS 或 REJECT */
    private String action;

    /** 驳回时必填 */
    private String rejectReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime reviewTime;

    // ---------- action 常量 ----------
    public static final String ACTION_PASS   = "PASS";
    public static final String ACTION_REJECT = "REJECT";
}
