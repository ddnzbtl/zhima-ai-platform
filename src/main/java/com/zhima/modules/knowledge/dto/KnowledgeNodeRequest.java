package com.zhima.modules.knowledge.dto;

import lombok.Data;

/**
 * 知识点节点创建/更新请求
 */
@Data
public class KnowledgeNodeRequest {
    /** 节点ID（更新时必填） */
    private Long id;
    /** 节点名称 */
    private String name;
    /** 节点描述 */
    private String description;
    /** 分类 (basic/structure/algorithm/sort/search/advanced/string/oop) */
    private String category;
    /** 难度等级 1-5 */
    private Integer difficulty;
    /** 图标Emoji */
    private String icon;
    /** 排序序号 */
    private Integer sortOrder;
}
