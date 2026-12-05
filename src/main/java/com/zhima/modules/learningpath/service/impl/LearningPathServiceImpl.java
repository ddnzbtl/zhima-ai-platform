package com.zhima.modules.learningpath.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhima.modules.knowledge.entity.KnowledgeNode;
import com.zhima.modules.knowledge.entity.KnowledgeRelation;
import com.zhima.modules.knowledge.entity.UserKnowledgeMastery;
import com.zhima.modules.knowledge.mapper.KnowledgeNodeMapper;
import com.zhima.modules.knowledge.mapper.KnowledgeRelationMapper;
import com.zhima.modules.knowledge.mapper.UserKnowledgeMasteryMapper;
import com.zhima.modules.learningpath.dto.LearningPathResponse;
import com.zhima.modules.learningpath.service.LearningPathService;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningPathServiceImpl implements LearningPathService {

    private final KnowledgeNodeMapper nodeMapper;
    private final KnowledgeRelationMapper relationMapper;
    private final UserKnowledgeMasteryMapper masteryMapper;
    private final QuestionMapper questionMapper;
    private final ChatClient chatClient;

    private static final List<String> CATEGORY_NODES = Arrays.asList(
            "编程基础", "数据结构", "算法基础", "排序算法",
            "搜索算法", "高级算法", "字符串", "面向对象");

    @Override
    public LearningPathResponse recommendLearningPath(String userId) {
        // 1. 获取所有非目录知识点节点
        List<KnowledgeNode> allNodes = nodeMapper.selectList(
                new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"));
        List<KnowledgeNode> leafNodes = allNodes.stream()
                .filter(n -> !CATEGORY_NODES.contains(n.getName()))
                .collect(Collectors.toList());

        // 2. 获取用户掌握度
        Map<Long, UserKnowledgeMastery> masteryMap = new HashMap<>();
        if (userId != null) {
            List<UserKnowledgeMastery> masteries = masteryMapper.selectList(
                    new QueryWrapper<UserKnowledgeMastery>().eq("user_id", userId));
            for (UserKnowledgeMastery m : masteries) {
                masteryMap.put(m.getKnowledgeId(), m);
            }
        }

        // 3. 获取 PREREQUISITE 关系，构建前置依赖图
        List<KnowledgeRelation> prereqs = relationMapper.selectList(
                new QueryWrapper<KnowledgeRelation>().eq("relation_type", "PREREQUISITE"));
        Map<Long, List<Long>> dependencyMap = new HashMap<>(); // nodeId -> prerequisites
        Map<Long, List<Long>> reverseDepMap = new HashMap<>(); // nodeId -> dependents
        for (KnowledgeRelation r : prereqs) {
            dependencyMap.computeIfAbsent(r.getTargetId(), k -> new ArrayList<>()).add(r.getSourceId());
            reverseDepMap.computeIfAbsent(r.getSourceId(), k -> new ArrayList<>()).add(r.getTargetId());
        }

        // 4. 拓扑排序
        List<KnowledgeNode> orderedNodes = topologicalSort(leafNodes, dependencyMap);

        // 5. 计算每个节点的状态
        int totalNodes = orderedNodes.size();
        int masteredNodes = 0;
        Set<Long> masteredSet = new HashSet<>();
        Set<Long> inProgressSet = new HashSet<>();

        for (KnowledgeNode node : orderedNodes) {
            UserKnowledgeMastery mastery = masteryMap.get(node.getId());
            if (mastery != null && mastery.getMasteryLevel() != null && mastery.getMasteryLevel() >= 60) {
                masteredNodes++;
                masteredSet.add(node.getId());
            } else if (mastery != null && mastery.getTotalAttempts() != null && mastery.getTotalAttempts() > 0) {
                inProgressSet.add(node.getId());
            }
        }

        // 6. 按阶段分组
        List<LearningPathResponse.PathStep> steps = buildPathSteps(orderedNodes, masteryMap, dependencyMap, masteredSet, inProgressSet);

        // 7. 计算总体掌握度
        double overall = totalNodes > 0 ? (double) masteredNodes / totalNodes * 100 : 0;

        LearningPathResponse response = new LearningPathResponse();
        response.setOverallMastery(Math.round(overall * 100.0) / 100.0);
        response.setPathSteps(steps);
        response.setTotalNodes(totalNodes);
        response.setMasteredNodes(masteredNodes);

        // 计算阶段统计
        int completedStages = 0;
        for (LearningPathResponse.PathStep s : steps) {
            if (s.getCompletedCount() >= s.getTotalCount() && s.getTotalCount() > 0) {
                completedStages++;
            }
        }
        response.setCompletedStages(completedStages);
        response.setTotalStages(steps.size());

        // AI 个性化建议
        try {
            String aiSuggestion = generateAiSuggestion(orderedNodes, masteryMap, masteredSet, inProgressSet,
                    totalNodes, masteredNodes);
            response.setAiSuggestion(aiSuggestion);

            // 推荐下一个可学习的节点
            for (LearningPathResponse.PathStep step : steps) {
                if (step.isCurrentStage()) {
                    for (LearningPathResponse.PathNode node : step.getNodes()) {
                        if ("AVAILABLE".equals(node.getStatus())) {
                            response.setRecommendedNextNode(node.getKnowledgeName());
                            break;
                        }
                    }
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("生成AI学习建议失败", e);
            response.setAiSuggestion("暂无AI建议，请继续学习当前路径。");
        }

        return response;
    }

    /**
     * 使用Ollama生成个性化AI学习建议
     */
    private String generateAiSuggestion(List<KnowledgeNode> orderedNodes,
                                         Map<Long, UserKnowledgeMastery> masteryMap,
                                         Set<Long> masteredSet,
                                         Set<Long> inProgressSet,
                                         int totalNodes, int masteredNodes) {
        // 收集薄弱知识点（掌握度低或未开始的节点）
        List<String> weakAreas = new ArrayList<>();
        List<String> inProgress = new ArrayList<>();
        for (KnowledgeNode node : orderedNodes) {
            UserKnowledgeMastery m = masteryMap.get(node.getId());
            if (m != null && m.getMasteryLevel() != null && m.getMasteryLevel() < 60 && m.getMasteryLevel() >= 0) {
                weakAreas.add(node.getName() + "(" + (int) m.getMasteryLevel().doubleValue() + "%)");
            } else if (m == null || m.getMasteryLevel() == null || m.getMasteryLevel() < 0) {
                if (!masteredSet.contains(node.getId())) {
                    weakAreas.add(node.getName() + "(未开始)");
                }
            }
            if (m != null && m.getMasteryLevel() != null && m.getMasteryLevel() > 0 && m.getMasteryLevel() < 60) {
                inProgress.add(node.getName());
            }
        }

        // 限制列表长度
        if (weakAreas.size() > 15) weakAreas = weakAreas.subList(0, 15);
        if (inProgress.size() > 10) inProgress = inProgress.subList(0, 10);

        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个编程学习导师。用户目前的学习情况如下：\n");
        prompt.append("总体进度：已完成 ").append(masteredNodes).append("/").append(totalNodes).append(" 个知识点\n");
        prompt.append("薄弱/未学知识点：").append(String.join("、", weakAreas)).append("\n");
        if (!inProgress.isEmpty()) {
            prompt.append("学习中知识点：").append(String.join("、", inProgress)).append("\n");
        }
        prompt.append("请基于以上数据，用2-3句中文给出个性化学习建议。要求：具体、可执行、鼓励性。");

        String suggestion = chatClient.prompt()
                .user(prompt.toString())
                .call()
                .content();

        return suggestion != null && !suggestion.isBlank() ? suggestion : "继续按照学习路径前进，多练习巩固已学知识！";
    }

    /**
     * 拓扑排序 - 按前置依赖关系排序知识点
     */
    private List<KnowledgeNode> topologicalSort(List<KnowledgeNode> nodes,
                                                 Map<Long, List<Long>> dependencyMap) {
        Map<Long, KnowledgeNode> nodeMap = nodes.stream()
                .collect(Collectors.toMap(KnowledgeNode::getId, n -> n));

        // Kahn算法
        Map<Long, Integer> inDegree = new HashMap<>();
        Map<Long, List<Long>> adjList = new HashMap<>();

        for (KnowledgeNode node : nodes) {
            inDegree.putIfAbsent(node.getId(), 0);
            adjList.putIfAbsent(node.getId(), new ArrayList<>());
        }

        for (KnowledgeNode node : nodes) {
            List<Long> deps = dependencyMap.getOrDefault(node.getId(), Collections.emptyList());
            for (Long depId : deps) {
                if (nodeMap.containsKey(depId)) {
                    // dep -> node 表示 dep 是 node 的前置
                    adjList.computeIfAbsent(depId, k -> new ArrayList<>()).add(node.getId());
                    inDegree.merge(node.getId(), 1, Integer::sum);
                }
            }
        }

        // 队列：入度为0的节点
        Queue<Long> queue = new LinkedList<>();
        for (Map.Entry<Long, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        // 按照原顺序排序队列（优先用原order）
        List<Long> sortedIds = new ArrayList<>();
        while (!queue.isEmpty()) {
            // 按sort_order排序同层节点
            List<Long> currentLevel = new ArrayList<>(queue);
            currentLevel.sort((a, b) -> {
                KnowledgeNode na = nodeMap.get(a);
                KnowledgeNode nb = nodeMap.get(b);
                if (na == null || nb == null) return 0;
                return Integer.compare(na.getSortOrder(), nb.getSortOrder());
            });
            queue.clear();

            for (Long id : currentLevel) {
                sortedIds.add(id);
                for (Long neighbor : adjList.getOrDefault(id, Collections.emptyList())) {
                    int deg = inDegree.merge(neighbor, -1, Integer::sum);
                    if (deg == 0) {
                        queue.offer(neighbor);
                    }
                }
            }
        }

        // 对于不在DAG中的节点（无前置依赖关系），按sort_order追加
        Set<Long> sortedSet = new HashSet<>(sortedIds);
        List<KnowledgeNode> remaining = nodes.stream()
                .filter(n -> !sortedSet.contains(n.getId()))
                .sorted(Comparator.comparingInt(KnowledgeNode::getSortOrder))
                .collect(Collectors.toList());
        for (KnowledgeNode node : remaining) {
            sortedIds.add(node.getId());
        }

        return sortedIds.stream()
                .map(nodeMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 将排序好的节点按阶段分组
     */
    private List<LearningPathResponse.PathStep> buildPathSteps(
            List<KnowledgeNode> orderedNodes,
            Map<Long, UserKnowledgeMastery> masteryMap,
            Map<Long, List<Long>> dependencyMap,
            Set<Long> masteredSet,
            Set<Long> inProgressSet) {

        // 定义阶段划分（基于节点的category和difficulty）
        List<StageDef> stageDefs = Arrays.asList(
                new StageDef(1, "编程入门", "从零开始学习编程基础知识", "basic"),
                new StageDef(2, "数据结构基础", "掌握最常用的线性数据结构", "structure",
                        Arrays.asList("数组", "链表", "栈", "队列", "哈希表")),
                new StageDef(3, "算法思维入门", "培养算法分析和递归思维能力", "algorithm"),
                new StageDef(4, "排序算法", "学习经典的排序算法及其应用", "sort"),
                new StageDef(5, "进阶数据结构", "掌握树、堆、图等非线性结构", "structure",
                        Arrays.asList("树", "堆", "图")),
                new StageDef(6, "搜索算法", "学习深度优先和广度优先搜索", "search"),
                new StageDef(7, "高级算法", "挑战动态规划、回溯等进阶算法", "advanced"),
                new StageDef(8, "字符串与OOP", "掌握字符串处理和面向对象编程", null,
                        Arrays.asList("字符串", "字符串匹配", "类与对象", "封装", "继承", "多态"))
        );

        // 将节点归类到阶段
        Map<Integer, List<KnowledgeNode>> stageNodes = new LinkedHashMap<>();
        for (StageDef def : stageDefs) {
            stageNodes.put(def.order, new ArrayList<>());
        }

        for (KnowledgeNode node : orderedNodes) {
            for (StageDef def : stageDefs) {
                if (def.matches(node)) {
                    stageNodes.get(def.order).add(node);
                    break;
                }
            }
        }

        // 构建PathStep
        List<LearningPathResponse.PathStep> steps = new ArrayList<>();
        boolean foundCurrent = false;

        for (StageDef def : stageDefs) {
            List<KnowledgeNode> nodes = stageNodes.get(def.order);
            if (nodes.isEmpty()) continue;

            LearningPathResponse.PathStep step = new LearningPathResponse.PathStep();
            step.setStepOrder(def.order);
            step.setStageName(def.stageName);
            step.setDescription(def.description);

            List<LearningPathResponse.PathNode> pathNodes = new ArrayList<>();
            int completedCount = 0;

            for (KnowledgeNode node : nodes) {
                LearningPathResponse.PathNode pn = buildPathNode(node, masteryMap, dependencyMap,
                        masteredSet, inProgressSet);
                pathNodes.add(pn);
                if ("COMPLETED".equals(pn.getStatus())) {
                    completedCount++;
                }
            }

            step.setNodes(pathNodes);
            step.setTotalCount(nodes.size());
            step.setCompletedCount(completedCount);

            // 判断当前阶段：不是所有节点已完成，且前置阶段全部完成
            boolean allCompleted = completedCount == nodes.size();
            boolean prevCompleted = !foundCurrent;
            boolean currentStage = !allCompleted && prevCompleted;
            step.setCurrentStage(currentStage);
            if (currentStage) foundCurrent = true;

            steps.add(step);
        }

        return steps;
    }

    /**
     * 构建单个路径节点
     */
    private LearningPathResponse.PathNode buildPathNode(
            KnowledgeNode node,
            Map<Long, UserKnowledgeMastery> masteryMap,
            Map<Long, List<Long>> dependencyMap,
            Set<Long> masteredSet,
            Set<Long> inProgressSet) {

        LearningPathResponse.PathNode pn = new LearningPathResponse.PathNode();
        pn.setKnowledgeId(node.getId());
        pn.setKnowledgeName(node.getName());
        pn.setIcon(node.getIcon());
        pn.setDifficulty(node.getDifficulty());

        UserKnowledgeMastery mastery = masteryMap.get(node.getId());
        if (mastery != null && mastery.getMasteryLevel() != null) {
            pn.setMasteryLevel(mastery.getMasteryLevel());
        } else {
            pn.setMasteryLevel(-1); // 未开始
        }

        if (masteredSet.contains(node.getId())) {
            pn.setStatus("COMPLETED");
        } else if (inProgressSet.contains(node.getId())) {
            pn.setStatus("IN_PROGRESS");
        } else {
            // 检查前置依赖是否全部完成
            List<Long> deps = dependencyMap.getOrDefault(node.getId(), Collections.emptyList());
            boolean allDepsDone = deps.stream().allMatch(masteredSet::contains);
            pn.setStatus(allDepsDone ? "AVAILABLE" : "LOCKED");
        }

        // 关联题目
        pn.setQuestionIds(getQuestionsByNode(node));

        return pn;
    }

    /**
     * 获取知识点关联题目
     */
    private List<Long> getQuestionsByNode(KnowledgeNode node) {
        try {
            // 复用知识图谱的搜索逻辑 - 通过name查询
            String category = mapKnowledgeToCategory(node.getName());
            if (category != null) {
                List<Question> questions = questionMapper.selectList(
                        new QueryWrapper<Question>()
                                .eq("is_deleted", 0)
                                .eq("category", category)
                                .last("LIMIT 5"));
                if (!questions.isEmpty()) {
                    return questions.stream().map(Question::getId).collect(Collectors.toList());
                }
            }
            // 保底
            List<Question> fallback = questionMapper.selectList(
                    new QueryWrapper<Question>()
                            .eq("is_deleted", 0)
                            .orderByDesc("id")
                            .last("LIMIT 3"));
            return fallback.stream().map(Question::getId).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取知识点[{}]关联题目失败", node.getName(), e);
            return Collections.emptyList();
        }
    }

    private String mapKnowledgeToCategory(String name) {
        Map<String, String> map = new HashMap<>();
        map.put("变量与数据类型", "数组"); map.put("运算符", "数组");
        map.put("条件判断", "数组"); map.put("循环结构", "数组");
        map.put("函数与方法", "数组"); map.put("数组", "数组");
        map.put("链表", "链表"); map.put("栈", "栈");
        map.put("队列", "栈"); map.put("哈希表", "数组");
        map.put("树", "树"); map.put("堆", "数组");
        map.put("图", "树"); map.put("时间复杂度", "数组");
        map.put("空间复杂度", "数组"); map.put("递归", "动态规划");
        map.put("冒泡排序", "数组"); map.put("选择排序", "数组");
        map.put("插入排序", "数组"); map.put("归并排序", "数组");
        map.put("快速排序", "数组"); map.put("线性搜索", "数组");
        map.put("二分搜索", "数组"); map.put("深度优先搜索(DFS)", "树");
        map.put("广度优先搜索(BFS)", "树"); map.put("动态规划", "动态规划");
        map.put("贪心算法", "动态规划"); map.put("回溯算法", "树");
        map.put("分治算法", "数组"); map.put("字符串", "字符串");
        map.put("字符串匹配", "字符串"); map.put("类与对象", "数组");
        map.put("封装", "数组"); map.put("继承", "数组");
        map.put("多态", "数组");
        return map.get(name);
    }

    /**
     * 阶段定义
     */
    private static class StageDef {
        final int order;
        final String stageName;
        final String description;
        final String category;        // 匹配节点的category字段
        final List<String> nodeNames; // 精确匹配节点名称

        StageDef(int order, String stageName, String description, String category) {
            this(order, stageName, description, category, null);
        }

        StageDef(int order, String stageName, String description, String category, List<String> nodeNames) {
            this.order = order;
            this.stageName = stageName;
            this.description = description;
            this.category = category;
            this.nodeNames = nodeNames;
        }

        boolean matches(KnowledgeNode node) {
            if (nodeNames != null) {
                return nodeNames.contains(node.getName());
            }
            if (category != null) {
                return category.equals(node.getCategory());
            }
            return false;
        }
    }
}
