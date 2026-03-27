package com.weeklyreport.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("local_project")
public class LocalProject {

    /** 商机编号即为主键 */
    @TableId(type = IdType.INPUT)
    private String opportunityCode;

    private String projectName;
    private String customerName;
    private String stage;
    private String firstCreatorId;

    /**
     * 0 = 草稿挂档（首次 blur 写入，周报未提交）
     * 1 = 正式挂档（周报提交成功后自动升级）
     */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    // ---------- 状态常量 ----------
    public static final int STATUS_DRAFT   = 0;
    public static final int STATUS_FORMAL  = 1;
}
