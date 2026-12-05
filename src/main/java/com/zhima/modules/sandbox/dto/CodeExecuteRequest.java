package com.zhima.modules.sandbox.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码执行请求DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeExecuteRequest {
    
    /**
     * 用户ID（由JWT自动填充，前端可不传）
     */
    private String userId;
    
    /**
     * 编程语言（java, python, javascript等）
     */
    @NotBlank(message = "编程语言不能为空")
    private String language;
    
    /**
     * 代码内容
     */
    @NotBlank(message = "代码内容不能为空")
    private String code;
    
    /**
     * 输入数据（可选）
     */
    private String input;
    
    /**
     * 超时时间（秒，默认5秒）
     */
    private Integer timeout;
}
