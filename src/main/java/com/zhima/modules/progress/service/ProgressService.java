package com.zhima.modules.progress.service;

import com.zhima.modules.progress.dto.ProgressStatsResponse;

public interface ProgressService {

    /**
     * 获取学习进度统计
     */
    ProgressStatsResponse getProgressStats(String userId);

    /**
     * 更新学习进度（提交代码后调用）
     */
    void updateProgress(String userId, String category, boolean passed);
}
