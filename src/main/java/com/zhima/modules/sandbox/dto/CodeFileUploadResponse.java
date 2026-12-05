package com.zhima.modules.sandbox.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码文件上传响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeFileUploadResponse {

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 原始文件名
     */
    private String originalName;

    /**
     * 文件内容
     */
    private String content;

    /**
     * 识别出的编程语言
     */
    private String language;

    /**
     * 文件大小（字节）
     */
    private long fileSize;

    /**
     * 文件扩展名
     */
    private String fileType;
}
