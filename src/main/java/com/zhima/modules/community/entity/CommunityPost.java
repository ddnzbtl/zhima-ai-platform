package com.zhima.modules.community.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("community_post")
public class CommunityPost {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String content;

    @TableField("user_id")
    private Integer userId;

    @TableField("username")
    private String username;

    /** 标签 逗号分隔 */
    private String tags;

    /** 浏览量 */
    @TableField("view_count")
    private Integer viewCount;

    /** 回复数 */
    @TableField("reply_count")
    private Integer replyCount;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 是否置顶 0-否 1-是 */
    @TableField("is_pinned")
    private Integer isPinned;

    @TableField("is_deleted")
    @TableLogic
    private Integer isDeleted;
}
