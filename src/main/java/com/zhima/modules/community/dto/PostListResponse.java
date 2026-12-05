package com.zhima.modules.community.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PostListResponse {
    private Long id;
    private String title;
    private String username;
    private String tags;
    private Integer viewCount;
    private Integer replyCount;
    private LocalDateTime createTime;
    private Integer isPinned;
    /** 当前用户是否已点赞 */
    private boolean liked;
    private int likeCount;
}
