package com.zhima.modules.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhima.modules.knowledge.dto.KnowledgeGraphResponse;
import com.zhima.modules.knowledge.dto.KnowledgeNodeRequest;
import com.zhima.modules.knowledge.dto.KnowledgeRelationRequest;
import com.zhima.modules.knowledge.dto.NodeQuestionsResponse;
import com.zhima.modules.knowledge.dto.WeaknessAnalysisResponse;
import com.zhima.modules.knowledge.entity.KnowledgeNode;
import com.zhima.modules.knowledge.entity.KnowledgeRelation;
import com.zhima.modules.knowledge.entity.UserKnowledgeMastery;
import com.zhima.modules.knowledge.mapper.KnowledgeNodeMapper;
import com.zhima.modules.knowledge.mapper.KnowledgeRelationMapper;
import com.zhima.modules.knowledge.mapper.UserKnowledgeMasteryMapper;
import com.zhima.modules.knowledge.service.KnowledgeGraphService;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeGraphServiceImpl implements KnowledgeGraphService {

    private final KnowledgeNodeMapper nodeMapper;
    private final KnowledgeRelationMapper relationMapper;
    private final UserKnowledgeMasteryMapper masteryMapper;
    private final QuestionMapper questionMapper;

    /** 知识点名称到题目分类的映射（类级别缓存，避免每次调用重建） */
    private static final Map<String, String> KNOWLEDGE_CATEGORY_MAPPING = new HashMap<>() {{
        // ===== 编程基础 =====
        put("变量与数据类型", "数组");
        put("运算符", "数组");
        put("条件判断", "数组");
        put("循环结构", "数组");
        put("函数与方法", "数组");
        // ===== 数据结构 =====
        put("数组", "数组");
        put("链表", "链表");
        put("栈", "栈");
        put("队列", "栈");
        put("哈希表", "数组");
        put("树", "树");
        put("堆", "数组");
        put("图", "树");
        // ===== 算法基础 =====
        put("时间复杂度", "数组");
        put("空间复杂度", "数组");
        put("递归", "动态规划");
        // ===== 排序算法 =====
        put("排序算法", "数组");
        put("冒泡排序", "数组");
        put("选择排序", "数组");
        put("插入排序", "数组");
        put("归并排序", "数组");
        put("快速排序", "数组");
        // ===== 搜索算法 =====
        put("搜索算法", "数组");
        put("线性搜索", "数组");
        put("二分搜索", "数组");
        put("深度优先搜索(DFS)", "树");
        put("广度优先搜索(BFS)", "树");
        // ===== 高级算法 =====
        put("高级算法", "动态规划");
        put("动态规划", "动态规划");
        put("贪心算法", "动态规划");
        put("回溯算法", "树");
        put("分治算法", "数组");
        // ===== 字符串 =====
        put("字符串", "字符串");
        put("字符串匹配", "字符串");
        // ===== 面向对象 =====
        put("类与对象", "数组");
        put("封装", "数组");
        put("继承", "数组");
        put("多态", "数组");
        // ===== 目录节点（返回null） =====
        put("编程基础", null);
        put("数据结构", null);
        put("算法基础", null);
        put("面向对象", null);
    }};

    @Override
    public KnowledgeGraphResponse getKnowledgeGraph(String userId) {
        KnowledgeGraphResponse response = new KnowledgeGraphResponse();

        // 获取所有知识点节点
        List<KnowledgeNode> nodes = nodeMapper.selectList(
                new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"));
        List<KnowledgeGraphResponse.GraphNode> graphNodes = new ArrayList<>();

        // 获取用户掌握度数据（如果已登录）
        Map<Long, Double> masteryMap = new HashMap<>();
        if (userId != null) {
            List<UserKnowledgeMastery> masteries = masteryMapper.selectList(
                    new QueryWrapper<UserKnowledgeMastery>().eq("user_id", userId));
            for (UserKnowledgeMastery m : masteries) {
                masteryMap.put(m.getKnowledgeId(), m.getMasteryLevel());
            }
        }

        // 批量预查询所有题目，按category和tags建立索引，避免N+1查询
        List<Question> allQuestions = questionMapper.selectList(
                new QueryWrapper<Question>().eq("is_deleted", 0));
        // 按category分组索引
        Map<String, List<Question>> questionsByCategory = allQuestions.stream()
                .collect(Collectors.groupingBy(q -> q.getCategory() != null ? q.getCategory() : ""));
        // 按tags建立关键词索引（将tags拆分为独立关键词）
        Map<String, List<Question>> questionsByTag = new HashMap<>();
        for (Question q : allQuestions) {
            if (q.getTags() != null) {
                String[] tags = q.getTags().split("[,，;；\s]+");
                for (String tag : tags) {
                    String t = tag.trim();
                    if (!t.isEmpty()) {
                        questionsByTag.computeIfAbsent(t, k -> new ArrayList<>()).add(q);
                    }
                }
            }
        }

        // 构建图节点
        for (KnowledgeNode node : nodes) {
            KnowledgeGraphResponse.GraphNode graphNode = new KnowledgeGraphResponse.GraphNode();
            graphNode.setId(node.getId());
            graphNode.setName(node.getName());
            graphNode.setDescription(node.getDescription());
            graphNode.setCategory(node.getCategory());
            graphNode.setDifficulty(node.getDifficulty());
            graphNode.setIcon(node.getIcon());
            graphNode.setMastery(masteryMap.get(node.getId()));
            graphNode.setQuestionIds(findQuestionIdsForNode(node.getName(), questionsByCategory, questionsByTag, 5));
            graphNodes.add(graphNode);
        }
        response.setNodes(graphNodes);

        // 获取所有关系
        List<KnowledgeRelation> relations = relationMapper.selectList(null);
        List<KnowledgeGraphResponse.GraphRelation> graphRelations = relations.stream().map(r -> {
            KnowledgeGraphResponse.GraphRelation gr = new KnowledgeGraphResponse.GraphRelation();
            gr.setSourceId(r.getSourceId());
            gr.setTargetId(r.getTargetId());
            gr.setRelationType(r.getRelationType());
            gr.setDescription(r.getDescription());
            return gr;
        }).collect(Collectors.toList());
        response.setRelations(graphRelations);

        return response;
    }

    /**
     * 基于预查询索引为节点查找关联题目ID（内存匹配，无数据库查询）
     */
    private List<Long> findQuestionIdsForNode(String knowledgeName,
                                               Map<String, List<Question>> questionsByCategory,
                                               Map<String, List<Question>> questionsByTag,
                                               int limit) {
        try {
            // 策略1: 通过category精确映射匹配
            String category = mapKnowledgeToCategory(knowledgeName);
            if (category != null && questionsByCategory.containsKey(category)) {
                List<Long> ids = questionsByCategory.get(category).stream()
                        .map(Question::getId).limit(limit).collect(Collectors.toList());
                if (!ids.isEmpty()) return ids;
            }

            // 策略2: 通过tags精确匹配知识点名称
            if (questionsByTag.containsKey(knowledgeName)) {
                List<Long> ids = questionsByTag.get(knowledgeName).stream()
                        .map(Question::getId).limit(limit).collect(Collectors.toList());
                if (!ids.isEmpty()) return ids;
            }

            // 策略3: 拆分关键词匹配tags
            String[] keywords = extractSearchKeywords(knowledgeName);
            for (String keyword : keywords) {
                if (questionsByTag.containsKey(keyword.trim())) {
                    List<Long> ids = questionsByTag.get(keyword.trim()).stream()
                            .map(Question::getId).limit(limit).collect(Collectors.toList());
                    if (!ids.isEmpty()) return ids;
                }
            }

            // 策略4: category模糊匹配
            if (category != null) {
                for (Map.Entry<String, List<Question>> entry : questionsByCategory.entrySet()) {
                    if (entry.getKey().contains(category) || category.contains(entry.getKey())) {
                        List<Long> ids = entry.getValue().stream()
                                .map(Question::getId).limit(limit).collect(Collectors.toList());
                        if (!ids.isEmpty()) return ids;
                    }
                }
            }

            // 策略5: tags模糊匹配（知识点名称包含在tag中）
            for (Map.Entry<String, List<Question>> entry : questionsByTag.entrySet()) {
                if (entry.getKey().contains(knowledgeName) || knowledgeName.contains(entry.getKey())) {
                    List<Long> ids = entry.getValue().stream()
                            .map(Question::getId).limit(limit).collect(Collectors.toList());
                    if (!ids.isEmpty()) return ids;
                }
            }

            return Collections.emptyList();
        } catch (Exception e) {
            log.warn("查找知识点[{}]关联题目失败", knowledgeName, e);
            return Collections.emptyList();
        }
    }

    @Override
    public WeaknessAnalysisResponse analyzeWeaknesses(String userId) {
        WeaknessAnalysisResponse response = new WeaknessAnalysisResponse();

        // 获取所有知识点
        List<KnowledgeNode> allNodes = nodeMapper.selectList(
                new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"));

        // 获取用户掌握度
        List<UserKnowledgeMastery> masteries = masteryMapper.selectList(
                new QueryWrapper<UserKnowledgeMastery>().eq("user_id", userId));
        Map<Long, UserKnowledgeMastery> masteryMap = new HashMap<>();
        for (UserKnowledgeMastery m : masteries) {
            masteryMap.put(m.getKnowledgeId(), m);
        }

        // 计算薄弱点
        List<WeaknessAnalysisResponse.WeaknessItem> weaknesses = new ArrayList<>();
        List<String> blindSpots = new ArrayList<>();
        double totalMastery = 0;
        int nodeCount = 0;

        for (KnowledgeNode node : allNodes) {
            UserKnowledgeMastery mastery = masteryMap.get(node.getId());

            if (mastery == null || mastery.getTotalAttempts() == null || mastery.getTotalAttempts() == 0) {
                // 从未练习过的知识点（非顶层目录节点）
                if (!isCategoryNode(node)) {
                    blindSpots.add(node.getName());
                }
                continue;
            }

            nodeCount++;
            double level = mastery.getMasteryLevel() != null ? mastery.getMasteryLevel() : 0;
            totalMastery += level;

            // 如果掌握度低于60%，视为薄弱点
            if (level < 60) {
                WeaknessAnalysisResponse.WeaknessItem item = new WeaknessAnalysisResponse.WeaknessItem();
                item.setKnowledgeId(node.getId());
                item.setKnowledgeName(node.getName());
                item.setCategory(node.getCategory());
                item.setMasteryLevel(level);
                // 薄弱程度 = (100 - 掌握度) * 权重
                double weaknessScore = (100 - level);
                // 如果尝试次数少但错误多，给予更高权重
                int total = mastery.getTotalAttempts() != null ? mastery.getTotalAttempts() : 0;
                int correct = mastery.getCorrectAttempts() != null ? mastery.getCorrectAttempts() : 0;
                if (total > 0 && correct == 0) {
                    weaknessScore *= 1.5; // 全都错了，严重薄弱
                }
                item.setWeaknessScore(Math.min(100, weaknessScore));
                item.setTotalAttempts(total);
                item.setCorrectAttempts(correct);
                // 关联题目
                item.setQuestionIds(getQuestionsByKnowledgeName(node.getName()));

                // 生成建议
                item.setSuggestion(generateSuggestion(node, level));
                weaknesses.add(item);
            }
        }

        // 按薄弱程度降序排列
        weaknesses.sort((a, b) -> Double.compare(b.getWeaknessScore(), a.getWeaknessScore()));

        response.setOverallMastery(nodeCount > 0 ? Math.round(totalMastery / nodeCount * 100.0) / 100.0 : 0);
        response.setWeaknesses(weaknesses);

        // 取前3个薄弱点作为推荐重点关注
        response.setRecommendedFocus(weaknesses.stream()
                .limit(3)
                .map(WeaknessAnalysisResponse.WeaknessItem::getKnowledgeName)
                .collect(Collectors.toList()));

        response.setBlindSpots(blindSpots);

        return response;
    }

    /**
     * 根据知识点名称查找关联题目ID列表
     */
    private List<Long> getQuestionsByKnowledgeName(String knowledgeName) {
        try {
            List<Question> questions = findQuestionsOptimized(knowledgeName, 5);
            return questions.stream().map(Question::getId).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("查找知识点[{}]关联题目失败", knowledgeName, e);
            return Collections.emptyList();
        }
    }

    @Override
    public NodeQuestionsResponse getNodeQuestions(Long nodeId) {
        NodeQuestionsResponse response = new NodeQuestionsResponse();

        // 获取知识点
        KnowledgeNode node = nodeMapper.selectById(nodeId);
        if (node == null) {
            return response;
        }

        response.setKnowledgeId(node.getId());
        response.setKnowledgeName(node.getName());

        // 查找关联题目
        List<Question> questions = findQuestionsByNode(node);
        List<NodeQuestionsResponse.QuestionBrief> briefs = questions.stream().map(q -> {
            NodeQuestionsResponse.QuestionBrief brief = new NodeQuestionsResponse.QuestionBrief();
            brief.setId(q.getId());
            brief.setTitle(q.getTitle());
            brief.setDifficulty(q.getDifficulty());
            brief.setCategory(q.getCategory());
            return brief;
        }).collect(Collectors.toList());

        response.setQuestions(briefs);
        return response;
    }

    /**
     * 根据知识点查找关联题目（完整信息）
     */
    private List<Question> findQuestionsByNode(KnowledgeNode node) {
        try {
            return findQuestionsOptimized(node.getName(), 10);
        } catch (Exception e) {
            log.warn("查找知识点[{}]关联题目失败", node.getName(), e);
            return Collections.emptyList();
        }
    }

    /**
     * 多策略关联题目查找：
     * 1. category精确映射匹配
     * 2. tags关键词匹配（含拆分词）
     * 3. title模糊匹配
     */
    private List<Question> findQuestionsOptimized(String knowledgeName, int limit) {
        List<Question> questions;

        // 策略1: 通过category精确映射匹配
        String category = mapKnowledgeToCategory(knowledgeName);
        if (category != null) {
            questions = questionMapper.selectList(
                    new QueryWrapper<Question>()
                            .eq("is_deleted", 0)
                            .eq("category", category)
                            .last("LIMIT " + limit));
            if (!questions.isEmpty()) {
                return questions;
            }
        }

        // 策略2: 通过tags模糊匹配（直接用知识点名称）
        questions = questionMapper.selectList(
                new QueryWrapper<Question>()
                        .eq("is_deleted", 0)
                        .like("tags", knowledgeName)
                        .last("LIMIT " + limit));
        if (!questions.isEmpty()) {
            return questions;
        }

        // 策略3: 将知识点名称拆分成更细粒度的关键词，逐一匹配tags
        String[] keywords = extractSearchKeywords(knowledgeName);
        for (String keyword : keywords) {
            questions = questionMapper.selectList(
                    new QueryWrapper<Question>()
                            .eq("is_deleted", 0)
                            .like("tags", keyword.trim())
                            .last("LIMIT " + limit));
            if (!questions.isEmpty()) {
                return questions;
            }
        }

        // 策略4: 通过category LIKE模糊匹配
        if (category != null) {
            questions = questionMapper.selectList(
                    new QueryWrapper<Question>()
                            .eq("is_deleted", 0)
                            .like("category", category)
                            .last("LIMIT " + limit));
            if (!questions.isEmpty()) {
                return questions;
            }
        }

        // 策略5: 保底策略 - 返回最新的N道题目作为概览
        questions = questionMapper.selectList(
                new QueryWrapper<Question>()
                        .eq("is_deleted", 0)
                        .orderByDesc("id")
                        .last("LIMIT " + limit));

        return questions;
    }

    /**
     * 从知识点名称中提取搜索关键词
     * 如 "深度优先搜索(DFS)" → ["深度优先搜索", "DFS"]
     */
    private String[] extractSearchKeywords(String name) {
        // 去掉括号内的内容作为独立关键词
        Set<String> keywords = new LinkedHashSet<>();
        // 括号前部分
        int parenIdx = name.indexOf('(');
        if (parenIdx > 0) {
            keywords.add(name.substring(0, parenIdx).trim());
            // 括号内部分
            int endParen = name.indexOf(')');
            if (endParen > parenIdx) {
                String inner = name.substring(parenIdx + 1, endParen).trim();
                keywords.add(inner);
            }
        }
        keywords.add(name);
        // 括号不影响包含关系，把含括号的原名也加进去
        return keywords.toArray(new String[0]);
    }

    /**
     * 将知识点名称映射到题目分类
     * 覆盖所有知识点节点，确保每个节点都有对应的分类映射
     */
    private String mapKnowledgeToCategory(String knowledgeName) {
        return KNOWLEDGE_CATEGORY_MAPPING.get(knowledgeName);
    }

    /**
     * 判断是否为顶层目录节点（分类节点，非具体知识点）
     */
    private boolean isCategoryNode(KnowledgeNode node) {
        List<String> categoryNames = Arrays.asList(
                "编程基础", "数据结构", "算法基础", "排序算法",
                "搜索算法", "高级算法", "字符串", "面向对象");
        return categoryNames.contains(node.getName());
    }

    /**
     * 生成薄弱点建议
     */
    private String generateSuggestion(KnowledgeNode node, double masteryLevel) {
        if (masteryLevel < 20) {
            return "需要从基础概念重新学习「" + node.getName() + "」，建议先回顾理论知识再做题练习";
        } else if (masteryLevel < 40) {
            return "基础概念已了解但不够扎实，建议多做「" + node.getName() + "」相关的练习题巩固";
        } else {
            return "已掌握基本概念，建议尝试进阶题目或结合实际应用场景加深理解";
        }
    }

    // ==================== 节点管理 ====================

    @Override
    public List<KnowledgeNode> getAllNodes() {
        return nodeMapper.selectList(
                new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"));
    }

    @Override
    @Transactional
    public KnowledgeNode createNode(KnowledgeNodeRequest request) {
        KnowledgeNode node = new KnowledgeNode();
        node.setName(request.getName());
        node.setDescription(request.getDescription());
        node.setCategory(request.getCategory());
        node.setDifficulty(request.getDifficulty());
        node.setIcon(request.getIcon());
        node.setSortOrder(request.getSortOrder());
        nodeMapper.insert(node);
        log.info("创建知识点节点: id={}, name={}", node.getId(), node.getName());
        return node;
    }

    @Override
    @Transactional
    public KnowledgeNode updateNode(KnowledgeNodeRequest request) {
        if (request.getId() == null) {
            throw new IllegalArgumentException("更新节点时ID不能为空");
        }
        KnowledgeNode node = nodeMapper.selectById(request.getId());
        if (node == null) {
            throw new IllegalArgumentException("节点不存在: id=" + request.getId());
        }
        if (request.getName() != null) node.setName(request.getName());
        if (request.getDescription() != null) node.setDescription(request.getDescription());
        if (request.getCategory() != null) node.setCategory(request.getCategory());
        if (request.getDifficulty() != null) node.setDifficulty(request.getDifficulty());
        if (request.getIcon() != null) node.setIcon(request.getIcon());
        if (request.getSortOrder() != null) node.setSortOrder(request.getSortOrder());
        nodeMapper.updateById(node);
        log.info("更新知识点节点: id={}, name={}", node.getId(), node.getName());
        return node;
    }

    @Override
    @Transactional
    public void deleteNode(Long nodeId) {
        KnowledgeNode node = nodeMapper.selectById(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("节点不存在: id=" + nodeId);
        }
        // 删除关联的关系（外键级联删除会自动处理）
        // 删除关联的掌握度记录
        masteryMapper.delete(new QueryWrapper<UserKnowledgeMastery>().eq("knowledge_id", nodeId));
        // 删除节点
        nodeMapper.deleteById(nodeId);
        log.info("删除知识点节点: id={}, name={}", nodeId, node.getName());
    }

    // ==================== 关系管理 ====================

    @Override
    public List<KnowledgeRelation> getAllRelations() {
        return relationMapper.selectList(null);
    }

    @Override
    @Transactional
    public KnowledgeRelation createRelation(KnowledgeRelationRequest request) {
        // 验证源节点和目标节点存在
        if (nodeMapper.selectById(request.getSourceId()) == null) {
            throw new IllegalArgumentException("源知识点节点不存在: id=" + request.getSourceId());
        }
        if (nodeMapper.selectById(request.getTargetId()) == null) {
            throw new IllegalArgumentException("目标知识点节点不存在: id=" + request.getTargetId());
        }
        // 检查是否已存在相同关系
        Long existingCount = relationMapper.selectCount(new QueryWrapper<KnowledgeRelation>()
                .eq("source_id", request.getSourceId())
                .eq("target_id", request.getTargetId())
                .eq("relation_type", request.getRelationType()));
        if (existingCount > 0) {
            throw new IllegalArgumentException("相同的关系已存在");
        }

        KnowledgeRelation relation = new KnowledgeRelation();
        relation.setSourceId(request.getSourceId());
        relation.setTargetId(request.getTargetId());
        relation.setRelationType(request.getRelationType());
        relation.setDescription(request.getDescription());
        relationMapper.insert(relation);
        log.info("创建知识点关系: id={}, source={}, target={}, type={}",
                relation.getId(), relation.getSourceId(), relation.getTargetId(), relation.getRelationType());
        return relation;
    }

    @Override
    @Transactional
    public KnowledgeRelation updateRelation(KnowledgeRelationRequest request) {
        if (request.getId() == null) {
            throw new IllegalArgumentException("更新关系时ID不能为空");
        }
        KnowledgeRelation relation = relationMapper.selectById(request.getId());
        if (relation == null) {
            throw new IllegalArgumentException("关系不存在: id=" + request.getId());
        }
        if (request.getSourceId() != null) relation.setSourceId(request.getSourceId());
        if (request.getTargetId() != null) relation.setTargetId(request.getTargetId());
        if (request.getRelationType() != null) relation.setRelationType(request.getRelationType());
        if (request.getDescription() != null) relation.setDescription(request.getDescription());
        relationMapper.updateById(relation);
        log.info("更新知识点关系: id={}", relation.getId());
        return relation;
    }

    @Override
    @Transactional
    public void deleteRelation(Long relationId) {
        KnowledgeRelation relation = relationMapper.selectById(relationId);
        if (relation == null) {
            throw new IllegalArgumentException("关系不存在: id=" + relationId);
        }
        relationMapper.deleteById(relationId);
        log.info("删除知识点关系: id={}", relationId);
    }

    // ==================== 动态增强功能 ====================

    @Override
    public List<KnowledgeNode> searchNodes(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return nodeMapper.selectList(new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"));
        }
        String like = "%" + keyword.trim() + "%";
        return nodeMapper.selectList(new QueryWrapper<KnowledgeNode>()
                .like("name", like)
                .or().like("description", like)
                .or().like("category", like)
                .orderByAsc("sort_order"));
    }

    @Override
    public List<KnowledgeRelation> getNodeRelations(Long nodeId) {
        return relationMapper.selectList(new QueryWrapper<KnowledgeRelation>()
                .eq("source_id", nodeId)
                .or().eq("target_id", nodeId));
    }

    @Override
    public List<Long> findPath(Long sourceId, Long targetId) {
        // BFS 寻找最短路径
        if (sourceId.equals(targetId)) return Collections.singletonList(sourceId);

        // 构建邻接表
        List<KnowledgeRelation> allRelations = relationMapper.selectList(null);
        Map<Long, List<Long>> graph = new HashMap<>();
        for (KnowledgeRelation r : allRelations) {
            graph.computeIfAbsent(r.getSourceId(), k -> new ArrayList<>()).add(r.getTargetId());
            graph.computeIfAbsent(r.getTargetId(), k -> new ArrayList<>()).add(r.getSourceId());
        }

        // BFS
        Queue<Long> queue = new LinkedList<>();
        Map<Long, Long> parent = new HashMap<>();
        Set<Long> visited = new HashSet<>();

        queue.offer(sourceId);
        visited.add(sourceId);
        parent.put(sourceId, null);

        while (!queue.isEmpty()) {
            Long current = queue.poll();
            if (current.equals(targetId)) {
                // 重建路径
                List<Long> path = new LinkedList<>();
                Long node = targetId;
                while (node != null) {
                    path.add(0, node);
                    node = parent.get(node);
                }
                return path;
            }
            List<Long> neighbors = graph.getOrDefault(current, Collections.emptyList());
            for (Long neighbor : neighbors) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    parent.put(neighbor, current);
                    queue.offer(neighbor);
                }
            }
        }
        return Collections.emptyList(); // 未找到路径
    }

    @Override
    public Map<String, Object> getRelatedNodes(Long nodeId) {
        Map<String, Object> result = new HashMap<>();
        KnowledgeNode node = nodeMapper.selectById(nodeId);
        if (node == null) {
            result.put("error", "节点不存在");
            return result;
        }
        result.put("node", node);

        List<KnowledgeRelation> relations = getNodeRelations(nodeId);
        List<Map<String, Object>> prerequisites = new ArrayList<>();
        List<Map<String, Object>> dependents = new ArrayList<>();
        List<Map<String, Object>> parents = new ArrayList<>();
        List<Map<String, Object>> children = new ArrayList<>();
        List<Map<String, Object>> related = new ArrayList<>();

        for (KnowledgeRelation r : relations) {
            Map<String, Object> relInfo = new HashMap<>();
            boolean isSource = r.getSourceId().equals(nodeId);
            Long otherId = isSource ? r.getTargetId() : r.getSourceId();
            KnowledgeNode otherNode = nodeMapper.selectById(otherId);
            if (otherNode == null) continue;

            relInfo.put("id", r.getId());
            relInfo.put("nodeId", otherId);
            relInfo.put("nodeName", otherNode.getName());
            relInfo.put("nodeIcon", otherNode.getIcon());
            relInfo.put("relationType", r.getRelationType());
            relInfo.put("direction", isSource ? "outgoing" : "incoming");

            switch (r.getRelationType()) {
                case "PREREQUISITE":
                    if (isSource) dependents.add(relInfo);
                    else prerequisites.add(relInfo);
                    break;
                case "PARENT":
                    if (isSource) children.add(relInfo);
                    else parents.add(relInfo);
                    break;
                case "RELATED":
                    related.add(relInfo);
                    break;
            }
        }

        result.put("prerequisites", prerequisites);
        result.put("dependents", dependents);
        result.put("parents", parents);
        result.put("children", children);
        result.put("related", related);
        return result;
    }
}
