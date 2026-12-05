package com.zhima.modules.community.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.community.dto.*;
import com.zhima.modules.community.entity.CommunityPost;
import com.zhima.modules.community.mapper.CommunityPostMapper;
import com.zhima.modules.community.service.CommunityService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/community")
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService communityService;
    private final CommunityPostMapper postMapper;

    /**
     * 获取帖子列表
     */
    @GetMapping("/posts")
    public ApiResponse<Map<String, Object>> getPostList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            HttpServletRequest request) {

        try {
            Integer userId = (Integer) request.getAttribute("userId");
            List<PostListResponse> posts = communityService.getPostList(keyword, tag, page, size, userId);
            int total = communityService.getTotalCount(keyword, tag);

            Map<String, Object> result = new HashMap<>();
            result.put("posts", posts);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("获取帖子列表失败", e);
            return ApiResponse.fail("获取帖子列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取帖子详情
     */
    @GetMapping("/post/{id}")
    public ApiResponse<PostDetailResponse> getPostDetail(
            @PathVariable Long id,
            HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            PostDetailResponse detail = communityService.getPostDetail(id, userId);
            if (detail == null) {
                return ApiResponse.fail("帖子不存在");
            }
            return ApiResponse.success(detail);
        } catch (Exception e) {
            log.error("获取帖子详情失败", e);
            return ApiResponse.fail("获取帖子详情失败: " + e.getMessage());
        }
    }

    /**
     * 创建帖子
     */
    @PostMapping("/post")
    public ApiResponse<Map<String, Long>> createPost(
            @RequestBody CreatePostRequest request,
            HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            String username = (String) httpRequest.getAttribute("username");
            if (username == null) username = "用户" + userId;

            if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
                return ApiResponse.fail("帖子标题不能为空");
            }

            Long postId = communityService.createPost(request, userId, username);
            Map<String, Long> data = new HashMap<>();
            data.put("postId", postId);
            return ApiResponse.success(data);
        } catch (Exception e) {
            log.error("创建帖子失败", e);
            return ApiResponse.fail("创建帖子失败: " + e.getMessage());
        }
    }

    /**
     * 回复帖子
     */
    @PostMapping("/reply")
    public ApiResponse<Map<String, Long>> replyPost(
            @RequestBody CreateReplyRequest request,
            HttpServletRequest httpRequest) {
        try {
            Integer userId = (Integer) httpRequest.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            String username = (String) httpRequest.getAttribute("username");
            if (username == null) username = "用户" + userId;

            if (request.getContent() == null || request.getContent().trim().isEmpty()) {
                return ApiResponse.fail("回复内容不能为空");
            }

            Long replyId = communityService.replyPost(request, userId, username);
            Map<String, Long> data = new HashMap<>();
            data.put("replyId", replyId);
            return ApiResponse.success(data);
        } catch (Exception e) {
            log.error("回复帖子失败", e);
            return ApiResponse.fail("回复帖子失败: " + e.getMessage());
        }
    }

    /**
     * 删除帖子
     */
    @DeleteMapping("/post/{id}")
    public ApiResponse<Void> deletePost(
            @PathVariable Long id,
            HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            boolean success = communityService.deletePost(id, userId);
            return success ? ApiResponse.success(null) : ApiResponse.fail("删除失败，只有本人可删除");
        } catch (Exception e) {
            log.error("删除帖子失败", e);
            return ApiResponse.fail("删除帖子失败: " + e.getMessage());
        }
    }

    /**
     * 删除回复
     */
    @DeleteMapping("/reply/{id}")
    public ApiResponse<Void> deleteReply(
            @PathVariable Long id,
            HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            boolean success = communityService.deleteReply(id, userId);
            return success ? ApiResponse.success(null) : ApiResponse.fail("删除失败，只有本人可删除");
        } catch (Exception e) {
            log.error("删除回复失败", e);
            return ApiResponse.fail("删除回复失败: " + e.getMessage());
        }
    }

    /**
     * 切换点赞
     */
    @PostMapping("/post/{postId}/like")
    public ApiResponse<Map<String, Object>> toggleLike(
            @PathVariable Long postId,
            HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");
            Map<String, Object> result = communityService.toggleLike(postId, userId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("点赞失败", e);
            return ApiResponse.fail("点赞失败: " + e.getMessage());
        }
    }

    /**
     * 编辑帖子
     */
    @PutMapping("/post/{id}")
    public ApiResponse<Void> editPost(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");
            boolean success = communityService.editPost(id, body.get("title"), body.get("content"), userId);
            return success ? ApiResponse.success(null) : ApiResponse.fail("编辑失败，只有本人可编辑");
        } catch (Exception e) {
            log.error("编辑帖子失败", e);
            return ApiResponse.fail("编辑帖子失败: " + e.getMessage());
        }
    }

    /**
     * 编辑回复
     */
    @PutMapping("/reply/{id}")
    public ApiResponse<Void> editReply(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) return ApiResponse.fail("用户未登录");
            boolean success = communityService.editReply(id, body.get("content"), userId);
            return success ? ApiResponse.success(null) : ApiResponse.fail("编辑失败，只有本人可编辑");
        } catch (Exception e) {
            log.error("编辑回复失败", e);
            return ApiResponse.fail("编辑回复失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有标签（去重统计）
     */
    @GetMapping("/tags")
    public ApiResponse<List<String>> getAllTags() {
        try {
            List<CommunityPost> posts = postMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<CommunityPost>()
                            .eq("is_deleted", 0)
                            .isNotNull("tags")
                            .ne("tags", ""));
            List<String> tags = posts.stream()
                    .map(CommunityPost::getTags)
                    .filter(t -> t != null && !t.isEmpty())
                    .flatMap(t -> java.util.Arrays.stream(t.split(",")))
                    .map(String::trim)
                    .distinct()
                    .sorted()
                    .collect(java.util.stream.Collectors.toList());
            return ApiResponse.success(tags);
        } catch (Exception e) {
            log.error("获取标签列表失败", e);
            return ApiResponse.fail("获取标签列表失败: " + e.getMessage());
        }
    }
}
