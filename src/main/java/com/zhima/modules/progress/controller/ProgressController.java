package com.zhima.modules.progress.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.progress.dto.ProgressStatsResponse;
import com.zhima.modules.progress.service.ProgressService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;

    /**
     * 获取学习进度统计（含雷达图数据、最近趋势）
     */
    @GetMapping("/stats")
    public ApiResponse<ProgressStatsResponse> getStats(HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");

            ProgressStatsResponse stats = progressService.getProgressStats(String.valueOf(userId));
            return ApiResponse.success(stats);
        } catch (Exception e) {
            log.error("获取学习进度失败", e);
            return ApiResponse.fail("获取学习进度失败: " + e.getMessage());
        }
    }

    /**
     * 手动更新学习进度
     */
    @PostMapping("/update")
    public ApiResponse<?> updateProgress(@RequestParam String category,
                                          @RequestParam boolean passed,
                                          HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");

            progressService.updateProgress(String.valueOf(userId), category, passed);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("更新学习进度失败", e);
            return ApiResponse.fail("更新失败: " + e.getMessage());
        }
    }
}
