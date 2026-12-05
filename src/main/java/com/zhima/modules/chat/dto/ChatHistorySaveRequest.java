package com.zhima.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChatHistorySaveRequest {
    
    @NotBlank(message = "会话ID不能为空")
    private String sessionId;
    
    @NotBlank(message = "用户ID不能为空")
    private String userId;
    
    @NotBlank(message = "角色不能为空")
    private String role;
    
    @NotBlank(message = "消息内容不能为空")
    private String message;
    
    private LocalDateTime timestamp;
}
