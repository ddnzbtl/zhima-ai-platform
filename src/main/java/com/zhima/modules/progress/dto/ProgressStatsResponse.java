package com.zhima.modules.progress.dto;

import lombok.Data;
import java.util.List;

@Data
public class ProgressStatsResponse {
    private int totalQuestions;
    private int totalCorrect;
    private double overallMastery;
    private List<CategoryProgress> categories;
    private List<RadarItem> radarData;
    private List<SubmissionTrend> recentTrend;

    @Data
    public static class CategoryProgress {
        private String category;
        private int total;
        private int correct;
        private double mastery;
    }

    @Data
    public static class RadarItem {
        private String subject;
        private double value;
    }

    @Data
    public static class SubmissionTrend {
        private String date;
        private int count;
        private int passCount;
    }
}
