package com.zhima.modules.learningpath.dto;

import lombok.Data;

import java.util.List;

@Data
public class LearningPathResponse {
    /** 总体掌握度 */
    private double overallMastery;
    /** 路径步骤列表 */
    private List<PathStep> pathSteps;
    /** 知识点总数 */
    private int totalNodes;
    /** 已掌握数 */
    private int masteredNodes;
    /** AI 个性化学习建议 */
    private String aiSuggestion;
    /** 推荐下一步学习内容 */
    private String recommendedNextNode;
    /** 已完成阶段数 */
    private int completedStages;
    /** 总阶段数 */
    private int totalStages;

    @Data
    public static class PathStep {
        private int stepOrder;
        private String stageName;
        private String description;
        private List<PathNode> nodes;
        private boolean currentStage;
        private int completedCount;
        private int totalCount;
    }

    @Data
    public static class PathNode {
        private Long knowledgeId;
        private String knowledgeName;
        private String icon;
        private int difficulty;
        private double masteryLevel;
        private List<Long> questionIds;
        private String status; // LOCKED/AVAILABLE/IN_PROGRESS/COMPLETED
    }
}
