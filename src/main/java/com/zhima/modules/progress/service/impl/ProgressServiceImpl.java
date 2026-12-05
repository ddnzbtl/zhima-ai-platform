package com.zhima.modules.progress.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhima.modules.question.mapper.QuestionMapper;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.progress.dto.ProgressStatsResponse;
import com.zhima.modules.progress.entity.LearningProgress;
import com.zhima.modules.progress.mapper.LearningProgressMapper;
import com.zhima.modules.progress.service.ProgressService;
import com.zhima.modules.submission.entity.Submission;
import com.zhima.modules.submission.mapper.SubmissionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressServiceImpl implements ProgressService {

    private final LearningProgressMapper progressMapper;
    private final SubmissionMapper submissionMapper;
    private final QuestionMapper questionMapper;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("MM-dd");

    @Override
    public ProgressStatsResponse getProgressStats(String userId) {
        ProgressStatsResponse response = new ProgressStatsResponse();

        // 获取所有提交记录
        QueryWrapper<Submission> subWrapper = new QueryWrapper<>();
        subWrapper.eq("user_id", userId);
        List<Submission> submissions = submissionMapper.selectList(subWrapper);

        // 统计总提交数和通过数
        int totalSub = submissions.size();
        long passCount = submissions.stream().filter(s -> "PASS".equals(s.getStatus())).count();
        response.setTotalQuestions(totalSub);
        response.setTotalCorrect((int) passCount);
        response.setOverallMastery(totalSub > 0 ? Math.round((double) passCount / totalSub * 10000.0) / 100.0 : 0);

        // 获取所有学习进度数据
        QueryWrapper<LearningProgress> progWrapper = new QueryWrapper<>();
        progWrapper.eq("user_id", userId);
        List<LearningProgress> progressList = progressMapper.selectList(progWrapper);

        // 按分类统计
        List<ProgressStatsResponse.CategoryProgress> categories = progressList.stream().map(p -> {
            ProgressStatsResponse.CategoryProgress cp = new ProgressStatsResponse.CategoryProgress();
            cp.setCategory(p.getCategory());
            cp.setTotal(p.getTotalQuestions() != null ? p.getTotalQuestions() : 0);
            cp.setCorrect(p.getCorrectCount() != null ? p.getCorrectCount() : 0);
            cp.setMastery(p.getMasteryLevel() != null ? p.getMasteryLevel() : 0);
            return cp;
        }).collect(Collectors.toList());

        // 如果没有进度数据，从提交记录中计算（关联题目表获取真实分类）
        if (categories.isEmpty() && !submissions.isEmpty()) {
            Map<String, long[]> categoryStats = new HashMap<>();
            for (Submission s : submissions) {
                String cat = "综合编程";
                if (s.getQuestionId() != null) {
                    Question q = questionMapper.selectById(s.getQuestionId());
                    if (q != null && q.getCategory() != null && !q.getCategory().isEmpty()) {
                        cat = q.getCategory();
                    }
                }
                categoryStats.computeIfAbsent(cat, k -> new long[2]);
                categoryStats.get(cat)[0]++;
                if ("PASS".equals(s.getStatus())) {
                    categoryStats.get(cat)[1]++;
                }
            }
            categories = categoryStats.entrySet().stream().map(e -> {
                ProgressStatsResponse.CategoryProgress cp = new ProgressStatsResponse.CategoryProgress();
                cp.setCategory(e.getKey());
                cp.setTotal((int) e.getValue()[0]);
                cp.setCorrect((int) e.getValue()[1]);
                cp.setMastery(e.getValue()[0] > 0 ? Math.round((double) e.getValue()[1] / e.getValue()[0] * 10000.0) / 100.0 : 0);
                return cp;
            }).collect(Collectors.toList());
        }

        // 如果还是没有数据，提供默认分类
        if (categories.isEmpty()) {
            String[] defaultCats = {"数组", "字符串", "动态规划", "链表", "栈", "树"};
            for (String cat : defaultCats) {
                ProgressStatsResponse.CategoryProgress cp = new ProgressStatsResponse.CategoryProgress();
                cp.setCategory(cat);
                cp.setTotal(0);
                cp.setCorrect(0);
                cp.setMastery(0);
                categories.add(cp);
            }
        }

        response.setCategories(categories);

        // 雷达图数据
        List<ProgressStatsResponse.RadarItem> radarData = categories.stream().map(c -> {
            ProgressStatsResponse.RadarItem item = new ProgressStatsResponse.RadarItem();
            item.setSubject(c.getCategory());
            item.setValue(c.getMastery());
            return item;
        }).collect(Collectors.toList());
        response.setRadarData(radarData);

        // 最近7天提交趋势
        List<ProgressStatsResponse.SubmissionTrend> trends = getRecentTrends(submissions);
        response.setRecentTrend(trends);

        return response;
    }

    private List<ProgressStatsResponse.SubmissionTrend> getRecentTrends(List<Submission> submissions) {
        List<ProgressStatsResponse.SubmissionTrend> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateStr = date.format(DTF);
            int total = 0;
            int passed = 0;
            for (Submission s : submissions) {
                if (s.getCreateTime() != null && s.getCreateTime().toLocalDate().equals(date)) {
                    total++;
                    if ("PASS".equals(s.getStatus())) passed++;
                }
            }
            ProgressStatsResponse.SubmissionTrend trend = new ProgressStatsResponse.SubmissionTrend();
            trend.setDate(dateStr);
            trend.setCount(total);
            trend.setPassCount(passed);
            trends.add(trend);
        }

        return trends;
    }

    @Override
    @Transactional
    public void updateProgress(String userId, String category, boolean passed) {
        QueryWrapper<LearningProgress> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("category", category);
        LearningProgress progress = progressMapper.selectOne(wrapper);

        if (progress == null) {
            progress = new LearningProgress();
            progress.setUserId(userId);
            progress.setCategory(category);
            progress.setTotalQuestions(1);
            progress.setCorrectCount(passed ? 1 : 0);
            progress.setMasteryLevel(passed ? 50.0 : 0.0);
            progress.setLastPracticeTime(LocalDateTime.now());
            progressMapper.insert(progress);
        } else {
            progress.setTotalQuestions((progress.getTotalQuestions() != null ? progress.getTotalQuestions() : 0) + 1);
            if (passed) {
                progress.setCorrectCount((progress.getCorrectCount() != null ? progress.getCorrectCount() : 0) + 1);
            }
            int total = progress.getTotalQuestions();
            int correct = progress.getCorrectCount() != null ? progress.getCorrectCount() : 0;
            double mastery = total > 0 ? Math.round((double) correct / total * 10000.0) / 100.0 : 0;
            progress.setMasteryLevel(mastery);
            progress.setLastPracticeTime(LocalDateTime.now());
            progressMapper.updateById(progress);
        }
    }
}
