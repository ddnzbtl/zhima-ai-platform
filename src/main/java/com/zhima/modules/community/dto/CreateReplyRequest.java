package com.zhima.modules.community.dto;

import lombok.Data;

@Data
public class CreateReplyRequest {
    private Long postId;
    private String content;
    /** 父回复ID（可选，用于嵌套回复） */
    private Long parentId;
}
