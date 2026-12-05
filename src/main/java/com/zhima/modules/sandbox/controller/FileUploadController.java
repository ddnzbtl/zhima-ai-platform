package com.zhima.modules.sandbox.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.sandbox.dto.CodeFileUploadResponse;
import com.zhima.modules.sandbox.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 代码文件上传控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileUploadService fileUploadService;

    /**
     * 上传单个代码文件
     *
     * @param file 代码文件
     * @return 文件解析结果
     */
    @PostMapping("/upload")
    public ApiResponse<CodeFileUploadResponse> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            CodeFileUploadResponse response = fileUploadService.uploadFile(file);
            return ApiResponse.success(response);
        } catch (IllegalArgumentException e) {
            log.warn("文件上传参数错误: {}", e.getMessage());
            return ApiResponse.fail(e.getMessage());
        } catch (Exception e) {
            log.error("文件上传失败", e);
            return ApiResponse.fail("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 批量上传代码文件
     *
     * @param files 代码文件列表
     * @return 文件解析结果列表
     */
    @PostMapping("/upload/batch")
    public ApiResponse<List<CodeFileUploadResponse>> uploadFiles(@RequestParam("files") List<MultipartFile> files) {
        try {
            List<CodeFileUploadResponse> responses = fileUploadService.uploadFiles(files);
            return ApiResponse.success(responses);
        } catch (IllegalArgumentException e) {
            log.warn("批量文件上传参数错误: {}", e.getMessage());
            return ApiResponse.fail(e.getMessage());
        } catch (Exception e) {
            log.error("批量文件上传失败", e);
            return ApiResponse.fail("批量文件上传失败: " + e.getMessage());
        }
    }
}
