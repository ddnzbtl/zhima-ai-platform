package com.zhima.modules.knowledge.dto;

import lombok.Data;

import java.util.List;

/**
 * 知识点关联题目列表响应
 */
@Data
public class NodeQuestionsResponse {
    private Long knowledgeId;
    private String knowledgeName;
    private List<QuestionBrief> questions;

    @Data
    public static class QuestionBrief {
        private Long id;
        private String title;
        private String difficulty;
        private String category;
    }
}
