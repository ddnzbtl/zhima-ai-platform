package com.zhima.modules.knowledge.controller;

import com.zhima.common.ApiResponse;
import com.zhima.modules.knowledge.dto.KnowledgeGraphResponse;
import com.zhima.modules.knowledge.dto.KnowledgeNodeRequest;
import com.zhima.modules.knowledge.dto.KnowledgeRelationRequest;
import com.zhima.modules.knowledge.dto.NodeQuestionsResponse;
import com.zhima.modules.knowledge.dto.WeaknessAnalysisResponse;
import com.zhima.modules.knowledge.entity.KnowledgeNode;
import com.zhima.modules.knowledge.entity.KnowledgeRelation;
import com.zhima.modules.knowledge.service.KnowledgeGraphService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeGraphController {

    private final KnowledgeGraphService knowledgeGraphService;

    /**
     * 获取知识图谱完整数据（节点+关系+用户掌握度）
     */
    @GetMapping("/graph")
    public ApiResponse<KnowledgeGraphResponse> getKnowledgeGraph(HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            String userIdStr = userId != null ? String.valueOf(userId) : null;
            KnowledgeGraphResponse response = knowledgeGraphService.getKnowledgeGraph(userIdStr);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("获取知识图谱失败", e);
            return ApiResponse.fail("获取知识图谱失败: " + e.getMessage());
        }
    }

    /**
     * 分析用户薄弱知识点
     */
    @GetMapping("/weakness")
    public ApiResponse<WeaknessAnalysisResponse> analyzeWeaknesses(HttpServletRequest request) {
        try {
            Integer userId = (Integer) request.getAttribute("userId");
            if (userId == null) {
                return ApiResponse.fail("用户未登录");
            }
            WeaknessAnalysisResponse response = knowledgeGraphService.analyzeWeaknesses(String.valueOf(userId));
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("分析薄弱点失败", e);
            return ApiResponse.fail("分析薄弱点失败: " + e.getMessage());
        }
    }

    /**
     * 获取知识点关联的题目列表
     */
    @GetMapping("/node/{nodeId}/questions")
    public ApiResponse<NodeQuestionsResponse> getNodeQuestions(@PathVariable Long nodeId) {
        try {
            NodeQuestionsResponse response = knowledgeGraphService.getNodeQuestions(nodeId);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("获取知识点关联题目失败", e);
            return ApiResponse.fail("获取知识点关联题目失败: " + e.getMessage());
        }
    }

    // ==================== 动态节点管理 ====================

    /**
     * 获取所有知识点节点列表（用于管理）
     */
    @GetMapping("/node/list")
    public ApiResponse<List<KnowledgeNode>> getAllNodes() {
        try {
            return ApiResponse.success(knowledgeGraphService.getAllNodes());
        } catch (Exception e) {
            log.error("获取节点列表失败", e);
            return ApiResponse.fail("获取节点列表失败: " + e.getMessage());
        }
    }

    /**
     * 创建知识点节点
     */
    @PostMapping("/node")
    public ApiResponse<KnowledgeNode> createNode(@RequestBody KnowledgeNodeRequest request) {
        try {
            return ApiResponse.success(knowledgeGraphService.createNode(request));
        } catch (Exception e) {
            log.error("创建节点失败", e);
            return ApiResponse.fail("创建节点失败: " + e.getMessage());
        }
    }

    /**
     * 更新知识点节点
     */
    @PutMapping("/node")
    public ApiResponse<KnowledgeNode> updateNode(@RequestBody KnowledgeNodeRequest request) {
        try {
            return ApiResponse.success(knowledgeGraphService.updateNode(request));
        } catch (Exception e) {
            log.error("更新节点失败", e);
            return ApiResponse.fail("更新节点失败: " + e.getMessage());
        }
    }

    /**
     * 删除知识点节点
     */
    @DeleteMapping("/node/{nodeId}")
    public ApiResponse<Void> deleteNode(@PathVariable Long nodeId) {
        try {
            knowledgeGraphService.deleteNode(nodeId);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("删除节点失败", e);
            return ApiResponse.fail("删除节点失败: " + e.getMessage());
        }
    }

    // ==================== 动态关系管理 ====================

    /**
     * 获取所有知识点关系列表（用于管理）
     */
    @GetMapping("/relation/list")
    public ApiResponse<List<KnowledgeRelation>> getAllRelations() {
        try {
            return ApiResponse.success(knowledgeGraphService.getAllRelations());
        } catch (Exception e) {
            log.error("获取关系列表失败", e);
            return ApiResponse.fail("获取关系列表失败: " + e.getMessage());
        }
    }

    /**
     * 创建知识点关系
     */
    @PostMapping("/relation")
    public ApiResponse<KnowledgeRelation> createRelation(@RequestBody KnowledgeRelationRequest request) {
        try {
            return ApiResponse.success(knowledgeGraphService.createRelation(request));
        } catch (Exception e) {
            log.error("创建关系失败", e);
            return ApiResponse.fail("创建关系失败: " + e.getMessage());
        }
    }

    /**
     * 更新知识点关系
     */
    @PutMapping("/relation")
    public ApiResponse<KnowledgeRelation> updateRelation(@RequestBody KnowledgeRelationRequest request) {
        try {
            return ApiResponse.success(knowledgeGraphService.updateRelation(request));
        } catch (Exception e) {
            log.error("更新关系失败", e);
            return ApiResponse.fail("更新关系失败: " + e.getMessage());
        }
    }

    /**
     * 删除知识点关系
     */
    @DeleteMapping("/relation/{relationId}")
    public ApiResponse<Void> deleteRelation(@PathVariable Long relationId) {
        try {
            knowledgeGraphService.deleteRelation(relationId);
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("删除关系失败", e);
            return ApiResponse.fail("删除关系失败: " + e.getMessage());
        }
    }

    // ==================== 动态增强 API ====================

    /**
     * 搜索知识点节点（按名称/描述/分类）
     */
    @GetMapping("/node/search")
    public ApiResponse<List<KnowledgeNode>> searchNodes(@RequestParam(defaultValue = "") String q) {
        try {
            return ApiResponse.success(knowledgeGraphService.searchNodes(q));
        } catch (Exception e) {
            log.error("搜索节点失败", e);
            return ApiResponse.fail("搜索失败: " + e.getMessage());
        }
    }

    /**
     * 获取节点的所有关联关系
     */
    @GetMapping("/node/{nodeId}/relations")
    public ApiResponse<List<KnowledgeRelation>> getNodeRelations(@PathVariable Long nodeId) {
        try {
            return ApiResponse.success(knowledgeGraphService.getNodeRelations(nodeId));
        } catch (Exception e) {
            log.error("获取节点关系失败", e);
            return ApiResponse.fail("获取节点关系失败: " + e.getMessage());
        }
    }

    /**
     * 在两个知识点之间查找最短路径
     */
    @GetMapping("/path")
    public ApiResponse<List<KnowledgeNode>> findPath(@RequestParam Long source, @RequestParam Long target) {
        try {
            List<Long> pathIds = knowledgeGraphService.findPath(source, target);
            if (pathIds.isEmpty()) {
                return ApiResponse.success(Collections.emptyList());
            }
            List<KnowledgeNode> pathNodes = pathIds.stream()
                    .map(id -> {
                        KnowledgeNode n = new KnowledgeNode();
                        n.setId(id);
                        return n;
                    })
                    .collect(Collectors.toList());
            // 批量查询节点名
            List<KnowledgeNode> nodes = knowledgeGraphService.getAllNodes();
            Map<Long, String> nameMap = nodes.stream().collect(Collectors.toMap(KnowledgeNode::getId, KnowledgeNode::getName));
            Map<Long, String> iconMap = nodes.stream().collect(Collectors.toMap(KnowledgeNode::getId, KnowledgeNode::getIcon, (a, b) -> a));
            for (KnowledgeNode n : pathNodes) {
                n.setName(nameMap.getOrDefault(n.getId(), "#" + n.getId()));
                n.setIcon(iconMap.get(n.getId()));
            }
            return ApiResponse.success(pathNodes);
        } catch (Exception e) {
            log.error("查找路径失败", e);
            return ApiResponse.fail("查找路径失败: " + e.getMessage());
        }
    }

    /**
     * 获取与指定节点相关联的节点
     */
    @GetMapping("/node/{nodeId}/related")
    public ApiResponse<Map<String, Object>> getRelatedNodes(@PathVariable Long nodeId) {
        try {
            return ApiResponse.success(knowledgeGraphService.getRelatedNodes(nodeId));
        } catch (Exception e) {
            log.error("获取关联节点失败", e);
            return ApiResponse.fail("获取关联节点失败: " + e.getMessage());
        }
    }
}
