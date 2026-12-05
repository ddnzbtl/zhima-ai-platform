package com.zhima.modules.question.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.question.dto.QuestionListResponse;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.mapper.QuestionMapper;
import com.zhima.modules.question.service.QuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionMapper questionMapper;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public QuestionListResponse listQuestions(int page, int size, String difficulty, String difficultyCn,
                                               String category, String problemType, String keyword) {
        QueryWrapper<Question> wrapper = new QueryWrapper<>();
        if (difficulty != null && !difficulty.isEmpty()) {
            wrapper.eq("difficulty", difficulty);
        }
        if (difficultyCn != null && !difficultyCn.isEmpty()) {
            wrapper.eq("difficulty_cn", difficultyCn);
        }
        if (category != null && !category.isEmpty()) {
            wrapper.eq("category", category);
        }
        if (problemType != null && !problemType.isEmpty()) {
            wrapper.eq("problem_type", problemType);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like("title", keyword).or().like("tags", keyword));
        }
        wrapper.orderByDesc("create_time");

        Page<Question> pageResult = questionMapper.selectPage(new Page<>(page, size), wrapper);

        List<QuestionListResponse.QuestionDTO> records = pageResult.getRecords().stream().map(q -> {
            QuestionListResponse.QuestionDTO dto = new QuestionListResponse.QuestionDTO();
            dto.setId(q.getId());
            dto.setTitle(q.getTitle());
            dto.setDescription(q.getDescription());
            dto.setDifficulty(q.getDifficulty());
            dto.setDifficultyCn(q.getDifficultyCn());
            dto.setCategory(q.getCategory());
            dto.setTags(q.getTags());
            dto.setLanguage(q.getLanguage());
            dto.setProblemType(q.getProblemType());
            dto.setTemplateCode(q.getTemplateCode());
            dto.setAcceptCount(q.getAcceptCount());
            dto.setSubmitCount(q.getSubmitCount());
            // 计算通过率
            if (q.getSubmitCount() != null && q.getSubmitCount() > 0) {
                dto.setPassRate(Math.round((double) q.getAcceptCount() / q.getSubmitCount() * 10000.0) / 100.0);
            } else {
                dto.setPassRate(0.0);
            }
            dto.setCreateTime(q.getCreateTime() != null ? q.getCreateTime().format(DTF) : null);
            return dto;
        }).collect(Collectors.toList());

        QuestionListResponse response = new QuestionListResponse();
        response.setTotal(pageResult.getTotal());
        response.setPage(page);
        response.setSize(size);
        response.setRecords(records);
        return response;
    }

    @Override
    public Question getQuestionDetail(Long id) {
        return questionMapper.selectById(id);
    }

    @Override
    public String getTemplateByLanguage(Long id, String language) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            return "";
        }

        if (question.getLanguage() != null && question.getLanguage().equalsIgnoreCase(language)) {
            return question.getTemplateCode() != null ? question.getTemplateCode() : getDefaultTemplate(language);
        }

        return getDefaultTemplate(language);
    }

    @Override
    public void addQuestion(Question question) {
        question.setAcceptCount(0);
        question.setSubmitCount(0);
        if (question.getDifficultyCn() == null) {
            question.setDifficultyCn(difficultyToCn(question.getDifficulty()));
        }
        questionMapper.insert(question);
    }

    @Override
    public void updateQuestion(Question question) {
        questionMapper.updateById(question);
    }

    @Override
    public void deleteQuestion(Long id) {
        questionMapper.deleteById(id);
    }

    @Override
    public java.util.List<String> listCategories() {
        return questionMapper.selectList(null).stream()
                .map(Question::getCategory)
                .filter(c -> c != null && !c.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public java.util.List<String> listProblemTypes() {
        QueryWrapper<Question> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT problem_type");
        return questionMapper.selectList(wrapper).stream()
                .map(Question::getProblemType)
                .filter(t -> t != null && !t.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    private String difficultyToCn(String difficulty) {
        if (difficulty == null) return "简单";
        switch (difficulty.toUpperCase()) {
            case "MEDIUM": return "中等";
            case "HARD": return "困难";
            default: return "简单";
        }
    }

    private String getDefaultTemplate(String language) {
        Map<String, String> templates = Map.of(
            "java", "public class Main {\n    public static void main(String[] args) {\n        // 在这里编写你的 Java 代码\n        System.out.println(\"Hello, World!\");\n    }\n}",
            "python", "# 在这里编写你的 Python 代码\ndef main():\n    print(\"Hello, World!\")\n\nif __name__ == \"__main__\":\n    main()",
            "javascript", "// 在这里编写你的 JavaScript 代码\nfunction main() {\n    console.log(\"Hello, World!\");\n}\n\nmain();",
            "typescript", "// 在这里编写你的 TypeScript 代码\nfunction main(): void {\n    console.log(\"Hello, World!\");\n}\n\nmain();",
            "cpp", "#include <iostream>\nusing namespace std;\n\nint main() {\n    // 在这里编写你的 C++ 代码\n    cout << \"Hello, World!\" << endl;\n    return 0;\n}",
            "c", "#include <stdio.h>\n\nint main() {\n    // 在这里编写你的 C 代码\n    printf(\"Hello, World!\\n\");\n    return 0;\n}",
            "go", "package main\n\nimport \"fmt\"\n\nfunc main() {\n    // 在这里编写你的 Go 代码\n    fmt.Println(\"Hello, World!\")\n}",
            "rust", "fn main() {\n    // 在这里编写你的 Rust 代码\n    println!(\"Hello, World!\");\n}"
        );
        return templates.getOrDefault(language, "// 请在此编写代码");
    }
}
