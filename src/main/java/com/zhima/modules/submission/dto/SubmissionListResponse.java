package com.zhima.modules.submission.dto;

import lombok.Data;
import java.util.List;

@Data
public class SubmissionListResponse {
    private long total;
    private int page;
    private int size;
    private List<SubmissionDTO> records;

    @Data
    public static class SubmissionDTO {
        private Long id;
        private Long questionId;
        private String questionTitle;
        private String code;
        private String language;
        private String status;
        private Integer score;
        private String output;
        private String error;
        private Long executionTime;
        private String createTime;
    }
}
