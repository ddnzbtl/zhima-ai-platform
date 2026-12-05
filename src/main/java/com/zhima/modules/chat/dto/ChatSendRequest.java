package com.zhima.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatSendRequest {
    
    @NotBlank(message = "会话ID不能为空")
    private String sessionId;
    
    /**
     * 用户ID（由JWT自动填充，前端可不传）
     */
    private String userId;
    
    @NotBlank(message = "消息内容不能为空")
    private String message;
}
