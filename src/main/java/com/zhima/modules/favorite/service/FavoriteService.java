package com.zhima.modules.favorite.service;

import com.zhima.modules.favorite.dto.FavoriteListResponse;

public interface FavoriteService {

    /**
     * 添加收藏/错题
     */
    void addFavorite(String userId, Long questionId, String type, String notes);

    /**
     * 移除收藏/错题
     */
    void removeFavorite(String userId, Long questionId, String type);

    /**
     * 获取收藏列表
     */
    FavoriteListResponse listFavorites(String userId, String type);

    /**
     * 检查是否已收藏
     */
    boolean isFavorited(String userId, Long questionId, String type);
}
