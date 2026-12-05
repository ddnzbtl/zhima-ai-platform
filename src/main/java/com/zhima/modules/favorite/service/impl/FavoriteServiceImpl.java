package com.zhima.modules.favorite.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhima.modules.favorite.dto.FavoriteListResponse;
import com.zhima.modules.favorite.entity.Favorite;
import com.zhima.modules.favorite.mapper.FavoriteMapper;
import com.zhima.modules.favorite.service.FavoriteService;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final QuestionMapper questionMapper;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    @Transactional
    public void addFavorite(String userId, Long questionId, String type, String notes) {
        // 检查是否已存在
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("question_id", questionId)
                .eq("type", type);
        if (favoriteMapper.selectCount(wrapper) > 0) {
            return; // 已存在，不重复添加
        }

        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setQuestionId(questionId);
        favorite.setType(type);
        favorite.setNotes(notes);
        favoriteMapper.insert(favorite);
    }

    @Override
    @Transactional
    public void removeFavorite(String userId, Long questionId, String type) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("question_id", questionId)
                .eq("type", type);
        favoriteMapper.delete(wrapper);
    }

    @Override
    public FavoriteListResponse listFavorites(String userId, String type) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        if (type != null && !type.isEmpty()) {
            wrapper.eq("type", type);
        }
        wrapper.orderByDesc("create_time");

        List<Favorite> favorites = favoriteMapper.selectList(wrapper);

        List<FavoriteListResponse.FavoriteDTO> records = favorites.stream().map(f -> {
            FavoriteListResponse.FavoriteDTO dto = new FavoriteListResponse.FavoriteDTO();
            dto.setId(f.getId());
            dto.setQuestionId(f.getQuestionId());
            dto.setType(f.getType());
            dto.setNotes(f.getNotes());
            dto.setCreateTime(f.getCreateTime() != null ? f.getCreateTime().format(DTF) : null);

            Question question = questionMapper.selectById(f.getQuestionId());
            if (question != null) {
                dto.setQuestionTitle(question.getTitle());
                dto.setDifficulty(question.getDifficulty());
                dto.setCategory(question.getCategory());
            }
            return dto;
        }).collect(Collectors.toList());

        FavoriteListResponse response = new FavoriteListResponse();
        response.setTotal(records.size());
        response.setRecords(records);
        return response;
    }

    @Override
    public boolean isFavorited(String userId, Long questionId, String type) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("question_id", questionId)
                .eq("type", type);
        return favoriteMapper.selectCount(wrapper) > 0;
    }
}
