package com.zhima.modules.question.controller;

import com.zhima.common.ApiResponse;
import com.zhima.common.JwtUtil;
import com.zhima.modules.question.dto.QuestionListResponse;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.service.QuestionService;
import com.zhima.modules.submission.service.SubmissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/question")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;
    private final SubmissionService submissionService;
    private final JwtUtil jwtUtil;

    /**
     * 分页获取题目列表
     */
    @GetMapping("/list")
    public ApiResponse<QuestionListResponse> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String difficultyCn,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String problemType,
            @RequestParam(required = false) String keyword) {
        try {
            QuestionListResponse result = questionService.listQuestions(page, size, difficulty, difficultyCn, category, problemType, keyword);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取题目列表失败", e);
            return ApiResponse.fail("获取题目列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取题目详情（含参考答案，仅供已收藏/做错的用户查看）
     */
    @GetMapping("/{id}")
    public ApiResponse<Question> detail(@PathVariable Long id,
                                        @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return getQuestionDetail(id, false, authHeader);
    }

    /**
     * 获取题目详情（含参考答案）
     * 仅教师/管理员，或已通过该题的用户可查看
     */
    @GetMapping("/{id}/answer")
    public ApiResponse<Question> detailWithAnswer(@PathVariable Long id, HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (!isAdminRequest(authHeader)) {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail(401, "请先登录");
            }
            if (!submissionService.hasPassedSubmission(String.valueOf(userId), id)) {
                return ApiResponse.fail(403, "请先通过该题目后再查看参考答案");
            }
        }
        return getQuestionDetail(id, true, authHeader);
    }

    /**
     * 通用：获取题目详情
     */
    private ApiResponse<Question> getQuestionDetail(Long id, boolean withAnswer, String authHeader) {
        try {
            Question question = questionService.getQuestionDetail(id);
            if (question == null) {
                return ApiResponse.fail("题目不存在");
            }
            // 如果是学生角色，隐藏参考答案与题解，仅保留最多 2 条示例测试用例与解题提示
            boolean isAdmin = authHeader != null && isAdminRequest(authHeader);
            if (!withAnswer && !isAdmin) {
                question.setAnswerCode(null);
                question.setExplanation(null);
                question.setTestCases(extractSampleTestCases(question.getTestCases(), 2));
            }
            return ApiResponse.success(question);
        } catch (Exception e) {
            log.error("获取题目详情失败", e);
            return ApiResponse.fail("获取题目详情失败: " + e.getMessage());
        }
    }

    /**
     * 截取前 N 条示例测试用例返回给学生端展示（隐藏其余评测用例）
     */
    private String extractSampleTestCases(String rawTestCases, int limit) {
        if (rawTestCases == null || rawTestCases.isBlank()) {
            return rawTestCases;
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(rawTestCases);
            if (node.isArray() && node.size() > limit) {
                com.fasterxml.jackson.databind.node.ArrayNode sample = mapper.createArrayNode();
                for (int i = 0; i < limit; i++) {
                    sample.add(node.get(i));
                }
                return mapper.writeValueAsString(sample);
            }
        } catch (Exception ignored) {
            // 非标准 JSON 时原样返回
        }
        return rawTestCases;
    }

    /**
     * 根据语言获取代码模板
     */
    @GetMapping("/{id}/template")
    public ApiResponse<java.util.Map<String, String>> getTemplate(@PathVariable Long id,
                                                                   @RequestParam String language) {
        try {
            String templateCode = questionService.getTemplateByLanguage(id, language);
            java.util.Map<String, String> result = new java.util.HashMap<>();
            result.put("templateCode", templateCode);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取代码模板失败", e);
            return ApiResponse.fail("获取代码模板失败: " + e.getMessage());
        }
    }

    // ==================== Admin endpoints (only for TEACHER/ADMIN) ====================

    /**
     * 添加题目（仅教师/管理员）
     */
    @PostMapping("/admin/add")
    public ApiResponse<?> addQuestion(@RequestBody Question question,
                                       @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (!isAdminRequest(authHeader)) {
                return ApiResponse.fail("权限不足，仅教师/管理员可操作");
            }
            questionService.addQuestion(question);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("添加题目失败", e);
            return ApiResponse.fail("添加题目失败: " + e.getMessage());
        }
    }

    /**
     * 更新题目（仅教师/管理员）
     */
    @PutMapping("/admin/update")
    public ApiResponse<?> updateQuestion(@RequestBody Question question,
                                          @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (!isAdminRequest(authHeader)) {
                return ApiResponse.fail("权限不足，仅教师/管理员可操作");
            }
            questionService.updateQuestion(question);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("更新题目失败", e);
            return ApiResponse.fail("更新题目失败: " + e.getMessage());
        }
    }

    /**
     * 删除题目（仅教师/管理员）
     */
    @DeleteMapping("/admin/delete/{id}")
    public ApiResponse<?> deleteQuestion(@PathVariable Long id,
                                          @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (!isAdminRequest(authHeader)) {
                return ApiResponse.fail("权限不足，仅教师/管理员可操作");
            }
            questionService.deleteQuestion(id);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("删除题目失败", e);
            return ApiResponse.fail("删除题目失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有分类列表（用于筛选）
     */
    @GetMapping("/categories")
    public ApiResponse<java.util.List<String>> categories() {
        try {
            java.util.List<String> result = questionService.listCategories();
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取分类列表失败", e);
            return ApiResponse.fail("获取分类列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有题目类型列表
     */
    @GetMapping("/problem-types")
    public ApiResponse<java.util.List<String>> problemTypes() {
        try {
            java.util.List<String> result = questionService.listProblemTypes();
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取题目类型列表失败", e);
            return ApiResponse.fail("获取题目类型列表失败: " + e.getMessage());
        }
    }

    /**
     * 检查是否为管理员请求（TEACHER 或 ADMIN 角色）
     * 使用 JwtUtil 解析 Token 中的 role 字段
     */
    private boolean isAdminRequest(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        try {
            String jwt = authHeader.substring(7);
            String role = jwtUtil.getRoleFromToken(jwt);
            return "TEACHER".equals(role) || "ADMIN".equals(role);
        } catch (Exception e) {
            log.warn("解析Token角色失败", e);
            return false;
        }
    }
}
