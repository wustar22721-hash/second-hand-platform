package com.secondhand.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_report")
public class Report {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reporterId;
    /** PRODUCT / USER / MESSAGE */
    private String targetType;
    private Long targetId;
    private String reason;
    /** 0待处理 1已处理 2已驳回 */
    private Integer status;
    /** 处理说明 */
    private String handleNote;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
