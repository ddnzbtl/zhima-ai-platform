package com.zhima.modules.submission.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.knowledge.entity.KnowledgeNode;
import com.zhima.modules.knowledge.entity.UserKnowledgeMastery;
import com.zhima.modules.knowledge.mapper.KnowledgeNodeMapper;
import com.zhima.modules.knowledge.mapper.UserKnowledgeMasteryMapper;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.mapper.QuestionMapper;
import com.zhima.modules.progress.service.ProgressService;
import com.zhima.modules.submission.dto.SubmissionListResponse;
import com.zhima.modules.submission.dto.SubmitRequest;
import com.zhima.modules.submission.entity.Submission;
import com.zhima.modules.submission.mapper.SubmissionMapper;
import com.zhima.modules.submission.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 判题服务实现
 * 支持 Java/Python/C/C++/JavaScript 的编译执行与测试用例验证
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionServiceImpl implements SubmissionService {

    private final SubmissionMapper submissionMapper;
    private final QuestionMapper questionMapper;
    private final ProgressService progressService;
    private final KnowledgeNodeMapper knowledgeNodeMapper;
    private final UserKnowledgeMasteryMapper userKnowledgeMasteryMapper;

    @Value("${app.judge.mode:local}")
    private String judgeMode;
    @Value("${app.judge.docker-memory:256m}")
    private String dockerMemory;
    @Value("${app.judge.docker-cpus:0.5}")
    private String dockerCpus;
    @Value("${app.judge.docker-pids:64}")
    private String dockerPids;
    @Value("${app.judge.java-image:docker.m.daocloud.io/library/eclipse-temurin:17-jdk-alpine}")
    private String javaImage;
    @Value("${app.judge.python-image:docker.m.daocloud.io/library/python:3.11-slim}")
    private String pythonImage;
    @Value("${app.judge.node-image:node:20-alpine}")
    private String nodeImage;
    @Value("${app.judge.gcc-image:gcc:13}")
    private String gccImage;
    @Value("${app.judge.go-image:golang:1.22-alpine}")
    private String goImage;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    @Transactional
    public Submission submit(String userId, SubmitRequest request) {
        Question question = questionMapper.selectById(request.getQuestionId());
        if (question == null) {
            throw new RuntimeException("题目不存在");
        }

        // 提交次数 +1
        question.setSubmitCount((question.getSubmitCount() != null ? question.getSubmitCount() : 0) + 1);
        questionMapper.updateById(question);

        // 真实判题：编译 + 执行 + 测试用例验证
        JudgeResult result = judgeCode(request.getCode(), request.getLanguage(), question.getTestCases());

        Submission submission = new Submission();
        submission.setUserId(userId);
        submission.setQuestionId(request.getQuestionId());
        submission.setCode(request.getCode());
        submission.setLanguage(request.getLanguage());
        submission.setStatus(result.pass ? "PASS" : "FAIL");
        submission.setScore(result.pass ? 100 : 0);
        submission.setExecutionTime(result.executionTime);
        submission.setOutput(buildOutput(result));

        submissionMapper.insert(submission);

        // 通过则更新通过次数
        if (result.pass) {
            question.setAcceptCount((question.getAcceptCount() != null ? question.getAcceptCount() : 0) + 1);
            questionMapper.updateById(question);

            // 更新学习进度
            try {
                String category = question.getCategory() != null ? question.getCategory() : "综合编程";
                progressService.updateProgress(userId, category, true);
            } catch (Exception e) {
                log.warn("更新学习进度失败: {}", e.getMessage());
            }

            // 更新知识点掌握度
            try {
                updateKnowledgeMastery(userId, question, true);
            } catch (Exception e) {
                log.warn("更新知识点掌握度失败: {}", e.getMessage());
            }
        }

        return submission;
    }

    /**
     * 判题核心逻辑：编译并执行代码，用测试用例验证
     */
    private JudgeResult judgeCode(String code, String language, String testCasesJson) {
        long startTime = System.currentTimeMillis();

        // 解析测试用例
        List<TestCase> testCases = parseTestCases(testCasesJson);
        if (testCases == null || testCases.isEmpty()) {
            // 没有测试用例，直接判定通过（仅提示）
            long cost = System.currentTimeMillis() - startTime;
            JudgeResult result = new JudgeResult();
            result.pass = true;
            result.executionTime = cost;
            result.message = "⚠️ 暂无测试用例，代码已提交成功！";
            return result;
        }

        // 获取要执行的代码
        String executeCode = prepareCode(code, language);

        // 安全检查：拦截危险系统调用
        String danger = findDangerousPattern(executeCode);
        if (danger != null) {
            JudgeResult blocked = new JudgeResult();
            blocked.pass = false;
            blocked.executionTime = System.currentTimeMillis() - startTime;
            blocked.message = "❌ 安全拦截：检测到不允许的系统调用（" + danger + "）";
            blocked.passedCount = 0;
            blocked.totalCount = testCases.size();
            return blocked;
        }

        // 单次编译/准备执行环境，所有用例复用并在 finally 中清理
        PreparedExecution prep = prepareExecution(executeCode, language);
        try {
            if (prep.compileError != null) {
                JudgeResult compileFail = new JudgeResult();
                compileFail.pass = false;
                compileFail.executionTime = System.currentTimeMillis() - startTime;
                compileFail.message = "❌ 编译失败：\n" + prep.compileError;
                compileFail.passedCount = 0;
                compileFail.totalCount = testCases.size();
                return compileFail;
            }

            // 逐用例执行
            StringBuilder outputBuilder = new StringBuilder();
            int passedCount = 0;
            boolean allPass = true;

            for (int i = 0; i < testCases.size(); i++) {
                TestCase tc = testCases.get(i);
                JudgeCaseResult caseResult = runTestCase(prep, tc, i + 1);

                if (caseResult.pass) {
                    passedCount++;
                    outputBuilder.append("✅ 测试用例 ").append(i + 1).append(" 通过\n");
                    outputBuilder.append("  输入: ").append(tc.getInput()).append("\n");
                    outputBuilder.append("  期望输出: ").append(tc.getExpected()).append("\n");
                } else {
                    allPass = false;
                    outputBuilder.append("❌ 测试用例 ").append(i + 1).append(" 未通过\n");
                    outputBuilder.append("  输入: ").append(tc.getInput()).append("\n");
                    outputBuilder.append("  期望输出: ").append(tc.getExpected()).append("\n");
                    outputBuilder.append("  实际输出: ").append(caseResult.actualOutput).append("\n");
                    if (caseResult.error != null && !caseResult.error.isEmpty()) {
                        outputBuilder.append("  错误: ").append(caseResult.error).append("\n");
                    }
                }
            }

            long cost = System.currentTimeMillis() - startTime;
            JudgeResult result = new JudgeResult();
            result.pass = allPass;
            result.executionTime = cost;
            result.message = outputBuilder.toString();
            result.passedCount = passedCount;
            result.totalCount = testCases.size();
            return result;
        } finally {
            cleanupDirectory(prep != null ? prep.workDir : null);
        }
    }

    /**
     * 准备要执行的代码：替换模板代码中的占位符
     */
    private String prepareCode(String code, String language) {
        if (code == null) return "";
        // 移除 // 请在此编写代码 等注释
        String cleaned = code.replaceAll("//\\s*请在此编写代码\\s*\n?", "");
        cleaned = cleaned.replaceAll("#\\s*请在此编写代码\\s*\n?", "");
        return cleaned;
    }

    /**
     * 解析测试用例 JSON
     */
    private List<TestCase> parseTestCases(String testCasesJson) {
        if (testCasesJson == null || testCasesJson.isEmpty()) {
            return null;
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode root = mapper.readTree(testCasesJson);
            if (root.isArray()) {
                List<TestCase> cases = new java.util.ArrayList<>();
                for (com.fasterxml.jackson.databind.JsonNode node : root) {
                    TestCase tc = new TestCase();
                    tc.setInput(node.has("input") ? node.get("input").asText() : "");
                    tc.setExpected(node.has("expected") ? node.get("expected").asText() : "");
                    tc.setName(node.has("name") ? node.get("name").asText() : "");
                    cases.add(tc);
                }
                return cases;
            }
        } catch (Exception e) {
            log.error("解析测试用例失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 执行单个测试用例（复用已编译的 PreparedExecution）
     */
    private JudgeCaseResult runTestCase(PreparedExecution prep, TestCase testCase, int caseNum) {
        JudgeCaseResult caseResult = new JudgeCaseResult();
        caseResult.caseNum = caseNum;

        try {
            if (prep == null || prep.command == null) {
                caseResult.pass = false;
                caseResult.error = "判题环境初始化失败";
                caseResult.actualOutput = "";
                return caseResult;
            }

            // 执行命令
            ProcessBuilder pb = new ProcessBuilder(prep.command);
            if (prep.workDir != null) {
                pb.directory(prep.workDir.toFile());
            }
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // 如果有输入，写入 stdin
            if (testCase.getInput() != null && !testCase.getInput().isEmpty()) {
                try (var writer = new java.io.OutputStreamWriter(
                        process.getOutputStream(), java.nio.charset.StandardCharsets.UTF_8)) {
                    writer.write(testCase.getInput());
                    writer.flush();
                }
            } else {
                process.getOutputStream().close();
            }

            // 设置 10 秒超时
            boolean finished = process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                caseResult.pass = false;
                caseResult.error = "执行超时（超过10秒）";
                caseResult.actualOutput = "";
                return caseResult;
            }

            String output = decodeProcessOutput(process.getInputStream().readAllBytes()).trim();
            String expected = testCase.getExpected().trim();

            caseResult.actualOutput = output;

            // 比较输出：按行比较，忽略行尾空白
            String[] outputLines = output.split("\n");
            String[] expectedLines = expected.split("\n");

            if (outputLines.length == expectedLines.length) {
                caseResult.pass = true;
                for (int i = 0; i < outputLines.length; i++) {
                    if (!outputLines[i].trim().equals(expectedLines[i].trim())) {
                        caseResult.pass = false;
                        break;
                    }
                }
            } else {
                // 宽松匹配（适用于单行输出）
                caseResult.pass = output.replaceAll("\\s+", "")
                        .equals(expected.replaceAll("\\s+", ""));
            }

        } catch (Exception e) {
            caseResult.pass = false;
            caseResult.error = e.getMessage() != null ? e.getMessage() : "执行异常";
            caseResult.actualOutput = "";
        }

        return caseResult;
    }

    private String decodeProcessOutput(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "";
        String utf8 = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        if (utf8.indexOf('\uFFFD') >= 0) {
            return new String(bytes, java.nio.charset.Charset.forName("GBK"));
        }
        return utf8;
    }

    private String buildJavaJudgeRunnerSource() {
        return "import java.io.*;\n"
             + "import java.lang.reflect.*;\n"
             + "import java.util.*;\n"
             + "public class JudgeRunner {\n"
             + "    public static void main(String[] args) throws Exception {\n"
             + "        BufferedReader br = new BufferedReader(new InputStreamReader(System.in, \"UTF-8\"));\n"
             + "        List<String> lines = new ArrayList<>();\n"
             + "        String line;\n"
             + "        while ((line = br.readLine()) != null) {\n"
             + "            if (!line.trim().isEmpty()) lines.add(line.trim());\n"
             + "        }\n"
             + "        Method target = null;\n"
             + "        for (Method m : Solution.class.getDeclaredMethods()) {\n"
             + "            if (Modifier.isPublic(m.getModifiers()) && !\"main\".equals(m.getName())) {\n"
             + "                target = m; break;\n"
             + "            }\n"
             + "        }\n"
             + "        if (target == null) { System.err.println(\"未找到 public 解题方法\"); System.exit(1); }\n"
             + "        target.setAccessible(true);\n"
             + "        Class<?>[] types = target.getParameterTypes();\n"
             + "        Object[] params = new Object[types.length];\n"
             + "        for (int i = 0; i < types.length; i++) {\n"
             + "            String raw = i < lines.size() ? lines.get(i) : \"\";\n"
             + "            params[i] = parseArg(raw, types[i]);\n"
             + "        }\n"
             + "        Solution sol = new Solution();\n"
             + "        Object res = target.invoke(sol, params);\n"
             + "        System.out.println(formatResult(res));\n"
             + "    }\n"
             + "    private static Object parseArg(String s, Class<?> t) throws Exception {\n"
             + "        s = s.trim();\n"
             + "        if (t == int.class || t == Integer.class) return Integer.parseInt(s);\n"
             + "        if (t == long.class || t == Long.class) return Long.parseLong(s);\n"
             + "        if (t == double.class || t == Double.class) return Double.parseDouble(s);\n"
             + "        if (t == boolean.class || t == Boolean.class) return Boolean.parseBoolean(s);\n"
             + "        if (t == String.class) {\n"
             + "            if (s.length() >= 2 && s.startsWith(\"\\\"\") && s.endsWith(\"\\\"\")) return s.substring(1, s.length() - 1);\n"
             + "            return s;\n"
             + "        }\n"
             + "        if (t == int[].class) {\n"
             + "            String inner = s.replaceAll(\"^\\\\[|\\\\]$\", \"\").trim();\n"
             + "            if (inner.isEmpty()) return new int[0];\n"
             + "            String[] parts = inner.split(\",\");\n"
             + "            int[] arr = new int[parts.length];\n"
             + "            for (int i = 0; i < parts.length; i++) arr[i] = Integer.parseInt(parts[i].trim());\n"
             + "            return arr;\n"
             + "        }\n"
             + "        if (t == String[].class) {\n"
             + "            String inner = s.replaceAll(\"^\\\\[|\\\\]$\", \"\").trim();\n"
             + "            if (inner.isEmpty()) return new String[0];\n"
             + "            String[] parts = inner.split(\",\");\n"
             + "            for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim().replaceAll(\"^\\\"|\\\"$\", \"\");\n"
             + "            return parts;\n"
             + "        }\n"
             + "        if (\"ListNode\".equals(t.getSimpleName())) {\n"
             + "            int[] vals = (int[]) parseArg(s, int[].class);\n"
             + "            if (vals.length == 0) return null;\n"
             + "            Constructor<?> ctor = t.getDeclaredConstructor(int.class);\n"
             + "            Field nextF = t.getDeclaredField(\"next\");\n"
             + "            Object head = ctor.newInstance(vals[0]), cur = head;\n"
             + "            for (int i = 1; i < vals.length; i++) {\n"
             + "                Object node = ctor.newInstance(vals[i]);\n"
             + "                nextF.set(cur, node);\n"
             + "                cur = node;\n"
             + "            }\n"
             + "            return head;\n"
             + "        }\n"
             + "        if (\"TreeNode\".equals(t.getSimpleName())) {\n"
             + "            String inner = s.replaceAll(\"^\\\\[|\\\\]$\", \"\").trim();\n"
             + "            if (inner.isEmpty()) return null;\n"
             + "            String[] parts = inner.split(\",\");\n"
             + "            if (\"null\".equals(parts[0].trim())) return null;\n"
             + "            Constructor<?> ctor = t.getDeclaredConstructor(int.class);\n"
             + "            Field leftF = t.getDeclaredField(\"left\"), rightF = t.getDeclaredField(\"right\");\n"
             + "            Object root = ctor.newInstance(Integer.parseInt(parts[0].trim()));\n"
             + "            Queue<Object> q = new LinkedList<>(); q.offer(root);\n"
             + "            int idx = 1;\n"
             + "            while (!q.isEmpty() && idx < parts.length) {\n"
             + "                Object node = q.poll();\n"
             + "                String lv = parts[idx++].trim();\n"
             + "                if (!\"null\".equals(lv)) { Object l = ctor.newInstance(Integer.parseInt(lv)); leftF.set(node, l); q.offer(l); }\n"
             + "                if (idx < parts.length) {\n"
             + "                    String rv = parts[idx++].trim();\n"
             + "                    if (!\"null\".equals(rv)) { Object r = ctor.newInstance(Integer.parseInt(rv)); rightF.set(node, r); q.offer(r); }\n"
             + "                }\n"
             + "            }\n"
             + "            return root;\n"
             + "        }\n"
             + "        return s;\n"
             + "    }\n"
             + "    private static String formatResult(Object res) throws Exception {\n"
             + "        if (res == null) return \"null\";\n"
             + "        if (res instanceof int[]) return Arrays.toString((int[]) res).replace(\" \", \"\");\n"
             + "        if (res instanceof long[]) return Arrays.toString((long[]) res).replace(\" \", \"\");\n"
             + "        if (res instanceof boolean[]) return Arrays.toString((boolean[]) res).replace(\" \", \"\");\n"
             + "        if (res instanceof Object[]) return Arrays.deepToString((Object[]) res).replace(\" \", \"\");\n"
             + "        if (\"ListNode\".equals(res.getClass().getSimpleName())) {\n"
             + "            Field valF = res.getClass().getDeclaredField(\"val\"), nextF = res.getClass().getDeclaredField(\"next\");\n"
             + "            StringBuilder sb = new StringBuilder(\"[\");\n"
             + "            Object cur = res;\n"
             + "            while (cur != null) {\n"
             + "                if (sb.length() > 1) sb.append(\",\");\n"
             + "                sb.append(valF.get(cur));\n"
             + "                cur = nextF.get(cur);\n"
             + "            }\n"
             + "            return sb.append(\"]\").toString();\n"
             + "        }\n"
             + "        return String.valueOf(res).replace(\" \", \"\");\n"
             + "    }\n"
             + "}\n";
    }

    private static final String[] DANGEROUS_KEYWORDS = {
            "Runtime.getRuntime", "ProcessBuilder", "System.exit", "java.nio.file.Files",
            "FileWriter", "FileOutputStream", "java.net.Socket", "ServerSocket",
            "os.system", "subprocess", "child_process", "fs.unlink", "fs.rm"
    };

    private String findDangerousPattern(String code) {
        if (code == null) return null;
        for (String kw : DANGEROUS_KEYWORDS) {
            if (code.contains(kw)) return kw;
        }
        return null;
    }

    private void cleanupDirectory(java.nio.file.Path dir) {
        if (dir == null || !java.nio.file.Files.exists(dir)) return;
        try (var walk = java.nio.file.Files.walk(dir)) {
            walk.sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> {
                        try { java.nio.file.Files.deleteIfExists(p); } catch (Exception ignored) {}
                    });
        } catch (Exception e) {
            log.warn("清理判题临时目录失败: {}", e.getMessage());
        }
    }

    private static class PreparedExecution {
        java.util.List<String> command;
        java.nio.file.Path workDir;
        String compileError;
    }

    private boolean isDockerMode() {
        return "docker".equalsIgnoreCase(judgeMode);
    }

    private java.util.List<String> buildDockerCommand(String image, java.nio.file.Path hostWorkDir,
                                                      java.util.List<String> innerCmd, boolean writable) {
        java.util.List<String> cmd = new java.util.ArrayList<>();
        cmd.add("docker");
        cmd.add("run");
        cmd.add("--rm");
        cmd.add("--init");
        cmd.add("-i");
        cmd.add("--network=none");
        cmd.add("--memory=" + dockerMemory);
        cmd.add("--cpus=" + dockerCpus);
        cmd.add("--pids-limit=" + dockerPids);
        cmd.add("--cap-drop=ALL");
        cmd.add("--security-opt=no-new-privileges");
        if (!writable) {
            cmd.add("--read-only");
            cmd.add("--tmpfs");
            cmd.add("/tmp:rw,noexec,nosuid,size=64m");
        }
        if (hostWorkDir != null) {
            cmd.add("-v");
            cmd.add(hostWorkDir.toAbsolutePath().toString() + ":/work:" + (writable ? "rw" : "ro"));
            cmd.add("-w");
            cmd.add("/work");
        }
        cmd.add(image);
        cmd.addAll(innerCmd);
        return cmd;
    }

    /**
     * 单次编译并准备执行命令，所有测试用例复用同一份编译产物
     */
    private PreparedExecution prepareExecution(String code, String language) {
        PreparedExecution prep = new PreparedExecution();
        String lang = language == null ? "" : language.toLowerCase();
        boolean docker = isDockerMode();
        try {
            switch (lang) {
                case "java": {
                    java.nio.file.Path srcDir = java.nio.file.Files.createTempDirectory("judge_java_");
                    prep.workDir = srcDir;
                    java.nio.file.Files.writeString(srcDir.resolve("Solution.java"), code,
                            java.nio.charset.StandardCharsets.UTF_8);

                    boolean hasMain = code.matches("(?s).*\\bstatic\\s+void\\s+main\\s*\\(.*");
                    java.util.List<String> compileCmd = new java.util.ArrayList<>();
                    compileCmd.add("javac");
                    compileCmd.add("-encoding");
                    compileCmd.add("UTF-8");
                    compileCmd.add("Solution.java");
                    if (code.contains("ListNode") && !code.contains("class ListNode")) {
                        java.nio.file.Files.writeString(srcDir.resolve("ListNode.java"),
                                "public class ListNode { public int val; public ListNode next; public ListNode() {} public ListNode(int val) { this.val = val; } public ListNode(int val, ListNode next) { this.val = val; this.next = next; } }\n",
                                java.nio.charset.StandardCharsets.UTF_8);
                        compileCmd.add("ListNode.java");
                    }
                    if (code.contains("TreeNode") && !code.contains("class TreeNode")) {
                        java.nio.file.Files.writeString(srcDir.resolve("TreeNode.java"),
                                "public class TreeNode { public int val; public TreeNode left; public TreeNode right; public TreeNode() {} public TreeNode(int val) { this.val = val; } public TreeNode(int val, TreeNode left, TreeNode right) { this.val = val; this.left = left; this.right = right; } }\n",
                                java.nio.charset.StandardCharsets.UTF_8);
                        compileCmd.add("TreeNode.java");
                    }
                    if (!hasMain) {
                        java.nio.file.Files.writeString(srcDir.resolve("JudgeRunner.java"),
                                buildJavaJudgeRunnerSource(), java.nio.charset.StandardCharsets.UTF_8);
                        compileCmd.add("JudgeRunner.java");
                    }

                    java.util.List<String> finalCompile = docker
                            ? buildDockerCommand(javaImage, srcDir, compileCmd, true)
                            : compileCmd;
                    ProcessBuilder compilePb = new ProcessBuilder(finalCompile);
                    compilePb.directory(srcDir.toFile());
                    compilePb.redirectErrorStream(true);
                    Process compileProcess = compilePb.start();
                    boolean compiled = compileProcess.waitFor(docker ? 30 : 15, java.util.concurrent.TimeUnit.SECONDS);
                    if (!compiled) {
                        compileProcess.destroyForcibly();
                        prep.compileError = "Java 编译超时";
                        return prep;
                    }
                    if (compileProcess.exitValue() != 0) {
                        prep.compileError = decodeProcessOutput(compileProcess.getInputStream().readAllBytes()).trim();
                        return prep;
                    }

                    String mainClass = hasMain ? "Solution" : "JudgeRunner";
                    java.util.List<String> innerRun = java.util.List.of(
                            "java", "-Dfile.encoding=UTF-8", "-cp", docker ? "/work" : srcDir.toString(), mainClass
                    );
                    prep.command = docker
                            ? buildDockerCommand(javaImage, srcDir, innerRun, false)
                            : innerRun;
                    return prep;
                }
                case "python": {
                    if (docker) {
                        java.nio.file.Path srcDir = java.nio.file.Files.createTempDirectory("judge_py_");
                        prep.workDir = srcDir;
                        java.nio.file.Files.writeString(srcDir.resolve("solution.py"), code,
                                java.nio.charset.StandardCharsets.UTF_8);
                        prep.command = buildDockerCommand(pythonImage, srcDir,
                                java.util.List.of("python3", "-u", "/work/solution.py"), false);
                    } else {
                        prep.command = java.util.List.of("python", "-u", "-c", code);
                    }
                    return prep;
                }
                case "javascript":
                case "js": {
                    java.nio.file.Path srcDir = java.nio.file.Files.createTempDirectory("judge_js_");
                    prep.workDir = srcDir;
                    java.nio.file.Path script = srcDir.resolve("solution.js");
                    java.nio.file.Files.writeString(script, code, java.nio.charset.StandardCharsets.UTF_8);
                    prep.command = docker
                            ? buildDockerCommand(nodeImage, srcDir, java.util.List.of("node", "/work/solution.js"), false)
                            : java.util.List.of("node", script.toString());
                    return prep;
                }
                case "cpp":
                case "c": {
                    boolean isC = "c".equals(lang);
                    java.nio.file.Path srcDir = java.nio.file.Files.createTempDirectory("judge_c_");
                    prep.workDir = srcDir;
                    String srcName = isC ? "solution.c" : "solution.cpp";
                    boolean isWinLocal = !docker && System.getProperty("os.name").toLowerCase().contains("win");
                    String exeName = "solution" + (isWinLocal ? ".exe" : "");
                    java.nio.file.Files.writeString(srcDir.resolve(srcName), code,
                            java.nio.charset.StandardCharsets.UTF_8);

                    java.util.List<String> innerCompile = isC
                            ? java.util.List.of("gcc", "-o", exeName, "-O2", "-std=c11", srcName)
                            : java.util.List.of("g++", "-o", exeName, "-O2", srcName);
                    ProcessBuilder compilePb = new ProcessBuilder(docker
                            ? buildDockerCommand(gccImage, srcDir, innerCompile, true)
                            : innerCompile);
                    compilePb.directory(srcDir.toFile());
                    compilePb.redirectErrorStream(true);
                    Process compileProcess = compilePb.start();
                    boolean compiled = compileProcess.waitFor(docker ? 30 : 15, java.util.concurrent.TimeUnit.SECONDS);
                    if (!compiled) {
                        compileProcess.destroyForcibly();
                        prep.compileError = (isC ? "C" : "C++") + " 编译超时";
                        return prep;
                    }
                    if (compileProcess.exitValue() != 0) {
                        prep.compileError = decodeProcessOutput(compileProcess.getInputStream().readAllBytes()).trim();
                        return prep;
                    }
                    prep.command = docker
                            ? buildDockerCommand(gccImage, srcDir, java.util.List.of("/work/" + exeName), false)
                            : java.util.List.of(srcDir.resolve(exeName).toString());
                    return prep;
                }
                case "go": {
                    java.nio.file.Path srcDir = java.nio.file.Files.createTempDirectory("judge_go_");
                    prep.workDir = srcDir;
                    boolean isWinLocal = !docker && System.getProperty("os.name").toLowerCase().contains("win");
                    String exeName = "solution" + (isWinLocal ? ".exe" : "");
                    java.nio.file.Files.writeString(srcDir.resolve("main.go"), code,
                            java.nio.charset.StandardCharsets.UTF_8);
                    java.util.List<String> innerCompile = java.util.List.of("go", "build", "-o", exeName, "main.go");
                    ProcessBuilder compilePb = new ProcessBuilder(docker
                            ? buildDockerCommand(goImage, srcDir, innerCompile, true)
                            : innerCompile);
                    compilePb.directory(srcDir.toFile());
                    compilePb.redirectErrorStream(true);
                    Process compileProcess = compilePb.start();
                    boolean compiled = compileProcess.waitFor(30, java.util.concurrent.TimeUnit.SECONDS);
                    if (!compiled) {
                        compileProcess.destroyForcibly();
                        prep.compileError = "Go 编译超时";
                        return prep;
                    }
                    if (compileProcess.exitValue() != 0) {
                        prep.compileError = decodeProcessOutput(compileProcess.getInputStream().readAllBytes()).trim();
                        return prep;
                    }
                    prep.command = docker
                            ? buildDockerCommand(goImage, srcDir, java.util.List.of("/work/" + exeName), false)
                            : java.util.List.of(srcDir.resolve(exeName).toString());
                    return prep;
                }
                default:
                    prep.compileError = "不支持的语言: " + language;
                    return prep;
            }
        } catch (Exception e) {
            log.error("判题准备异常: {}", e.getMessage());
            prep.compileError = e.getMessage() != null ? e.getMessage() : "判题环境准备异常";
            return prep;
        }
    }

    /**
     * 删除临时目录（递归清理）
     */
    private void deleteDir(java.io.File dir) {
        try {
            java.nio.file.Files.walk(dir.toPath())
                    .sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> {
                        try { java.nio.file.Files.delete(path); } catch (Exception ignored) {}
                    });
        } catch (Exception ignored) {}
    }

    private String buildOutput(JudgeResult result) {
        if (result.pass) {
            return "✅ 全部 " + result.totalCount + " 个测试用例通过！\n" +
                   "耗时: " + result.executionTime + "ms";
        }
        return result.message + "\n" +
               result.passedCount + "/" + result.totalCount + " 个测试用例通过\n" +
               "耗时: " + result.executionTime + "ms";
    }

    // ==================== 内部类 ====================

    /** 测试用例 */
    private static class TestCase {
        private String input;
        private String expected;
        private String name;
        public String getInput() { return input; }
        public void setInput(String input) { this.input = input; }
        public String getExpected() { return expected; }
        public void setExpected(String expected) { this.expected = expected; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    /** 判题结果 */
    private static class JudgeResult {
        boolean pass;
        long executionTime;
        String message;
        int passedCount;
        int totalCount;
    }

    /** 单个测试用例结果 */
    private static class JudgeCaseResult {
        int caseNum;
        boolean pass;
        String actualOutput;
        String error;
    }

    /**
     * 根据提交的题目更新关联知识点的用户掌握度
     */
    private void updateKnowledgeMastery(String userId, Question question, boolean passed) {
        String category = question.getCategory();
        String tags = question.getTags();

        if (category == null && tags == null) return;

        List<KnowledgeNode> allNodes = knowledgeNodeMapper.selectList(
                new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"));

        for (KnowledgeNode node : allNodes) {
            boolean matches = false;
            if (category != null && node.getName().equals(category)) {
                matches = true;
            }
            if (!matches && category != null) {
                String nodeName = node.getName();
                if (category.contains(nodeName) || nodeName.contains(category)) {
                    matches = true;
                }
            }
            if (!matches && tags != null) {
                String[] tagArr = tags.split("[,，;；\\s]+");
                for (String tag : tagArr) {
                    String t = tag.trim();
                    if (!t.isEmpty() && (node.getName().equals(t)
                            || node.getName().contains(t) || t.contains(node.getName()))) {
                        matches = true;
                        break;
                    }
                }
            }

            if (!matches) continue;

            QueryWrapper<UserKnowledgeMastery> wrapper = new QueryWrapper<UserKnowledgeMastery>()
                    .eq("user_id", userId)
                    .eq("knowledge_id", node.getId());
            UserKnowledgeMastery mastery = userKnowledgeMasteryMapper.selectOne(wrapper);

            if (mastery == null) {
                mastery = new UserKnowledgeMastery();
                mastery.setUserId(userId);
                mastery.setKnowledgeId(node.getId());
                mastery.setTotalAttempts(1);
                mastery.setCorrectAttempts(passed ? 1 : 0);
                mastery.setMasteryLevel(passed ? 60.0 : 10.0);
                mastery.setLastPracticeTime(LocalDateTime.now());
                userKnowledgeMasteryMapper.insert(mastery);
            } else {
                int total = (mastery.getTotalAttempts() != null ? mastery.getTotalAttempts() : 0) + 1;
                int correct = (mastery.getCorrectAttempts() != null ? mastery.getCorrectAttempts() : 0);
                if (passed) {
                    correct++;
                }
                mastery.setTotalAttempts(total);
                mastery.setCorrectAttempts(correct);
                double newMastery = (double) correct / total * 100;
                double oldLevel = mastery.getMasteryLevel() != null ? mastery.getMasteryLevel() : 0;
                mastery.setMasteryLevel(Math.round((oldLevel + newMastery) / 2 * 100.0) / 100.0);
                mastery.setLastPracticeTime(LocalDateTime.now());
                userKnowledgeMasteryMapper.updateById(mastery);
            }
        }
    }

    @Override
    public SubmissionListResponse listSubmissions(int page, int size, String userId, Long questionId) {
        QueryWrapper<Submission> wrapper = new QueryWrapper<>();
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        if (questionId != null) {
            wrapper.eq("question_id", questionId);
        }
        wrapper.orderByDesc("create_time");

        Page<Submission> pageResult = submissionMapper.selectPage(new Page<>(page, size), wrapper);

        List<SubmissionListResponse.SubmissionDTO> records = pageResult.getRecords().stream().map(s -> {
            SubmissionListResponse.SubmissionDTO dto = new SubmissionListResponse.SubmissionDTO();
            dto.setId(s.getId());
            dto.setQuestionId(s.getQuestionId());
            dto.setCode(s.getCode().length() > 200 ? s.getCode().substring(0, 200) + "..." : s.getCode());
            dto.setLanguage(s.getLanguage());
            dto.setStatus(s.getStatus());
            dto.setScore(s.getScore());
            dto.setOutput(s.getOutput());
            dto.setError(s.getError());
            dto.setExecutionTime(s.getExecutionTime());
            dto.setCreateTime(s.getCreateTime() != null ? s.getCreateTime().format(DTF) : null);
            Question question = questionMapper.selectById(s.getQuestionId());
            dto.setQuestionTitle(question != null ? question.getTitle() : "未知题目");
            return dto;
        }).collect(Collectors.toList());

        SubmissionListResponse response = new SubmissionListResponse();
        response.setTotal(pageResult.getTotal());
        response.setPage(page);
        response.setSize(size);
        response.setRecords(records);
        return response;
    }

    @Override
    public Submission getLatestSubmission(String userId, Long questionId) {
        QueryWrapper<Submission> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("question_id", questionId)
               .orderByDesc("create_time")
               .last("limit 1");
        return submissionMapper.selectOne(wrapper);
    }

    @Override
    public boolean hasPassedSubmission(String userId, Long questionId) {
        if (userId == null || questionId == null) {
            return false;
        }
        QueryWrapper<Submission> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("question_id", questionId)
               .eq("status", "PASS")
               .last("limit 1");
        return submissionMapper.selectCount(wrapper) > 0;
    }
}
