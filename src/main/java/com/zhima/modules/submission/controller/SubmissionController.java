package com.zhima.modules.submission.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.submission.dto.SubmissionListResponse;
import com.zhima.modules.submission.dto.SubmitRequest;
import com.zhima.modules.submission.entity.Submission;
import com.zhima.modules.submission.service.SubmissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/submission")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    /**
     * 提交代码
     */
    @PostMapping("/submit")
    public ApiResponse<Submission> submit(@Valid @RequestBody SubmitRequest request,
                                           HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            Submission submission = submissionService.submit(String.valueOf(userId), request);
            return ApiResponse.success(submission);
        } catch (Exception e) {
            log.error("提交代码失败", e);
            return ApiResponse.fail("提交失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前用户的提交记录
     */
    @GetMapping("/history")
    public ApiResponse<SubmissionListResponse> history(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) Long questionId,
            HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            SubmissionListResponse result = submissionService.listSubmissions(page, size, String.valueOf(userId), questionId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取提交记录失败", e);
            return ApiResponse.fail("获取提交记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户对某题的最新提交（含完整代码，用于错题本练习）
     */
    @GetMapping("/latest")
    public ApiResponse<Map<String, Object>> getLatest(@RequestParam Long questionId,
                                                       HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            Submission submission = submissionService.getLatestSubmission(String.valueOf(userId), questionId);
            if (submission == null) {
                return ApiResponse.fail("该题目暂无提交记录");
            }
            Map<String, Object> result = new HashMap<>();
            result.put("id", submission.getId());
            result.put("questionId", submission.getQuestionId());
            result.put("code", submission.getCode());
            result.put("language", submission.getLanguage());
            result.put("status", submission.getStatus());
            result.put("createTime", submission.getCreateTime());
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取最新提交失败", e);
            return ApiResponse.fail("获取最新提交失败: " + e.getMessage());
        }
    }
}
