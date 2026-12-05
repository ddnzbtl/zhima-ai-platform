package com.zhima.modules.sandbox.service.impl;

import com.zhima.modules.sandbox.dto.CodeFileUploadResponse;
import com.zhima.modules.sandbox.service.FileUploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件上传服务实现
 */
@Slf4j
@Service
public class FileUploadServiceImpl implements FileUploadService {

    // 单个文件最大大小：5MB
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    // 批量上传最大文件数
    private static final int MAX_BATCH_COUNT = 10;

    @Override
    public CodeFileUploadResponse uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        // 校验文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("文件大小超过限制，最大支持5MB");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        log.info("开始解析上传的文件: {}", originalName);

        // 读取文件内容
        String content = readFileContent(file);

        // 识别编程语言
        String language = detectLanguage(originalName);
        String fileType = getFileExtension(originalName);

        log.info("文件解析完成: {}, 识别语言: {}, 大小: {} bytes", originalName, language, file.getSize());

        return CodeFileUploadResponse.builder()
                .fileName(originalName)
                .originalName(originalName)
                .content(content)
                .language(language)
                .fileSize(file.getSize())
                .fileType(fileType)
                .build();
    }

    @Override
    public List<CodeFileUploadResponse> uploadFiles(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("上传文件列表不能为空");
        }

        if (files.size() > MAX_BATCH_COUNT) {
            throw new IllegalArgumentException("批量上传文件数量超过限制，最多支持" + MAX_BATCH_COUNT + "个文件");
        }

        List<CodeFileUploadResponse> responses = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                try {
                    responses.add(uploadFile(file));
                } catch (Exception e) {
                    log.error("文件上传失败: {}", file.getOriginalFilename(), e);
                    // 跳过失败的文件，继续处理其他文件
                }
            }
        }

        return responses;
    }

    /**
     * 读取文件内容
     */
    private String readFileContent(MultipartFile file) {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        } catch (IOException e) {
            log.error("读取文件内容失败", e);
            throw new RuntimeException("读取文件内容失败: " + e.getMessage());
        }
        return content.toString().trim();
    }

    /**
     * 根据文件名识别编程语言
     */
    private String detectLanguage(String fileName) {
        String extension = getFileExtension(fileName).toLowerCase();

        switch (extension) {
            case "java":
                return "java";
            case "py":
                return "python";
            case "js":
                return "javascript";
            case "ts":
                return "typescript";
            case "cpp":
            case "cc":
            case "cxx":
                return "cpp";
            case "c":
                return "c";
            case "go":
                return "go";
            case "rs":
                return "rust";
            case "html":
            case "htm":
                return "html";
            case "css":
                return "css";
            case "json":
                return "json";
            case "xml":
                return "xml";
            case "sql":
                return "sql";
            case "md":
            case "markdown":
                return "markdown";
            case "txt":
                return "text";
            case "sh":
                return "shell";
            case "bat":
            case "cmd":
                return "batch";
            case "yaml":
            case "yml":
                return "yaml";
            case "kt":
                return "kotlin";
            case "scala":
                return "scala";
            case "php":
                return "php";
            case "rb":
                return "ruby";
            case "swift":
                return "swift";
            default:
                return "unknown";
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf(".") == -1) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }
}
