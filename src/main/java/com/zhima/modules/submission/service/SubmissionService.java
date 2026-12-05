package com.zhima.modules.submission.service;

import com.zhima.modules.submission.dto.SubmitRequest;
import com.zhima.modules.submission.dto.SubmissionListResponse;
import com.zhima.modules.submission.entity.Submission;

public interface SubmissionService {

    /**
     * 提交代码
     */
    Submission submit(String userId, SubmitRequest request);

    /**
     * 分页获取提交记录
     */
    SubmissionListResponse listSubmissions(int page, int size, String userId, Long questionId);

    /**
     * 获取用户对某题的最新提交（含完整代码）
     */
    Submission getLatestSubmission(String userId, Long questionId);

    /**
     * 判断用户是否已通过某道题目（存在 PASS 记录）
     */
    boolean hasPassedSubmission(String userId, Long questionId);
}
