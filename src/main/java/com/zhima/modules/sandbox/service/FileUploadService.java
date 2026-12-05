package com.zhima.modules.sandbox.service;

import com.zhima.modules.sandbox.dto.CodeFileUploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件上传服务接口
 */
public interface FileUploadService {

    /**
     * 上传单个代码文件并解析
     *
     * @param file 上传的文件
     * @return 文件解析结果
     */
    CodeFileUploadResponse uploadFile(MultipartFile file);

    /**
     * 批量上传代码文件并解析
     *
     * @param files 上传的文件列表
     * @return 文件解析结果列表
     */
    List<CodeFileUploadResponse> uploadFiles(List<MultipartFile> files);
}
