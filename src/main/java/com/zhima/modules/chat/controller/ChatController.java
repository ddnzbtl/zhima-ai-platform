package com.zhima.modules.chat.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.chat.dto.ChatContextResponse;
import com.zhima.modules.chat.dto.ChatSendRequest;
import com.zhima.modules.chat.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatService chatService;
    
    /**
     * 发送对话消息（普通输出 界面会一次响应）
     */
    @PostMapping(value = "/send", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<String> sendMessage(@Valid @RequestBody ChatSendRequest request,
                                            HttpServletRequest httpRequest) {
        try {
            // 从JWT中获取userId覆盖请求中的userId
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId != null) {
                request.setUserId(String.valueOf(userId));
            }
            String response = chatService.sendMessage(request);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("发送消息失败", e);
            return ApiResponse.fail("发送消息失败: " + e.getMessage());
        }
    }
    
    /**
     * 发送对话消息（SSE流式输出）
     */
    @PostMapping(value = "/send/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> sendMessageStream(@Valid @RequestBody ChatSendRequest request,
                                           HttpServletRequest httpRequest) {
        try {
            // 从JWT中获取userId覆盖请求中的userId
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId != null) {
                request.setUserId(String.valueOf(userId));
            }
            return chatService.sendMessageStream(request);
        } catch (Exception e) {
            log.error("流式发送消息失败", e);
            return Flux.error(e);
        }
    }
    
    /**
     * 获取会话上下文
     */
    @GetMapping("/context/{sessionId}")
    public ApiResponse<ChatContextResponse> getSessionContext(@PathVariable String sessionId) {
        try {
            ChatContextResponse context = chatService.getSessionContext(sessionId);
            return ApiResponse.success(context);
        } catch (Exception e) {
            log.error("获取会话上下文失败", e);
            return ApiResponse.fail("获取会话上下文失败: " + e.getMessage());
        }
    }
}
