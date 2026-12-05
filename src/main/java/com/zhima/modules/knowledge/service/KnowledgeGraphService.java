package com.zhima.modules.knowledge.service;

import com.zhima.modules.knowledge.dto.KnowledgeGraphResponse;
import com.zhima.modules.knowledge.dto.KnowledgeNodeRequest;
import com.zhima.modules.knowledge.dto.KnowledgeRelationRequest;
import com.zhima.modules.knowledge.dto.NodeQuestionsResponse;
import com.zhima.modules.knowledge.dto.WeaknessAnalysisResponse;
import com.zhima.modules.knowledge.entity.KnowledgeNode;
import com.zhima.modules.knowledge.entity.KnowledgeRelation;

import java.util.List;
import java.util.Map;

public interface KnowledgeGraphService {

    /**
     * 获取完整知识图谱（含用户掌握度）
     */
    KnowledgeGraphResponse getKnowledgeGraph(String userId);

    /**
     * 分析用户薄弱知识点
     */
    WeaknessAnalysisResponse analyzeWeaknesses(String userId);

    /**
     * 获取知识点关联的题目列表
     */
    NodeQuestionsResponse getNodeQuestions(Long nodeId);

    // ==================== 节点管理 ====================

    /**
     * 获取所有知识点节点列表
     */
    List<KnowledgeNode> getAllNodes();

    /**
     * 创建知识点节点
     */
    KnowledgeNode createNode(KnowledgeNodeRequest request);

    /**
     * 更新知识点节点
     */
    KnowledgeNode updateNode(KnowledgeNodeRequest request);

    /**
     * 删除知识点节点
     */
    void deleteNode(Long nodeId);

    // ==================== 关系管理 ====================

    /**
     * 获取所有知识点关系列表
     */
    List<KnowledgeRelation> getAllRelations();

    /**
     * 创建知识点关系
     */
    KnowledgeRelation createRelation(KnowledgeRelationRequest request);

    /**
     * 更新知识点关系
     */
    KnowledgeRelation updateRelation(KnowledgeRelationRequest request);

    /**
     * 删除知识点关系
     */
    void deleteRelation(Long relationId);

    // ==================== 动态增强功能 ====================

    /**
     * 搜索知识点节点（按名称/描述/分类）
     */
    List<KnowledgeNode> searchNodes(String keyword);

    /**
     * 获取节点的所有关联关系
     */
    List<KnowledgeRelation> getNodeRelations(Long nodeId);

    /**
     * 在两个知识点之间查找最短路径（BFS）
     */
    List<Long> findPath(Long sourceId, Long targetId);

    /**
     * 获取与指定节点相关联的节点（含关系类型）
     */
    Map<String, Object> getRelatedNodes(Long nodeId);
}
