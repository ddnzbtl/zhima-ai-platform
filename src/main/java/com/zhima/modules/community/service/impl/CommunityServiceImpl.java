package com.zhima.modules.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.community.dto.*;
import com.zhima.modules.community.entity.CommunityLike;
import com.zhima.modules.community.entity.CommunityPost;
import com.zhima.modules.community.entity.CommunityReply;
import com.zhima.modules.community.mapper.CommunityLikeMapper;
import com.zhima.modules.community.mapper.CommunityPostMapper;
import com.zhima.modules.community.mapper.CommunityReplyMapper;
import com.zhima.modules.community.service.CommunityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommunityServiceImpl implements CommunityService {

    private final CommunityPostMapper postMapper;
    private final CommunityReplyMapper replyMapper;
    private final CommunityLikeMapper likeMapper;

    @Override
    public List<PostListResponse> getPostList(String keyword, String tag, int page, int size, Integer currentUserId) {
        QueryWrapper<CommunityPost> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);

        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("title", keyword.trim())
                    .or().like("content", keyword.trim()));
        }
        if (tag != null && !tag.trim().isEmpty()) {
            wrapper.like("tags", tag.trim());
        }

        wrapper.orderByDesc("is_pinned").orderByDesc("create_time");

        IPage<CommunityPost> postPage = postMapper.selectPage(new Page<>(page, size), wrapper);

        return postPage.getRecords().stream().map(p -> {
            PostListResponse r = new PostListResponse();
            r.setId(p.getId());
            r.setTitle(p.getTitle());
            r.setUsername(p.getUsername());
            r.setTags(p.getTags());
            r.setViewCount(p.getViewCount());
            r.setReplyCount(p.getReplyCount());
            r.setCreateTime(p.getCreateTime());
            r.setIsPinned(p.getIsPinned());
            r.setLiked(isPostLiked(p.getId(), currentUserId));
            r.setLikeCount(getPostLikeCount(p.getId()));
            return r;
        }).collect(Collectors.toList());
    }

    @Override
    public PostDetailResponse getPostDetail(Long postId, Integer currentUserId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || post.getIsDeleted() == 1) {
            return null;
        }

        // 增加浏览量
        post.setViewCount(post.getViewCount() != null ? post.getViewCount() + 1 : 1);
        postMapper.updateById(post);

        // 获取所有回复
        List<CommunityReply> allReplies = replyMapper.selectList(
                new QueryWrapper<CommunityReply>()
                        .eq("post_id", postId)
                        .eq("is_deleted", 0)
                        .orderByAsc("create_time"));

        // 构建嵌套回复结构
        Map<Long, PostDetailResponse.ReplyItem> replyMap = new HashMap<>();
        List<PostDetailResponse.ReplyItem> topReplies = new ArrayList<>();

        for (CommunityReply reply : allReplies) {
            PostDetailResponse.ReplyItem item = new PostDetailResponse.ReplyItem();
            item.setId(reply.getId());
            item.setUserId(reply.getUserId());
            item.setUsername(reply.getUsername());
            item.setContent(reply.getContent());
            item.setParentId(reply.getParentId());
            item.setCreateTime(reply.getCreateTime());
            item.setChildren(new ArrayList<>());
            replyMap.put(reply.getId(), item);
        }

        for (CommunityReply reply : allReplies) {
            PostDetailResponse.ReplyItem item = replyMap.get(reply.getId());
            if (reply.getParentId() != null && replyMap.containsKey(reply.getParentId())) {
                replyMap.get(reply.getParentId()).getChildren().add(item);
            } else {
                topReplies.add(item);
            }
        }

        PostDetailResponse response = new PostDetailResponse();
        response.setId(post.getId());
        response.setTitle(post.getTitle());
        response.setContent(post.getContent());
        response.setUserId(post.getUserId());
        response.setUsername(post.getUsername());
        response.setTags(post.getTags());
        response.setViewCount(post.getViewCount());
        response.setReplyCount(post.getReplyCount());
        response.setCreateTime(post.getCreateTime());
        response.setUpdateTime(post.getUpdateTime());
        response.setIsPinned(post.getIsPinned());
        response.setLiked(isPostLiked(postId, currentUserId));
        response.setLikeCount(getPostLikeCount(postId));
        response.setReplies(topReplies);

        return response;
    }

    @Override
    @Transactional
    public Long createPost(CreatePostRequest request, Integer userId, String username) {
        CommunityPost post = new CommunityPost();
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setTags(request.getTags());
        post.setUserId(userId);
        post.setUsername(username);
        post.setViewCount(0);
        post.setReplyCount(0);
        post.setIsPinned(0);
        postMapper.insert(post);
        return post.getId();
    }

    @Override
    @Transactional
    public Long replyPost(CreateReplyRequest request, Integer userId, String username) {
        CommunityReply reply = new CommunityReply();
        reply.setPostId(request.getPostId());
        reply.setUserId(userId);
        reply.setUsername(username);
        reply.setContent(request.getContent());
        reply.setParentId(request.getParentId());
        replyMapper.insert(reply);

        // 更新帖子回复数
        CommunityPost post = postMapper.selectById(request.getPostId());
        if (post != null) {
            post.setReplyCount(post.getReplyCount() != null ? post.getReplyCount() + 1 : 1);
            postMapper.updateById(post);
        }

        return reply.getId();
    }

    @Override
    @Transactional
    public boolean deletePost(Long postId, Integer userId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || !post.getUserId().equals(userId)) {
            return false;
        }
        // 逻辑删除帖子和其所有回复
        postMapper.deleteById(postId);
        replyMapper.delete(new QueryWrapper<CommunityReply>().eq("post_id", postId));
        return true;
    }

    @Override
    @Transactional
    public boolean deleteReply(Long replyId, Integer userId) {
        CommunityReply reply = replyMapper.selectById(replyId);
        if (reply == null || !reply.getUserId().equals(userId)) {
            return false;
        }
        replyMapper.deleteById(replyId);

        // 更新帖子回复数
        CommunityPost post = postMapper.selectById(reply.getPostId());
        if (post != null && post.getReplyCount() != null && post.getReplyCount() > 0) {
            post.setReplyCount(post.getReplyCount() - 1);
            postMapper.updateById(post);
        }
        return true;
    }

    @Override
    public int getTotalCount(String keyword, String tag) {
        QueryWrapper<CommunityPost> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("title", keyword.trim())
                    .or().like("content", keyword.trim()));
        }
        if (tag != null && !tag.trim().isEmpty()) {
            wrapper.like("tags", tag.trim());
        }
        return Math.toIntExact(postMapper.selectCount(wrapper));
    }

    @Override
    @Transactional
    public Map<String, Object> toggleLike(Long postId, Integer userId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        QueryWrapper<CommunityLike> qw = new QueryWrapper<>();
        qw.eq("post_id", postId).eq("user_id", userId);
        CommunityLike existing = likeMapper.selectOne(qw);
        boolean liked;
        if (existing != null) {
            likeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            CommunityLike like = new CommunityLike();
            like.setPostId(postId);
            like.setUserId(userId);
            likeMapper.insert(like);
            liked = true;
        }
        int count = getPostLikeCount(postId);
        Map<String, Object> result = new HashMap<>();
        result.put("liked", liked);
        result.put("likeCount", count);
        return result;
    }

    @Override
    @Transactional
    public boolean editPost(Long postId, String title, String content, Integer userId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || !post.getUserId().equals(userId)) return false;
        if (title != null) post.setTitle(title);
        if (content != null) post.setContent(content);
        postMapper.updateById(post);
        return true;
    }

    @Override
    @Transactional
    public boolean editReply(Long replyId, String content, Integer userId) {
        CommunityReply reply = replyMapper.selectById(replyId);
        if (reply == null || !reply.getUserId().equals(userId)) return false;
        if (content != null) reply.setContent(content);
        replyMapper.updateById(reply);
        return true;
    }

    /** 检查当前用户是否点赞了帖子 */
    private boolean isPostLiked(Long postId, Integer userId) {
        if (userId == null) return false;
        return likeMapper.selectCount(new QueryWrapper<CommunityLike>()
                .eq("post_id", postId).eq("user_id", userId)) > 0;
    }

    /** 获取帖子点赞数 */
    private int getPostLikeCount(Long postId) {
        return Math.toIntExact(likeMapper.selectCount(
                new QueryWrapper<CommunityLike>().eq("post_id", postId)));
    }
}
