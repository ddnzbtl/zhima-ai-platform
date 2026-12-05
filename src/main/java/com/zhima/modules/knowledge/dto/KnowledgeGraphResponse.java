package com.zhima.modules.knowledge.dto;

import lombok.Data;

import java.util.List;

/**
 * 知识图谱完整响应（节点+关系）
 */
@Data
public class KnowledgeGraphResponse {
    private List<GraphNode> nodes;
    private List<GraphRelation> relations;

    @Data
    public static class GraphNode {
        private Long id;
        private String name;
        private String description;
        private String category;
        private Integer difficulty;
        private String icon;
        /** 用户对该知识点的掌握度（0-100），未学习过则为null */
        private Double mastery;
        /** 关联的题目ID列表 */
        private List<Long> questionIds;
    }

    @Data
    public static class GraphRelation {
        private Long sourceId;
        private Long targetId;
        private String relationType;
        private String description;
    }
}
