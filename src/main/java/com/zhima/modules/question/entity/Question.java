package com.zhima.modules.question.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    /** 题目描述（含输入/输出说明、示例、约束等 Markdown 内容） */
    private String description;

    /** 难度英文: EASY / MEDIUM / HARD */
    private String difficulty;

    /** 难度中文: 简单 / 中等 / 困难 */
    private String difficultyCn;

    /** 分类: 数组/字符串/动态规划等 */
    private String category;

    /** 标签: 逗号分隔 */
    private String tags;

    /** 关联的知识点ID，逗号分隔 */
    private String knowledgeIds;

    /** 编程语言: java/python/javascript 等 */
    private String language;

    /** 题目类型: CODE_COMPLETION(补全代码) / OUTPUT_PREDICTION(输出预测) / DEBUG(调试找错) / FILL_BLANK(填空题) */
    private String problemType;

    /** 代码模板 */
    private String templateCode;

    /** 参考答案 */
    private String answerCode;

    /** 测试用例 JSON: [{"name":"示例1","input":"输入","expected":"期望输出","actualOutput":""}] */
    private String testCases;

    /** 题目提示（AI 生成的解题思路） */
    private String hints;

    /** 题目解析（详细题解） */
    private String explanation;

    /** 通过次数 */
    private Integer acceptCount;

    /** 提交次数 */
    private Integer submitCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}
