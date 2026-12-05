package com.zhima.modules.community.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PostDetailResponse {
    private Long id;
    private String title;
    private String content;
    private Integer userId;
    private String username;
    private String tags;
    private Integer viewCount;
    private Integer replyCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer isPinned;
    private boolean liked;
    private int likeCount;
    private List<ReplyItem> replies;

    @Data
    public static class ReplyItem {
        private Long id;
        private Integer userId;
        private String username;
        private String content;
        private Long parentId;
        private LocalDateTime createTime;
        private List<ReplyItem> children;
    }
}
