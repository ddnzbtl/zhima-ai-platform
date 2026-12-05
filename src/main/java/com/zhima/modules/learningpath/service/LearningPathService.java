package com.zhima.modules.learningpath.service;

import com.zhima.modules.learningpath.dto.LearningPathResponse;

public interface LearningPathService {
    /**
     * 获取个性化学习路径
     */
    LearningPathResponse recommendLearningPath(String userId);
}
