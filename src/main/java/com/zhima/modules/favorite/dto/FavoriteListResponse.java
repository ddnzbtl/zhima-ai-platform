package com.zhima.modules.favorite.dto;

import lombok.Data;
import java.util.List;

@Data
public class FavoriteListResponse {
    private long total;
    private List<FavoriteDTO> records;

    @Data
    public static class FavoriteDTO {
        private Long id;
        private Long questionId;
        private String questionTitle;
        private String difficulty;
        private String category;
        private String type;
        private String notes;
        private String createTime;
    }
}
