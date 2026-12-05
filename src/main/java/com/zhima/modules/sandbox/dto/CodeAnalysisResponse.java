package com.zhima.modules.sandbox.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码分析响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeAnalysisResponse {
    
    /**
     * 分析类型
     */
    private String analysisType;
    
    /**
     * 分析结果内容
     */
    private String content;
    
    /**
     * 代码评分（仅质量评估时返回，1-10分）
     */
    private Integer score;
    
    /**
     * 关键问题列表（仅质量评估时返回）
     */
    private String issues;
    
    /**
     * 改进建议（仅优化建议时返回）
     */
    private String suggestions;
}
