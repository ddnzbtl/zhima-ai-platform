package com.zhima.modules.learningpath.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.learningpath.dto.LearningPathResponse;
import com.zhima.modules.learningpath.service.LearningPathService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/learning-path")
@RequiredArgsConstructor
public class LearningPathController {

    private final LearningPathService learningPathService;

    @GetMapping("/recommend")
    public ApiResponse<LearningPathResponse> recommendLearningPath(HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            LearningPathResponse response = learningPathService.recommendLearningPath(String.valueOf(userId));
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("推荐学习路径失败", e);
            return ApiResponse.fail("推荐学习路径失败: " + e.getMessage());
        }
    }
}
