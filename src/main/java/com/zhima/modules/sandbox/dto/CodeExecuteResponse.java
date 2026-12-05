package com.zhima.modules.sandbox.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 代码执行响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeExecuteResponse {
    
    /**
     * 执行ID
     */
    private String executionId;
    
    /**
     * 编程语言
     */
    private String language;
    
    /**
     * 执行状态：PENDING, RUNNING, SUCCESS, FAILED, TIMEOUT
     */
    private String status;
    
    /**
     * 输出结果
     */
    private String output;
    
    /**
     * 错误信息
     */
    private String error;
    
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
    private LocalDateTime createTime;
}
