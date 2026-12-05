package com.zhima.modules.knowledge.dto;

import lombok.Data;

import java.util.List;

/**
 * 薄弱点分析响应
 */
@Data
public class WeaknessAnalysisResponse {
    /** 总体掌握度 */
    private double overallMastery;
    /** 薄弱知识点列表（按薄弱程度排序） */
    private List<WeaknessItem> weaknesses;
    /** 建议优先学习的知识点 */
    private List<String> recommendedFocus;
    /** 知识盲区（从未练习过的知识点） */
    private List<String> blindSpots;

    @Data
    public static class WeaknessItem {
        private Long knowledgeId;
        private String knowledgeName;
        private String category;
        private double masteryLevel;
        /** 薄弱程度 0-100，越高越薄弱 */
        private double weaknessScore;
        private int totalAttempts;
        private int correctAttempts;
        /** 建议的补救措施 */
        private String suggestion;
        /** 关联的题目ID列表 */
        private List<Long> questionIds;
    }
}
