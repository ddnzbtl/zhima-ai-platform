package com.zhima.modules.chat.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.chat.dto.ChatHistoryListResponse;
import com.zhima.modules.chat.dto.ChatHistorySaveRequest;
import com.zhima.modules.chat.dto.ChatSessionHistoryResponse;
import com.zhima.modules.chat.service.ChatHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class ChatHistoryController {
    
    private final ChatHistoryService chatHistoryService;
    
    /**
     * 保存对话历史
     */
    @PostMapping("/save")
    public ApiResponse<Void> saveHistory(@Valid @RequestBody ChatHistorySaveRequest request,
                                          HttpServletRequest httpRequest) {
        try {
            // 从JWT中获取userId
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId != null && request.getUserId() == null) {
                request.setUserId(String.valueOf(userId));
            }
            chatHistoryService.saveHistory(request);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("保存对话历史失败", e);
            return ApiResponse.fail("保存对话历史失败: " + e.getMessage());
        }
    }
    
    /**
     * 分页查询历史对话
     */
    @GetMapping("/list")
    public ApiResponse<ChatHistoryListResponse> listHistory(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        try {
            // JWT中的userId优先
            if (userId == null || userId.isEmpty()) {
                Integer jwtUserId = (Integer) httpRequest.getAttribute("userId");
                if (jwtUserId != null) {
                    userId = String.valueOf(jwtUserId);
                }
            }
            ChatHistoryListResponse result = chatHistoryService.listHistory(userId, page, size);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("查询历史对话失败", e);
            return ApiResponse.fail("查询历史对话失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询某会话全部历史
     */
    @GetMapping("/session/{sessionId}")
    public ApiResponse<ChatSessionHistoryResponse> getSessionHistory(@PathVariable String sessionId) {
        try {
            ChatSessionHistoryResponse result = chatHistoryService.getSessionHistory(sessionId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("查询会话历史失败", e);
            return ApiResponse.fail("查询会话历史失败: " + e.getMessage());
        }
    }
}
