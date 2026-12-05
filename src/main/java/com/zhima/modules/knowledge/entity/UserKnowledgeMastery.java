package com.zhima.modules.knowledge.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_knowledge_mastery")
public class UserKnowledgeMastery {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String userId;

    private Long knowledgeId;

    private Integer totalAttempts;

    private Integer correctAttempts;

    private Double masteryLevel;

    private LocalDateTime lastPracticeTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
