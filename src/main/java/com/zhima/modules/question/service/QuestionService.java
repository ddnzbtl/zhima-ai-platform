package com.zhima.modules.question.service;

import com.zhima.modules.question.dto.QuestionListResponse;
import com.zhima.modules.question.entity.Question;

public interface QuestionService {

    /**
     * 分页获取题目列表
     */
    QuestionListResponse listQuestions(int page, int size, String difficulty, String difficultyCn,
                                        String category, String problemType, String keyword);

    /**
     * 获取题目详情
     */
    Question getQuestionDetail(Long id);

    /**
     * 根据语言获取代码模板
     */
    String getTemplateByLanguage(Long id, String language);

    /**
     * 添加题目（管理员）
     */
    void addQuestion(Question question);

    /**
     * 更新题目（管理员）
     */
    void updateQuestion(Question question);

    /**
     * 删除题目（管理员）
     */
    void deleteQuestion(Long id);

    /**
     * 获取所有分类
     */
    java.util.List<String> listCategories();

    /**
     * 获取所有题目类型
     */
    java.util.List<String> listProblemTypes();
}
