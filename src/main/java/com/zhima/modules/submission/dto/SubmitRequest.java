package com.zhima.modules.submission.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
public class SubmitRequest {
    @NotNull(message = "题目ID不能为空")
    private Long questionId;

    @NotBlank(message = "代码不能为空")
    private String code;

    @NotBlank(message = "语言不能为空")
    private String language;
}
