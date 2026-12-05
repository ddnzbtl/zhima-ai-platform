package com.zhima.modules.favorite.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.favorite.dto.FavoriteListResponse;
import com.zhima.modules.favorite.service.FavoriteService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    /**
     * 添加收藏/错题
     */
    @PostMapping("/add")
    public ApiResponse<?> add(@RequestBody Map<String, Object> body, HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");

            Long questionId = Long.valueOf(body.get("questionId").toString());
            String type = (String) body.get("type");
            String notes = (String) body.getOrDefault("notes", "");

            favoriteService.addFavorite(String.valueOf(userId), questionId, type, notes);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("添加收藏失败", e);
            return ApiResponse.fail("操作失败: " + e.getMessage());
        }
    }

    /**
     * 移除收藏/错题
     */
    @DeleteMapping("/remove")
    public ApiResponse<?> remove(@RequestParam Long questionId,
                                  @RequestParam String type,
                                  HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");

            favoriteService.removeFavorite(String.valueOf(userId), questionId, type);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("移除收藏失败", e);
            return ApiResponse.fail("操作失败: " + e.getMessage());
        }
    }

    /**
     * 获取收藏/错题列表
     */
    @GetMapping("/list")
    public ApiResponse<FavoriteListResponse> list(@RequestParam(required = false) String type,
                                                   HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");

            FavoriteListResponse result = favoriteService.listFavorites(String.valueOf(userId), type);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取收藏列表失败", e);
            return ApiResponse.fail("获取列表失败: " + e.getMessage());
        }
    }

    /**
     * 检查是否已收藏
     */
    @GetMapping("/check")
    public ApiResponse<Boolean> check(@RequestParam Long questionId,
                                       @RequestParam String type,
                                       HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");

            boolean favorited = favoriteService.isFavorited(String.valueOf(userId), questionId, type);
            return ApiResponse.success(favorited);
        } catch (Exception e) {
            log.error("检查收藏状态失败", e);
            return ApiResponse.fail("检查失败: " + e.getMessage());
        }
    }
}
