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
@TableName("t_risk_log")
public class RiskLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** MSG_FREQ / PUBLISH_FREQ / LOGIN_FAIL / SENSITIVE */
    private String riskType;
    private String detail;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
