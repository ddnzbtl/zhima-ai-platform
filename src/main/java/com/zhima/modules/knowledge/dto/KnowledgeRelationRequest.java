package com.zhima.modules.knowledge.dto;

import lombok.Data;

/**
 * 知识点关系创建/更新请求
 */
@Data
public class KnowledgeRelationRequest {
    /** 关系ID（更新时必填） */
    private Long id;
    /** 源知识点ID */
    private Long sourceId;
    /** 目标知识点ID */
    private Long targetId;
    /** 关系类型: PREREQUISITE-前置依赖/PARENT-父子关系/RELATED-关联 */
    private String relationType;
    /** 关系描述 */
    private String description;
}
