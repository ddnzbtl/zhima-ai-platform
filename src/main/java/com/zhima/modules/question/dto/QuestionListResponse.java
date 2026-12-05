package com.zhima.modules.question.dto;

import lombok.Data;
import java.util.List;

@Data
public class QuestionListResponse {
    private long total;
    private int page;
    private int size;
    private List<QuestionDTO> records;

    @Data
    public static class QuestionDTO {
        private Long id;
        private String title;
        private String description;
        private String difficulty;
        private String difficultyCn;
        private String category;
        private String tags;
        private String language;
        private String problemType;
        private String templateCode;
        private Integer acceptCount;
        private Integer submitCount;
        /** 通过率百分比 */
        private Double passRate;
        private String createTime;
    }
}
