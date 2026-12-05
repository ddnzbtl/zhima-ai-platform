package com.zhima.modules.sandbox.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 代码执行记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("code_execution")
public class CodeExecution {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 执行ID（UUID）
     */
    private String executionId;
    
    /**
     * 用户ID
     */
    private String userId;
    
    /**
     * 编程语言（java, python, javascript等）
     */
    private String language;
    
    /**
     * 代码内容
     */
    private String code;
    
    /**
     * 输入数据
     */
    private String input;
    
    /**
     * 输出结果
     */
    private String output;
    
    /**
     * 错误信息
     */
    private String error;
    
    /**
     * 执行状态：PENDING, RUNNING, SUCCESS, FAILED, TIMEOUT
     */
    private String status;
    
    /**
     * 执行时间（毫秒）
     */
    private Long executionTime;
    
    /**
     * 内存使用（KB）
     */
    private Long memoryUsage;
    
    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE, exist = false)
    private LocalDateTime updateTime;
}
