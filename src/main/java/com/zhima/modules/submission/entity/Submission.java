package com.zhima.modules.submission.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("submission")
public class Submission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String userId;

    private Long questionId;

    private String code;

    private String language;

    private String status;

    private Integer score;

    private String output;

    private String error;

    private Long executionTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
