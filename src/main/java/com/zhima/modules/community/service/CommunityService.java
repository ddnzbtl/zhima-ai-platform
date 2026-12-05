package com.zhima.modules.community.service;

import com.zhima.modules.community.dto.*;

import java.util.List;
import java.util.Map;

public interface CommunityService {
    List<PostListResponse> getPostList(String keyword, String tag, int page, int size, Integer currentUserId);
    PostDetailResponse getPostDetail(Long postId, Integer currentUserId);
    Long createPost(CreatePostRequest request, Integer userId, String username);
    Long replyPost(CreateReplyRequest request, Integer userId, String username);
    boolean deletePost(Long postId, Integer userId);
    boolean deleteReply(Long replyId, Integer userId);
    int getTotalCount(String keyword, String tag);

    /** 切换点赞状态 */
    Map<String, Object> toggleLike(Long postId, Integer userId);
    /** 编辑帖子 */
    boolean editPost(Long postId, String title, String content, Integer userId);
    /** 编辑回复 */
    boolean editReply(Long replyId, String content, Integer userId);
}
