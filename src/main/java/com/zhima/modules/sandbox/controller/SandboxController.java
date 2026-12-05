package com.zhima.modules.sandbox.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.common.ApiResponse;
import com.zhima.modules.sandbox.dto.CodeAnalysisRequest;
import com.zhima.modules.sandbox.dto.CodeAnalysisResponse;
import com.zhima.modules.sandbox.dto.CodeExecuteRequest;
import com.zhima.modules.sandbox.dto.CodeExecuteResponse;
import com.zhima.modules.sandbox.service.SandboxService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/sandbox")
@RequiredArgsConstructor
public class SandboxController {
    
    private final SandboxService sandboxService;
    
    /**
     * 执行代码
     */
    @PostMapping("/execute")
    public ApiResponse<CodeExecuteResponse> executeCode(@Valid @RequestBody CodeExecuteRequest request,
                                                         HttpServletRequest httpRequest) {
        try {
            // 从JWT中获取userId
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId != null) {
                request.setUserId(String.valueOf(userId));
            }
            CodeExecuteResponse response = sandboxService.executeCode(request);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("代码执行失败", e);
            return ApiResponse.fail("代码执行失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询执行结果
     */
    @GetMapping("/result/{executionId}")
    public ApiResponse<CodeExecuteResponse> getExecutionResult(@PathVariable String executionId) {
        try {
            CodeExecuteResponse response = sandboxService.getExecutionResult(executionId);
            if (response == null) {
                return ApiResponse.fail("未找到执行记录");
            }
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("查询执行结果失败", e);
            return ApiResponse.fail("查询执行结果失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询用户的执行历史（分页）
     */
    @GetMapping("/history")
    public ApiResponse<Page<CodeExecuteResponse>> getUserHistory(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            HttpServletRequest httpRequest) {
        try {
            // JWT中的userId优先
            if (userId == null || userId.isEmpty()) {
                Integer jwtUserId = (Integer) httpRequest.getAttribute("userId");
                if (jwtUserId != null) {
                    userId = String.valueOf(jwtUserId);
                }
            }
            Page<CodeExecuteResponse> history = sandboxService.getUserExecutionHistory(userId, page, size);
            return ApiResponse.success(history);
        } catch (Exception e) {
            log.error("查询执行历史失败", e);
            return ApiResponse.fail("查询执行历史失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询用户最近的执行记录
     */
    @GetMapping("/latest")
    public ApiResponse<CodeExecuteResponse> getLatestExecution(
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        try {
            // JWT中的userId优先
            if (userId == null || userId.isEmpty()) {
                Integer jwtUserId = (Integer) httpRequest.getAttribute("userId");
                if (jwtUserId != null) {
                    userId = String.valueOf(jwtUserId);
                }
            }
            CodeExecuteResponse response = sandboxService.getLatestExecution(userId);
            if (response == null) {
                return ApiResponse.fail("未找到执行记录");
            }
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("查询最近执行记录失败", e);
            return ApiResponse.fail("查询最近执行记录失败: " + e.getMessage());
        }
    }
    
    /**
     * 分析代码（解释、优化建议、质量评估）
     */
    @PostMapping("/analyze")
    public ApiResponse<CodeAnalysisResponse> analyzeCode(@Valid @RequestBody CodeAnalysisRequest request,
                                                          HttpServletRequest httpRequest) {
        try {
            // 从JWT中获取userId
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId != null) {
                request.setUserId(String.valueOf(userId));
            }
            CodeAnalysisResponse response = sandboxService.analyzeCode(request);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("代码分析失败", e);
            return ApiResponse.fail("代码分析失败: " + e.getMessage());
        }
    }
}
