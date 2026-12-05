package com.zhima.modules.sandbox.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.sandbox.dto.CodeAnalysisRequest;
import com.zhima.modules.sandbox.dto.CodeAnalysisResponse;
import com.zhima.modules.sandbox.dto.CodeExecuteRequest;
import com.zhima.modules.sandbox.dto.CodeExecuteResponse;
import com.zhima.modules.sandbox.entity.CodeExecution;
import com.zhima.modules.sandbox.mapper.CodeExecutionMapper;
import com.zhima.modules.sandbox.service.SandboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * 代码沙箱服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SandboxServiceImpl implements SandboxService {
    
    private final CodeExecutionMapper codeExecutionMapper;
    private final ChatClient chatClient;
    
    // 默认超时时间（秒）
    private static final int DEFAULT_TIMEOUT = 5;
    
    // 最大超时时间（秒）
    private static final int MAX_TIMEOUT = 30;
    
    // 临时文件目录
    private static final String TEMP_DIR = System.getProperty("java.io.tmpdir") + "/sandbox/";
    
    // 编译器检测缓存
    private CompilerType cachedCompilerType = null;
    private String detectedVcvarsPath = null;
    
    @Override
    public CodeExecuteResponse executeCode(CodeExecuteRequest request) {
        String executionId = UUID.randomUUID().toString();
        String language = request.getLanguage().toLowerCase();
        int timeout = request.getTimeout() != null ? 
            Math.min(request.getTimeout(), MAX_TIMEOUT) : DEFAULT_TIMEOUT;
        
        // 自动规范化代码格式（处理换行符、空格等）
        String normalizedCode = normalizeCode(request.getCode());
        
        log.info("开始执行代码: executionId={}, language={}, timeout={}s", 
            executionId, language, timeout);
        
        // 创建执行记录
        CodeExecution execution = CodeExecution.builder()
            .executionId(executionId)
            .userId(request.getUserId())
            .language(language)
            .code(normalizedCode)
            .input(request.getInput())
            .status("PENDING")
            .build();
        codeExecutionMapper.insert(execution);
        
        try {
            // 更新状态为运行中
            execution.setStatus("RUNNING");
            codeExecutionMapper.updateById(execution);
            
            // 执行代码
            long startTime = System.currentTimeMillis();
            ExecutionResult result = executeCodeInSandbox(language, normalizedCode, 
                request.getInput(), timeout);
            long endTime = System.currentTimeMillis();
            
            // 更新执行结果
            execution.setStatus(result.getStatus());
            execution.setOutput(result.getOutput());
            execution.setError(result.getError());
            execution.setExecutionTime(endTime - startTime);
            execution.setMemoryUsage(result.getMemoryUsage());
            codeExecutionMapper.updateById(execution);
            
            log.info("代码执行完成: executionId={}, status={}, time={}ms", 
                executionId, result.getStatus(), endTime - startTime);
            
            return buildResponse(execution);
            
        } catch (Exception e) {
            log.error("代码执行异常: executionId={}", executionId, e);
            
            // 更新为失败状态
            execution.setStatus("FAILED");
            execution.setError("执行异常: " + e.getMessage());
            codeExecutionMapper.updateById(execution);
            
            return buildResponse(execution);
        }
    }
    
    @Override
    public CodeExecuteResponse getExecutionResult(String executionId) {
        CodeExecution execution = codeExecutionMapper.selectOne(
            new LambdaQueryWrapper<CodeExecution>()
                .eq(CodeExecution::getExecutionId, executionId)
        );
        
        if (execution == null) {
            return null;
        }
        
        return buildResponse(execution);
    }
    
    /**
     * 自动规范化代码格式
     * 支持用户直接粘贴代码，无需手动处理换行符、转义字符等
     */
    private String normalizeCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return code;
        }
        
        // 1. 统一换行符格式（将 \r\n 转为 \n）- 优先处理
        code = code.replace("\r\n", "\n").replace("\r", "\n");
        
        // 2. 去除首尾空白字符
        code = code.trim();
        
        // 3. 仅在代码为单行格式（没有实际换行符）时，将字面量转义字符转换为真实字符
        //    多行代码由步骤1统一换行符处理，无需此转换
        //    避免破坏 Python、Java、JavaScript 等语言字符串中的合法转义序列
        if (!code.contains("\n")) {
            code = code.replace("\\n", "\n");
            code = code.replace("\\t", "\t");
            code = code.replace("\\r", "\r");
        }
        
        // 4. 去除行尾多余的空格（保留缩进）
        String[] lines = code.split("\n");
        code = java.util.Arrays.stream(lines)
            .map(line -> line.replaceAll(" +$", ""))
            .collect(Collectors.joining("\n"));
        
        return code;
    }
    
    @Override
    public Page<CodeExecuteResponse> getUserExecutionHistory(String userId, Integer page, Integer size) {
        // 设置默认值
        if (page == null || page < 1) {
            page = 1;
        }
        if (size == null || size < 1) {
            size = 10;
        }
        
        // 分页查询
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CodeExecution> pageInfo = 
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CodeExecution> result = 
            codeExecutionMapper.selectPage(
                pageInfo,
                new LambdaQueryWrapper<CodeExecution>()
                    .eq(CodeExecution::getUserId, userId)
                    .orderByDesc(CodeExecution::getCreateTime)
            );
        
        // 转换为响应DTO
        List<CodeExecuteResponse> responses = result.getRecords().stream()
            .map(this::buildResponse)
            .collect(Collectors.toList());
        
        // 构建分页结果
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CodeExecuteResponse> responsePage = 
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>();
        responsePage.setRecords(responses);
        responsePage.setTotal(result.getTotal());
        responsePage.setSize(result.getSize());
        responsePage.setCurrent(result.getCurrent());
        
        return responsePage;
    }
    
    @Override
    public CodeExecuteResponse getLatestExecution(String userId) {
        CodeExecution execution = codeExecutionMapper.selectOne(
            new LambdaQueryWrapper<CodeExecution>()
                .eq(CodeExecution::getUserId, userId)
                .orderByDesc(CodeExecution::getCreateTime)
                .last("LIMIT 1")
        );
        
        if (execution == null) {
            return null;
        }
        
        return buildResponse(execution);
    }
    
    /**
     * 在沙箱中执行代码
     */
    private ExecutionResult executeCodeInSandbox(String language, String code, 
                                                  String input, int timeout) {
        try {
            switch (language) {
                case "python":
                    return executePython(code, input, timeout);
                case "java":
                    return executeJava(code, input, timeout);
                case "javascript":
                case "js":
                    return executeJavaScript(code, input, timeout);
                case "typescript":
                case "ts":
                    return executeTypeScript(code, input, timeout);
                case "cpp":
                case "c++":
                    return executeCpp(code, input, timeout);
                case "c":
                    return executeC(code, input, timeout);
                case "go":
                    return executeGo(code, input, timeout);
                case "rust":
                case "rs":
                    return executeRust(code, input, timeout);
                default:
                    return ExecutionResult.builder()
                        .status("FAILED")
                        .error("不支持的编程语言: " + language)
                        .build();
            }
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("执行错误: " + e.getMessage())
                .build();
        }
    }
    
    /**
     * 执行Python代码
     */
    private ExecutionResult executePython(String code, String input, int timeout) {
        Path tempFile = null;
        try {
            // 安全检查：检测危险代码
            String securityCheck = checkPythonSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }
            
            // 创建临时文件
            Files.createDirectories(Path.of(TEMP_DIR));
            tempFile = Files.createTempFile(Path.of(TEMP_DIR), "code_", ".py");
            Files.writeString(tempFile, code);
            
            // 智能检测Python命令（Windows用python，Linux/Mac用python3）
            String pythonCommand = detectPythonCommand();
            log.info("使用Python命令: {}", pythonCommand);
            
            // 构建命令
            ProcessBuilder processBuilder = new ProcessBuilder(pythonCommand, tempFile.toString());
            processBuilder.directory(new File(TEMP_DIR));
            
            // 设置环境变量限制和UTF-8编码
            processBuilder.environment().put("PYTHONPATH", "");
            processBuilder.environment().put("PYTHONDONTWRITEBYTECODE", "1");
            processBuilder.environment().put("PYTHONIOENCODING", "UTF-8");
            processBuilder.environment().put("PYTHONUTF8", "1");
            
            return executeProcess(processBuilder, input, timeout);
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("Python执行错误: " + e.getMessage())
                .build();
        } finally {
            // 清理临时文件
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("删除临时文件失败", e);
                }
            }
        }
    }
    
    /**
     * 检测系统中可用的Python命令
     */
    private String detectPythonCommand() {
        // Windows系统通常使用python命令，Linux/Mac使用python3
        String[] candidates = {"python", "python3", "py"};
        
        for (String cmd : candidates) {
            try {
                ProcessBuilder pb = new ProcessBuilder(cmd, "--version");
                pb.redirectErrorStream(true);
                Process process = pb.start();
                boolean completed = process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
                
                if (completed && process.exitValue() == 0) {
                    log.info("检测到Python命令: {}", cmd);
                    return cmd;
                }
            } catch (Exception e) {
                // 忽略，尝试下一个
            }
        }
        
        // 默认返回python
        return "python";
    }
    
    /**
     * 执行Java代码
     */
    private ExecutionResult executeJava(String code, String input, int timeout) {
        Path tempDir = null;
        try {
            // 安全检查：检测危险代码
            String securityCheck = checkJavaSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }
            
            // 创建临时目录
            Files.createDirectories(Path.of(TEMP_DIR));
            tempDir = Files.createTempDirectory(Path.of(TEMP_DIR), "java_");
            
            // 提取包名和类名
            String packageName = extractPackageName(code);
            String className = extractClassName(code);
            if (className == null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error("无法从代码中提取类名，请确保代码包含public class定义")
                    .build();
            }
            
            // 写入Java文件（使用UTF-8编码）
            Path javaFile = tempDir.resolve(className + ".java");
            Files.writeString(javaFile, code, java.nio.charset.StandardCharsets.UTF_8);
            
            // 编译Java代码（指定UTF-8编码）
            ProcessBuilder compileProcess = new ProcessBuilder(
                "javac", "-encoding", "UTF-8", "-d", tempDir.toString(), javaFile.toString()
            );
            compileProcess.directory(tempDir.toFile());
            
            ExecutionResult compileResult = executeProcess(compileProcess, null, timeout);
            if (!"SUCCESS".equals(compileResult.getStatus())) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error("编译失败: " + compileResult.getError())
                    .build();
            }
            
            // 运行Java代码
            // 如果有包名，需要使用完整类名（包名.类名）
            String fullClassName = (packageName != null && !packageName.isEmpty()) 
                ? packageName + "." + className 
                : className;
            
            ProcessBuilder runProcess = new ProcessBuilder(
                "java", "-Dfile.encoding=UTF-8", "-cp", tempDir.toString(), fullClassName
            );
            runProcess.directory(tempDir.toFile());
            
            // 限制内存（256MB足够日常使用）
            runProcess.command().add(1, "-Xmx256m");

            
            return executeProcess(runProcess, input, timeout);
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("Java执行错误: " + e.getMessage())
                .build();
        } finally {
            // 清理临时文件
            if (tempDir != null) {
                try {
                    deleteDirectory(tempDir.toFile());
                } catch (IOException e) {
                    log.warn("删除临时目录失败", e);
                }
            }
        }
    }
    
    /**
     * 执行JavaScript代码
     */
    private ExecutionResult executeJavaScript(String code, String input, int timeout) {
        Path tempFile = null;
        try {
            // 安全检查：检测危险代码
            String securityCheck = checkJavaScriptSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }
            
            // 创建临时文件
            Files.createDirectories(Path.of(TEMP_DIR));
            tempFile = Files.createTempFile(Path.of(TEMP_DIR), "code_", ".js");
            Files.writeString(tempFile, code, java.nio.charset.StandardCharsets.UTF_8);
            
            // 构建命令（使用Node.js）
            ProcessBuilder processBuilder = new ProcessBuilder("node", tempFile.toString());
            processBuilder.directory(new File(TEMP_DIR));
            
            // 禁用某些危险的Node.js功能并设置UTF-8编码
            processBuilder.command().add(1, "--no-warnings");
            processBuilder.environment().put("NODE_OPTIONS", "--input-type=utf-8");
            
            return executeProcess(processBuilder, input, timeout);
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("JavaScript执行错误: " + e.getMessage())
                .build();
        } finally {
            // 清理临时文件
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("删除临时文件失败", e);
                }
            }
        }
    }
    
    /**
     * 执行TypeScript代码
     */
    private ExecutionResult executeTypeScript(String code, String input, int timeout) {
        Path tempFile = null;
        try {
            // 安全检查：检测危险代码
            String securityCheck = checkJavaScriptSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }
            
            // 创建临时文件
            Files.createDirectories(Path.of(TEMP_DIR));
            tempFile = Files.createTempFile(Path.of(TEMP_DIR), "code_", ".ts");
            Files.writeString(tempFile, code, java.nio.charset.StandardCharsets.UTF_8);
            
            // 使用ts-node直接执行TypeScript（需要安装ts-node）
            ProcessBuilder processBuilder = new ProcessBuilder("npx", "ts-node", tempFile.toString());
            processBuilder.directory(new File(TEMP_DIR));
            
            // 设置UTF-8编码
            processBuilder.environment().put("TS_NODE_FILES", "true");
            processBuilder.environment().put("TS_NODE_TRANSPILE_ONLY", "true");
            
            // 增加超时时间，因为npx需要下载依赖
            int extendedTimeout = Math.max(timeout, 30);
            
            return executeProcess(processBuilder, input, extendedTimeout);
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("TypeScript执行错误: " + e.getMessage() + "\n提示：需要安装ts-node (npm install -g ts-node)")
                .build();
        } finally {
            // 清理临时文件
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("删除临时文件失败", e);
                }
            }
        }
    }
    
    /**
     * 执行C/C++代码的通用方法
     */
    private ExecutionResult executeCOrCpp(String code, String input, int timeout,
                                          String dirPrefix, String fileExtension, boolean isCpp) {
        Path tempDir = null;
        try {
            // 安全检查
            String securityCheck = checkCppSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }

            // 创建临时目录
            Files.createDirectories(Path.of(TEMP_DIR));
            tempDir = Files.createTempDirectory(Path.of(TEMP_DIR), dirPrefix);

            // 写入源文件
            Path sourceFile = tempDir.resolve("main" + fileExtension);
            Files.writeString(sourceFile, code, java.nio.charset.StandardCharsets.UTF_8);

            // 检测编译器并编译
            ProcessBuilder compileProcess = createCompileCommand(sourceFile, tempDir.resolve("main"), isCpp);
            if (compileProcess == null) {
                String lang = isCpp ? "C++" : "C";
                String compiler = isCpp ? "G++" : "GCC";
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error("编译失败: 未找到 " + lang + " 编译器。请安装 MinGW-w64 (" + compiler + ") 或 Visual Studio。")
                    .build();
            }
            compileProcess.directory(tempDir.toFile());

            ExecutionResult compileResult = executeProcess(compileProcess, null, timeout);
            if (!"SUCCESS".equals(compileResult.getStatus())) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error("编译失败: " + compileResult.getError())
                    .build();
            }

            // 运行编译后的程序
            ProcessBuilder runProcess = new ProcessBuilder(
                tempDir.resolve("main").toString()
            );
            runProcess.directory(tempDir.toFile());

            return executeProcess(runProcess, input, timeout);

        } catch (Exception e) {
            String lang = isCpp ? "C++" : "C";
            return ExecutionResult.builder()
                .status("FAILED")
                .error(lang + "执行错误: " + e.getMessage())
                .build();
        } finally {
            // 清理临时文件
            if (tempDir != null) {
                try {
                    deleteDirectory(tempDir.toFile());
                } catch (IOException e) {
                    log.warn("删除临时目录失败", e);
                }
            }
        }
    }

    /**
     * 执行C++代码
     */
    private ExecutionResult executeCpp(String code, String input, int timeout) {
        return executeCOrCpp(code, input, timeout, "cpp_", ".cpp", true);
    }

    /**
     * 执行C代码
     */
    private ExecutionResult executeC(String code, String input, int timeout) {
        return executeCOrCpp(code, input, timeout, "c_", ".c", false);
    }
    
    /**
     * 执行Go代码
     */
    private ExecutionResult executeGo(String code, String input, int timeout) {
        Path tempFile = null;
        try {
            // 安全检查
            String securityCheck = checkGoSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }
            
            // 创建临时文件
            Files.createDirectories(Path.of(TEMP_DIR));
            tempFile = Files.createTempFile(Path.of(TEMP_DIR), "code_", ".go");
            Files.writeString(tempFile, code, java.nio.charset.StandardCharsets.UTF_8);
            
            // 运行Go代码（go run会自动编译并运行）
            ProcessBuilder processBuilder = new ProcessBuilder("go", "run", tempFile.toString());
            processBuilder.directory(new File(TEMP_DIR));
            
            // 设置UTF-8编码
            processBuilder.environment().put("GO111MODULE", "off");
            
            return executeProcess(processBuilder, input, timeout);
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("Go执行错误: " + e.getMessage())
                .build();
        } finally {
            // 清理临时文件
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("删除临时文件失败", e);
                }
            }
        }
    }
    
    /**
     * 执行Rust代码
     */
    private ExecutionResult executeRust(String code, String input, int timeout) {
        Path tempDir = null;
        try {
            // 安全检查
            String securityCheck = checkRustSecurity(code);
            if (securityCheck != null) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error(securityCheck)
                    .build();
            }
            
            // 创建临时目录
            Files.createDirectories(Path.of(TEMP_DIR));
            tempDir = Files.createTempDirectory(Path.of(TEMP_DIR), "rust_");
            
            // 写入Rust文件
            Path rustFile = tempDir.resolve("main.rs");
            Files.writeString(rustFile, code, java.nio.charset.StandardCharsets.UTF_8);
            
            // 编译Rust代码
            ProcessBuilder compileProcess = new ProcessBuilder(
                "rustc", "-o", tempDir.resolve("main").toString(), rustFile.toString(),
                "-C", "link-arg=/SUBSYSTEM:CONSOLE"
            );
            compileProcess.directory(tempDir.toFile());
            
            // 设置UTF-8编码
            compileProcess.environment().put("RUSTFLAGS", "-C link-arg=/UTF-8");
            
            ExecutionResult compileResult = executeProcess(compileProcess, null, timeout);
            if (!"SUCCESS".equals(compileResult.getStatus())) {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .error("编译失败: " + compileResult.getError())
                    .build();
            }
            
            // 运行编译后的程序
            ProcessBuilder runProcess = new ProcessBuilder(
                tempDir.resolve("main").toString()
            );
            runProcess.directory(tempDir.toFile());
            
            return executeProcess(runProcess, input, timeout);
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("Rust执行错误: " + e.getMessage())
                .build();
        } finally {
            // 清理临时文件
            if (tempDir != null) {
                try {
                    deleteDirectory(tempDir.toFile());
                } catch (IOException e) {
                    log.warn("删除临时目录失败", e);
                }
            }
        }
    }
    
    /**
     * 执行进程
     */
    private ExecutionResult executeProcess(ProcessBuilder processBuilder, 
                                           String input, int timeout) {
        try {
            // 启动进程
            Process process = processBuilder.start();
            
            // 如果有输入，写入标准输入
            if (input != null && !input.isEmpty()) {
                try (OutputStream outputStream = process.getOutputStream()) {
                    outputStream.write(input.getBytes());
                    outputStream.flush();
                }
            }
            
            // 使用ExecutorService管理超时
            ExecutorService executor = Executors.newFixedThreadPool(2);
            
            final Process finalProcess = process;
            Future<String> outputFuture = executor.submit(() -> {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(finalProcess.getInputStream(), java.nio.charset.StandardCharsets.UTF_8)
                );
                StringBuilder output = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
                return output.toString();
            });
            
            Future<String> errorFuture = executor.submit(() -> {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(finalProcess.getErrorStream(), java.nio.charset.StandardCharsets.UTF_8)
                );
                StringBuilder error = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    error.append(line).append("\n");
                }
                return error.toString();
            });
            
            // 等待进程完成或超时
            boolean completed = process.waitFor(timeout, TimeUnit.SECONDS);
            
            String output = outputFuture.get(1, TimeUnit.SECONDS);
            String error = errorFuture.get(1, TimeUnit.SECONDS);
            
            executor.shutdownNow();
            
            if (!completed) {
                // 超时，销毁进程
                process.destroyForcibly();
                return ExecutionResult.builder()
                    .status("TIMEOUT")
                    .output(output.trim())
                    .error("执行超时（超过" + timeout + "秒）")
                    .build();
            }
            
            int exitCode = process.exitValue();
            
            if (exitCode == 0) {
                return ExecutionResult.builder()
                    .status("SUCCESS")
                    .output(output.trim())
                    .memoryUsage(estimateMemoryUsage())
                    .build();
            } else {
                return ExecutionResult.builder()
                    .status("FAILED")
                    .output(output.trim())
                    .error(error.trim())
                    .build();
            }
            
        } catch (Exception e) {
            return ExecutionResult.builder()
                .status("FAILED")
                .error("进程执行错误: " + e.getMessage())
                .build();
        }
    }
    
    /**
     * 从Java代码中提取类名
     */
    private String extractClassName(String code) {
        // 简单的正则表达式提取public class名称
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
            "public\\s+class\\s+(\\w+)"
        );
        java.util.regex.Matcher matcher = pattern.matcher(code);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
    
    /**
     * 从Java代码中提取包名
     */
    private String extractPackageName(String code) {
        // 匹配 package 声明
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
            "^\\s*package\\s+([\\w.]+)\\s*;",
            java.util.regex.Pattern.MULTILINE
        );
        java.util.regex.Matcher matcher = pattern.matcher(code);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
    
    /**
     * Python代码安全检查
     */
    private String checkPythonSecurity(String code) {
        // 检测危险的导入
        String[] dangerousImports = {
            "os.system", "os.popen", "subprocess",
            "__import__", "importlib", "ctypes",
            "socket", "urllib", "requests",
            "shutil", "pickle", "marshal"
        };
        
        for (String dangerous : dangerousImports) {
            if (code.contains(dangerous)) {
                return "禁止使用危险模块: " + dangerous;
            }
        }
        
        // 检测内置函数的滥用
        String[] dangerousFunctions = {
            "eval(", "exec(", "compile(",
            "open(", "file(", "input("
        };
        
        for (String func : dangerousFunctions) {
            if (code.contains(func)) {
                return "禁止使用危险函数: " + func;
            }
        }
        
        return null;
    }
    
    /**
     * Java代码安全检查
     */
    private String checkJavaSecurity(String code) {
        // 检测危险的类和方法
        String[] dangerousPatterns = {
            "Runtime.getRuntime", "ProcessBuilder",
            "System.exit", "System.gc",
            "FileWriter", "FileOutputStream",
            "Socket", "ServerSocket",
            "Class.forName", "ClassLoader"
        };
        
        for (String pattern : dangerousPatterns) {
            if (code.contains(pattern)) {
                return "禁止使用危险的Java API: " + pattern;
            }
        }
        
        // 检测反射使用
        if (code.contains(".getMethod") || code.contains(".invoke")) {
            return "禁止使用反射机制";
        }
        
        return null;
    }
    
    /**
     * JavaScript代码安全检查
     */
    private String checkJavaScriptSecurity(String code) {
        // 检测危险的函数
        String[] dangerousFunctions = {
            "eval(", "Function(", "setTimeout(",
            "setInterval(", "require(",
            "process.", "child_process",
            "fs.", "net.", "http."
        };
        
        for (String func : dangerousFunctions) {
            if (code.contains(func)) {
                return "禁止使用危险函数: " + func;
            }
        }
        
        return null;
    }
    
    /**
     * C/C++代码安全检查
     */
    private String checkCppSecurity(String code) {
        // 检测危险的函数
        String[] dangerousFunctions = {
            "system(", "popen(", "exec(",
            "fork(", "ptrace"
        };
        
        for (String func : dangerousFunctions) {
            if (code.contains(func)) {
                return "禁止使用危险函数: " + func;
            }
        }
        
        return null;
    }
    
    /**
     * Go代码安全检查
     */
    private String checkGoSecurity(String code) {
        // 检测危险的包和函数
        String[] dangerousPatterns = {
            "os/exec", "syscall", "unsafe",
            "runtime.LockOSThread"
        };
        
        for (String pattern : dangerousPatterns) {
            if (code.contains(pattern)) {
                return "禁止使用危险的Go包: " + pattern;
            }
        }
        
        return null;
    }
    
    /**
     * Rust代码安全检查
     */
    private String checkRustSecurity(String code) {
        // 检测危险的函数
        String[] dangerousPatterns = {
            "std::process::Command",
            "std::fs::",
            "std::net::",
            "unsafe {"
        };
        
        for (String pattern : dangerousPatterns) {
            if (code.contains(pattern)) {
                return "禁止使用危险的Rust功能: " + pattern;
            }
        }
        
        return null;
    }
    
    /**
     * 创建Java安全策略文件
     */
    private String createSecurityPolicy() {
        try {
            Path policyFile = Files.createTempFile(Path.of(TEMP_DIR), "security_", ".policy");
            String policyContent = 
                "grant {\n" +
                "    permission java.lang.RuntimePermission \"accessClassInPackage.sun.*\";\n" +
                "    permission java.lang.RuntimePermission \"modifyThread\";\n" +
                "    permission java.lang.RuntimePermission \"stopThread\";\n" +
                "    permission java.io.FilePermission \"<<ALL FILES>>\", \"read\";\n" +
                "    permission java.util.PropertyPermission \"*\", \"read\";\n" +
                "};\n";
            Files.writeString(policyFile, policyContent);
            return policyFile.toString();
        } catch (IOException e) {
            log.error("创建安全策略文件失败", e);
            return "";
        }
    }
    
    /**
     * 估算内存使用（简化版）
     */
    private Long estimateMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024; // KB
    }
    
    /**
     * 递归删除目录  在临时文件中的目录
     */
    private void deleteDirectory(File directory) throws IOException {
        if (directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteDirectory(file);
                }
            }
        }
        Files.deleteIfExists(directory.toPath());
    }
    
    /**
     * 构建响应对象
     */
    private CodeExecuteResponse buildResponse(CodeExecution execution) {
        return CodeExecuteResponse.builder()
            .executionId(execution.getExecutionId())
            .language(execution.getLanguage())
            .status(execution.getStatus())
            .output(execution.getOutput())
            .error(execution.getError())
            .executionTime(execution.getExecutionTime())
            .memoryUsage(execution.getMemoryUsage())
            .createTime(execution.getCreateTime())
            .build();
    }
    
    @Override
    public CodeAnalysisResponse analyzeCode(CodeAnalysisRequest request) {
        String language = request.getLanguage().toLowerCase();
        String code = request.getCode();
        String analysisType = request.getAnalysisType().toLowerCase();
        
        log.info("开始分析代码: language={}, type={}", language, analysisType);
        
        try {
            String prompt = buildAnalysisPrompt(language, code, analysisType);
            
            // 调用AI模型进行分析
            String analysisResult = chatClient.prompt()
                .user(prompt)
                .call()
                .content();
            
            log.info("代码分析完成: type={}", analysisType);
            
            // 根据分析类型解析结果
            return parseAnalysisResult(analysisType, analysisResult);
            
        } catch (Exception e) {
            log.error("代码分析失败", e);
            return CodeAnalysisResponse.builder()
                .analysisType(analysisType)
                .content("⚠️ AI 代码分析暂时不可用，请检查在线 API 配置与 AI_API_KEY 环境变量。代码运行功能不受影响。")
                .build();
        }
    }
    
    /**
     * 构建分析提示词
     */
    private String buildAnalysisPrompt(String language, String code, String analysisType) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("你是一个专业的编程导师，擅长代码分析和教学。\n\n");
        prompt.append("请分析以下").append(getLanguageName(language)).append("代码：\n\n");
        prompt.append("```\n").append(code).append("\n```\n\n");
        
        switch (analysisType) {
            case "explain":
                prompt.append("请逐行解释这段代码的功能和逻辑，用通俗易懂的语言，适合编程初学者理解。\n");
                prompt.append("解释格式要求：\n");
                prompt.append("1. 先总体说明代码的功能\n");
                prompt.append("2. 然后按代码块或关键行进行详细解释\n");
                prompt.append("3. 解释中涉及的概念要简单说明\n");
                break;
                
            case "optimize":
                prompt.append("请对这段代码进行全面诊断与优化（控制在 400 字内），按以下结构输出：\n");
                prompt.append("1. ### 存在问题：指出潜在 Bug、边界缺陷或不良写法\n");
                prompt.append("2. ### 优化建议：给出性能、可读性与最佳实践改进点\n");
                prompt.append("3. ### 优化示例：给出精炼的改进版核心代码\n");
                break;
                
            case "quality":
                prompt.append("请对这段代码进行质量评估，包括：\n");
                prompt.append("1. 给出1-10分的评分（10分为最高）\n");
                prompt.append("2. 列出代码的优点\n");
                prompt.append("3. 指出存在的问题和不足\n");
                prompt.append("4. 提供改进建议\n");
                prompt.append("\n请按以下格式返回：\n");
                prompt.append("评分：X/10\n");
                prompt.append("优点：...\n");
                prompt.append("问题：...\n");
                prompt.append("建议：...\n");
                break;
                
            default:
                prompt.append("请分析这段代码。");
        }
        
        return prompt.toString();
    }
    
    /**
     * 获取编程语言中文名称
     */
    private String getLanguageName(String language) {
        switch (language) {
            case "python":
                return "Python";
            case "java":
                return "Java";
            case "javascript":
            case "js":
                return "JavaScript";
            case "typescript":
            case "ts":
                return "TypeScript";
            case "cpp":
            case "c++":
                return "C++";
            case "c":
                return "C";
            case "go":
                return "Go";
            case "rust":
            case "rs":
                return "Rust";
            default:
                return language;
        }
    }
    
    /**
     * 解析分析结果
     */
    private CodeAnalysisResponse parseAnalysisResult(String analysisType, String content) {
        CodeAnalysisResponse.CodeAnalysisResponseBuilder builder = CodeAnalysisResponse.builder()
            .analysisType(analysisType)
            .content(content);
        
        if ("quality".equals(analysisType)) {
            // 尝试从内容中提取评分
            Integer score = extractScore(content);
            builder.score(score);
            
            // 提取问题和建议
            String issues = extractSection(content, "问题");
            String suggestions = extractSection(content, "建议");
            builder.issues(issues).suggestions(suggestions);
        } else if ("optimize".equals(analysisType)) {
            // 提取优化建议
            String suggestions = extractSection(content, "建议");
            if (suggestions == null || suggestions.isEmpty()) {
                suggestions = content;
            }
            builder.suggestions(suggestions);
        }
        
        return builder.build();
    }
    
    /**
     * 从内容中提取评分
     */
    private Integer extractScore(String content) {
        try {
            // 匹配 "评分：X/10" 或 "评分: X/10" 格式
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "评分[：:]\\s*(\\d+)/10"
            );
            java.util.regex.Matcher matcher = pattern.matcher(content);
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }
        } catch (Exception e) {
            log.warn("提取评分失败", e);
        }
        return null;
    }
    
    /**
     * 从内容中提取指定部分
     */
    private String extractSection(String content, String sectionName) {
        try {
            // 匹配 "sectionName：..." 直到下一个标题或结尾
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                sectionName + "[：:]\\s*([\\s\\S]*?)(?=\\n\\w+[：:]|$)"
            );
            java.util.regex.Matcher matcher = pattern.matcher(content);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        } catch (Exception e) {
            log.warn("提取部分内容失败: {}", sectionName, e);
        }
        return null;
    }
    
    // ==================== C/C++ 编译器检测 ====================
    
    /**
     * 检测可用的 C/C++ 编译器
     * 优先检测 GCC (MinGW-w64)，其次检测 Visual Studio 的 MSVC
     */
    private CompilerType detectCompiler() {
        if (cachedCompilerType != null) return cachedCompilerType;
        
        // 1. 尝试 GCC (MinGW-w64)
        try {
            ProcessBuilder pb = new ProcessBuilder("gcc", "--version");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            if (p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0) {
                log.info("检测到 GCC 编译器");
                cachedCompilerType = CompilerType.GCC;
                return cachedCompilerType;
            }
        } catch (Exception ignored) {}
        
        // 2. 使用 vswhere.exe 查找 Visual Studio 安装路径（官方推荐方式）
        try {
            String[] vsPaths = {
                "C:\\Program Files (x86)\\Microsoft Visual Studio\\Installer\\vswhere.exe",
                "C:\\Program Files\\Microsoft Visual Studio\\Installer\\vswhere.exe"
            };
            String vswhere = null;
            for (String p : vsPaths) {
                if (new java.io.File(p).exists()) {
                    vswhere = p;
                    break;
                }
            }
            if (vswhere != null) {
                ProcessBuilder pb = new ProcessBuilder(vswhere,
                    "-latest", "-products", "*",
                    "-requires", "Microsoft.VisualStudio.Component.VC.Tools.x86.x64",
                    "-property", "installationPath");
                pb.redirectErrorStream(true);
                Process p = pb.start();
                if (p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    BufferedReader reader = new BufferedReader(
                        new InputStreamReader(p.getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
                    String vsPath = reader.readLine();
                    if (vsPath != null && !vsPath.isEmpty()) {
                        String vcvars = vsPath.trim() + "\\VC\\Auxiliary\\Build\\vcvarsall.bat";
                        if (new java.io.File(vcvars).exists()) {
                            detectedVcvarsPath = vcvars;
                            log.info("通过 vswhere 检测到 Visual Studio MSVC 编译器: {}", detectedVcvarsPath);
                            cachedCompilerType = CompilerType.MSVC;
                            return cachedCompilerType;
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        
        // 3. 尝试通过 where 命令查找 cl.exe（如果已在 PATH 中）
        try {
            ProcessBuilder pb = new ProcessBuilder("where.exe", "cl.exe");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            if (p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0) {
                log.info("在 PATH 中检测到 cl.exe");
                cachedCompilerType = CompilerType.MSVC;
                return cachedCompilerType;
            }
        } catch (Exception ignored) {}
        
        // 4. 尝试可能的 VS 安装路径模式（更广泛的匹配）
        String[] broadVsPaths = {
            "C:\\Program Files\\Microsoft Visual Studio\\2022\\Community\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files\\Microsoft Visual Studio\\2022\\Professional\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files\\Microsoft Visual Studio\\2022\\Enterprise\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files\\Microsoft Visual Studio\\2022\\Preview\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files (x86)\\Microsoft Visual Studio\\2022\\BuildTools\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files (x86)\\Microsoft Visual Studio\\2022\\Community\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files (x86)\\Microsoft Visual Studio\\2019\\Community\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files (x86)\\Microsoft Visual Studio\\2019\\Professional\\VC\\Auxiliary\\Build\\vcvarsall.bat",
            "C:\\Program Files (x86)\\Microsoft Visual Studio\\2019\\Enterprise\\VC\\Auxiliary\\Build\\vcvarsall.bat"
        };
        for (String path : broadVsPaths) {
            if (new java.io.File(path).exists()) {
                detectedVcvarsPath = path;
                log.info("通过 vswhere 检测到 Visual Studio MSVC 编译器: {}", detectedVcvarsPath);
                cachedCompilerType = CompilerType.MSVC;
                return cachedCompilerType;
            }
        }
        
        log.warn("未检测到任何 C/C++ 编译器");
        log.warn("提示: 请确保已安装 Visual Studio 并勾选了'使用 C++ 的桌面开发'工作负载");
        log.warn("提示: 也可以安装 MinGW-w64 (https://www.mingw-w64.org/) 来使用 GCC 编译器");
        cachedCompilerType = CompilerType.NONE;
        return cachedCompilerType;
    }
    
    /**
     * 创建 C/C++ 编译命令，自动根据检测到的编译器选择合适的编译参数
     */
    private ProcessBuilder createCompileCommand(Path sourceFile, Path outputFile, boolean isCpp) {
        CompilerType compiler = detectCompiler();
        
        if (compiler == CompilerType.GCC) {
            String compilerCmd = isCpp ? "g++" : "gcc";
            java.util.List<String> cmd = new java.util.ArrayList<>();
            cmd.add(compilerCmd);
            cmd.add("-o");
            cmd.add(outputFile.toString());
            cmd.add(sourceFile.toString());
            if (isCpp) {
                cmd.add("-std=c++17");
            }
            cmd.add("-O2");
            cmd.add("-fexec-charset=UTF-8");
            cmd.add("-finput-charset=UTF-8");
            log.info("使用 GCC 编译: {}", String.join(" ", cmd));
            return new ProcessBuilder(cmd);
        }
        
        if (compiler == CompilerType.MSVC) {
            String outputExe = outputFile.toString();
            if (!outputExe.endsWith(".exe")) {
                outputExe += ".exe";
            }
            
            String compileCmd;
            if (detectedVcvarsPath != null) {
                // 使用双引号包裹包含空格的路径，并转义双引号
                String vcvarsQuoted = "\"" + detectedVcvarsPath + "\"";
                String sourceQuoted = "\"" + sourceFile.toString() + "\"";
                // 只重定向vcvarsall.bat的输出，保留cl.exe的编译错误信息
                compileCmd = String.format(
                    "%s x64 >nul 2>&1 && cl.exe /nologo /O2 /utf-8 /Fe\"%s\" %s",
                    vcvarsQuoted, outputExe, sourceQuoted
                );
            } else {
                String sourceQuoted = "\"" + sourceFile.toString() + "\"";
                compileCmd = String.format(
                    "cl.exe /nologo /O2 /utf-8 /Fe\"%s\" %s",
                    outputExe, sourceQuoted
                );
            }
            log.info("使用 MSVC 编译: {}", compileCmd);
            // 在 cmd.exe 中先切换为 UTF-8 编码，再执行编译命令
            // 注意：不再重定向错误输出，以便捕获编译错误信息
            String fullCmd = "chcp 65001 >nul && " + compileCmd;
            ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", fullCmd);
            // 设置 UTF-8 编码环境变量
            pb.environment().put("JAVA_TOOL_OPTIONS", "-Dfile.encoding=UTF-8");
            pb.environment().put("PYTHONIOENCODING", "UTF-8");
            return pb;
        }
        
        return null;
    }
    
    /**
     * 编译器类型
     */
    private enum CompilerType {
        GCC, MSVC, NONE
    }
    
    /**
     * 执行结果内部类
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class ExecutionResult {
        private String status;
        private String output;
        private String error;
        private Long memoryUsage;
    }
}
