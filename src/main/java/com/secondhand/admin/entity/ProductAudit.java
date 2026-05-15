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
@TableName("t_product_audit")
public class ProductAudit {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long auditorId;
    /** 0待审核 1已通过 2已拒绝 */
    private Integer status;
    private String reason;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
