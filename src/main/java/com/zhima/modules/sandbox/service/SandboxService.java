package com.zhima.modules.sandbox.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.sandbox.dto.CodeAnalysisRequest;
import com.zhima.modules.sandbox.dto.CodeAnalysisResponse;
import com.zhima.modules.sandbox.dto.CodeExecuteRequest;
import com.zhima.modules.sandbox.dto.CodeExecuteResponse;

public interface SandboxService {
    
    /**
     * 执行代码
     */
    CodeExecuteResponse executeCode(CodeExecuteRequest request);
    
    /**
     * 查询执行结果
     */
    CodeExecuteResponse getExecutionResult(String executionId);
    
    /**
     * 查询用户的执行历史（分页）
     */
    Page<CodeExecuteResponse> getUserExecutionHistory(String userId, Integer page, Integer size);
    
    /**
     * 查询用户最近的执行记录
     */
    CodeExecuteResponse getLatestExecution(String userId);
    
    /**
     * 分析代码（解释、优化建议、质量评估）
     */
    CodeAnalysisResponse analyzeCode(CodeAnalysisRequest request);
}
