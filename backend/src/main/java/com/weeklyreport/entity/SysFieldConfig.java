package com.weeklyreport.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
@TableName("sys_field_config")
public class SysFieldConfig {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String pagePath;

    private String fieldKey;

    private String fieldLabel;

    private Integer isVisible;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
