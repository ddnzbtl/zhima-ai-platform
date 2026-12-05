package com.zhima.modules.sandbox.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码分析请求DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeAnalysisRequest {
    
    /**
     * 用户ID（由JWT自动填充，前端可不传）
     */
    private String userId;
    
    /**
     * 编程语言（python, java, javascript）
     */
    @NotBlank(message = "编程语言不能为空")
    private String language;
    
    /**
     * 待分析的代码
     */
    @NotBlank(message = "代码不能为空")
    private String code;
    
    /**
     * 分析类型（explain-解释，optimize-优化，quality-质量评估）
     */
    @NotBlank(message = "分析类型不能为空")
    private String analysisType;
}
