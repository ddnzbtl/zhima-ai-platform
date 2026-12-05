-- AI学习助手 数据库表结构

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id INT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码(SHA-256)',
    role VARCHAR(20) DEFAULT 'STUDENT' COMMENT '角色 STUDENT/TEACHER/ADMIN',
    email VARCHAR(100) COMMENT '邮箱'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- AI会话功能数据库表结构

-- 会话表
CREATE TABLE IF NOT EXISTS chat_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    session_id VARCHAR(64) NOT NULL UNIQUE COMMENT '会话ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    title VARCHAR(200) COMMENT '会话标题',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除 0-未删除 1-已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_session_id (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话会话表';

-- 对话消息表
CREATE TABLE IF NOT EXISTS chat_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    session_id VARCHAR(64) NOT NULL COMMENT '会话ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    role VARCHAR(20) NOT NULL COMMENT '角色 user-用户 assistant-AI',
    message TEXT NOT NULL COMMENT '消息内容',
    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '消息时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除 0-未删除 1-已删除',
    INDEX idx_session_id (session_id),
    INDEX idx_user_id (user_id),
    INDEX idx_timestamp (timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话消息表';

-- 代码执行记录表
CREATE TABLE IF NOT EXISTS code_execution (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    execution_id VARCHAR(64) NOT NULL UNIQUE COMMENT '执行ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    language VARCHAR(20) NOT NULL COMMENT '编程语言',
    code TEXT NOT NULL COMMENT '代码内容',
    input TEXT COMMENT '输入数据',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态 PENDING/RUNNING/SUCCESS/FAILED/TIMEOUT',
    output TEXT COMMENT '输出内容',
    error TEXT COMMENT '错误信息',
    execution_time BIGINT COMMENT '执行耗时(ms)',
    memory_usage BIGINT COMMENT '内存使用(KB)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_execution_id (execution_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代码执行记录表';

-- ==================== 学习闭环 数据库表结构 ====================

-- 题库表
CREATE TABLE IF NOT EXISTS question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '题目ID',
    title VARCHAR(500) NOT NULL COMMENT '题目标题',
    description TEXT COMMENT '题目描述（含输入输出说明、示例、约束）',
    difficulty VARCHAR(20) NOT NULL DEFAULT 'EASY' COMMENT '难度英文: EASY/MEDIUM/HARD',
    difficulty_cn VARCHAR(20) DEFAULT '简单' COMMENT '难度中文: 简单/中等/困难',
    category VARCHAR(100) COMMENT '知识点分类',
    tags VARCHAR(500) COMMENT '标签 逗号分隔',
    knowledge_ids VARCHAR(500) COMMENT '关联知识点ID 逗号分隔',
    language VARCHAR(50) COMMENT '编程语言',
    problem_type VARCHAR(50) DEFAULT 'CODE_COMPLETION' COMMENT '题目类型: CODE_COMPLETION/OUTPUT_PREDICTION/DEBUG/FILL_BLANK',
    template_code TEXT COMMENT '模板代码',
    answer_code TEXT COMMENT '参考答案',
    test_cases TEXT COMMENT '测试用例 JSON格式 [{"name":"","input":"","expected":""}]',
    hints TEXT COMMENT '题目提示',
    explanation TEXT COMMENT '详细题解',
    accept_count INT DEFAULT 0 COMMENT '通过次数',
    submit_count INT DEFAULT 0 COMMENT '提交次数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除 0-未删除 1-已删除',
    INDEX idx_difficulty (difficulty),
    INDEX idx_difficulty_cn (difficulty_cn),
    INDEX idx_category (category),
    INDEX idx_problem_type (problem_type),
    INDEX idx_language (language)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库表';

-- 提交记录表
CREATE TABLE IF NOT EXISTS submission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '提交ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    code TEXT NOT NULL COMMENT '提交代码',
    language VARCHAR(20) COMMENT '编程语言',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态 PENDING/PASS/FAIL/ERROR',
    score INT DEFAULT 0 COMMENT '得分',
    output TEXT COMMENT '输出内容',
    error TEXT COMMENT '错误信息',
    execution_time BIGINT COMMENT '执行耗时(ms)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    INDEX idx_user_id (user_id),
    INDEX idx_question_id (question_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提交记录表';

-- 错题本/收藏夹表
CREATE TABLE IF NOT EXISTS favorite (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    type VARCHAR(20) NOT NULL COMMENT '类型 FAVORITE-收藏 WRONG-错题',
    notes TEXT COMMENT '笔记',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_question_type (user_id, question_id, type),
    INDEX idx_user_id (user_id),
    INDEX idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='错题本/收藏夹表';

-- 学习进度统计表
CREATE TABLE IF NOT EXISTS learning_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    category VARCHAR(100) NOT NULL COMMENT '知识点分类',
    total_questions INT DEFAULT 0 COMMENT '总做题数',
    correct_count INT DEFAULT 0 COMMENT '正确数',
    mastery_level DOUBLE DEFAULT 0 COMMENT '掌握度 0-100',
    last_practice_time DATETIME COMMENT '最后练习时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_category (user_id, category),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习进度统计表';

-- ==================== 知识图谱 数据库表结构 ====================

-- 知识点节点表
CREATE TABLE IF NOT EXISTS knowledge_node (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '知识点ID',
    name VARCHAR(100) NOT NULL COMMENT '知识点名称',
    description TEXT COMMENT '知识点描述',
    category VARCHAR(50) COMMENT '分类: basic/structure/algorithm/sort/search/advanced/string/oop',
    difficulty INT DEFAULT 1 COMMENT '难度等级 1-5',
    icon VARCHAR(50) COMMENT '图标标识',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_name (name),
    INDEX idx_category (category),
    INDEX idx_difficulty (difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点节点表';

-- 知识点关系表
CREATE TABLE IF NOT EXISTS knowledge_relation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关系ID',
    source_id BIGINT NOT NULL COMMENT '源知识点ID',
    target_id BIGINT NOT NULL COMMENT '目标知识点ID',
    relation_type VARCHAR(30) NOT NULL COMMENT '关系类型: PREREQUISITE-前置依赖/PARENT-父子关系/RELATED-关联',
    description VARCHAR(200) COMMENT '关系描述',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_source (source_id),
    INDEX idx_target (target_id),
    UNIQUE KEY uk_source_target_type (source_id, target_id, relation_type),
    FOREIGN KEY (source_id) REFERENCES knowledge_node(id) ON DELETE CASCADE,
    FOREIGN KEY (target_id) REFERENCES knowledge_node(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点关系表';

-- 用户知识点掌握度表
CREATE TABLE IF NOT EXISTS user_knowledge_mastery (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    knowledge_id BIGINT NOT NULL COMMENT '知识点ID',
    total_attempts INT DEFAULT 0 COMMENT '尝试总次数',
    correct_attempts INT DEFAULT 0 COMMENT '正确次数',
    mastery_level DOUBLE DEFAULT 0 COMMENT '掌握度 0-100',
    last_practice_time DATETIME COMMENT '最后练习时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_knowledge (user_id, knowledge_id),
    INDEX idx_user_id (user_id),
    INDEX idx_mastery_level (mastery_level),
    FOREIGN KEY (knowledge_id) REFERENCES knowledge_node(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户知识点掌握度表';

-- 插入初始题库数据
INSERT IGNORE INTO question (title, description, difficulty, category, tags, language, template_code, answer_code, test_cases) VALUES
('两数之和', '给定一个整数数组nums和一个整数目标值target，请你在该数组中找出和为目标值target的那两个整数，并返回它们的数组下标。', 'EASY', '数组', '数组,哈希表', 'java', 'class Solution {\n    public int[] twoSum(int[] nums, int target) {\n        // 请在此编写代码\n        return null;\n    }\n}', 'import java.util.*;\nclass Solution {\n    public int[] twoSum(int[] nums, int target) {\n        Map<Integer, Integer> map = new HashMap<>();\n        for (int i = 0; i < nums.length; i++) {\n            int complement = target - nums[i];\n            if (map.containsKey(complement)) {\n                return new int[]{map.get(complement), i};\n            }\n            map.put(nums[i], i);\n        }\n        return new int[0];\n    }\n}', '[{"input":"[2,7,11,15]\\n9","expected":"[0,1]"},{"input":"[3,2,4]\\n6","expected":"[1,2]"}]'),
('反转链表', '给你单链表的头节点head，请你反转链表，并返回反转后的链表。', 'EASY', '链表', '链表,递归', 'java', 'class ListNode {\n    int val;\n    ListNode next;\n    ListNode(int x) { val = x; }\n}\nclass Solution {\n    public ListNode reverseList(ListNode head) {\n        // 请在此编写代码\n        return null;\n    }\n}', 'class Solution {\n    public ListNode reverseList(ListNode head) {\n        ListNode prev = null;\n        ListNode curr = head;\n        while (curr != null) {\n            ListNode next = curr.next;\n            curr.next = prev;\n            prev = curr;\n            curr = next;\n        }\n        return prev;\n    }\n}', '[{"input":"[1,2,3,4,5]","expected":"[5,4,3,2,1]"},{"input":"[1,2]","expected":"[2,1]"}]'),
('最长公共前缀', '编写一个函数来查找字符串数组中的最长公共前缀。如果不存在公共前缀，返回空字符串""。', 'EASY', '字符串', '字符串', 'java', 'class Solution {\n    public String longestCommonPrefix(String[] strs) {\n        // 请在此编写代码\n        return null;\n    }\n}', 'class Solution {\n    public String longestCommonPrefix(String[] strs) {\n        if (strs == null || strs.length == 0) return "";\n        String prefix = strs[0];\n        for (int i = 1; i < strs.length; i++) {\n            while (strs[i].indexOf(prefix) != 0) {\n                prefix = prefix.substring(0, prefix.length() - 1);\n                if (prefix.isEmpty()) return "";\n            }\n        }\n        return prefix;\n    }\n}', '[{"input":"[\\"flower\\",\\"flow\\",\\"flight\\"]","expected":"fl"},{"input":"[\\"dog\\",\\"racecar\\",\\"car\\"]","expected":""}]'),
('爬楼梯', '假设你正在爬楼梯。需要n阶你才能到达楼顶。每次你可以爬1或2个台阶。你有多少种不同的方法可以爬到楼顶呢？', 'EASY', '动态规划', '动态规划,递归', 'java', 'class Solution {\n    public int climbStairs(int n) {\n        // 请在此编写代码\n        return 0;\n    }\n}', 'class Solution {\n    public int climbStairs(int n) {\n        if (n <= 2) return n;\n        int[] dp = new int[n + 1];\n        dp[1] = 1;\n        dp[2] = 2;\n        for (int i = 3; i <= n; i++) {\n            dp[i] = dp[i - 1] + dp[i - 2];\n        }\n        return dp[n];\n    }\n}', '[{"input":"2","expected":"2"},{"input":"3","expected":"3"},{"input":"5","expected":"8"}]'),
('有效的括号', '给定一个只包括( ) { } [ ]的字符串s，判断字符串是否有效。有效字符串需满足：左括号必须用相同类型的右括号闭合，左括号必须以正确的顺序闭合。', 'EASY', '栈', '栈,字符串', 'java', 'class Solution {\n    public boolean isValid(String s) {\n        // 请在此编写代码\n        return false;\n    }\n}', 'import java.util.*;\nclass Solution {\n    public boolean isValid(String s) {\n        Stack<Character> stack = new Stack<>();\n        for (char c : s.toCharArray()) {\n            if (c == \"(\" || c == \"{\" || c == \"[\") {\n                stack.push(c);\n            } else {\n                if (stack.isEmpty()) return false;\n                char top = stack.pop();\n                if (c == \")\" && top != \"(\") return false;\n                if (c == \"}\" && top != \"{\") return false;\n                if (c == \"]\" && top != \"[\") return false;\n            }\n        }\n        return stack.isEmpty();\n    }\n}', '[{"input":"()","expected":"true"},{"input":"()[]{}","expected":"true"},{"input":"(]","expected":"false"}]'),
('二分查找', '给定一个n个元素有序的（升序）整型数组nums和一个目标值target，写一个函数搜索nums中的target，如果目标值存在返回下标，否则返回-1。', 'EASY', '数组', '数组,二分查找', 'java', 'class Solution {\n    public int search(int[] nums, int target) {\n        // 请在此编写代码\n        return -1;\n    }\n}', 'class Solution {\n    public int search(int[] nums, int target) {\n        int left = 0, right = nums.length - 1;\n        while (left <= right) {\n            int mid = left + (right - left) / 2;\n            if (nums[mid] == target) return mid;\n            else if (nums[mid] < target) left = mid + 1;\n            else right = mid - 1;\n        }\n        return -1;\n    }\n}', '[{"input":"[-1,0,3,5,9,12]\\n9","expected":"4"},{"input":"[-1,0,3,5,9,12]\\n2","expected":"-1"}]'),
('最大子数组和', '给你一个整数数组nums，请你找出一个具有最大和的连续子数组（子数组最少包含一个元素），返回其最大和。', 'MEDIUM', '动态规划', '动态规划,数组,分治', 'java', 'class Solution {\n    public int maxSubArray(int[] nums) {\n        // 请在此编写代码\n        return 0;\n    }\n}', 'class Solution {\n    public int maxSubArray(int[] nums) {\n        int maxSum = nums[0];\n        int curSum = nums[0];\n        for (int i = 1; i < nums.length; i++) {\n            curSum = Math.max(nums[i], curSum + nums[i]);\n            maxSum = Math.max(maxSum, curSum);\n        }\n        return maxSum;\n    }\n}', '[{"input":"[-2,1,-3,4,-1,2,1,-5,4]","expected":"6"},{"input":"[1]","expected":"1"}]'),
('合并两个有序链表', '将两个升序链表合并为一个新的升序链表并返回。新链表是通过拼接给定的两个链表的所有节点组成的。', 'EASY', '链表', '链表,递归', 'java', 'class Solution {\n    public ListNode mergeTwoLists(ListNode l1, ListNode l2) {\n        // 请在此编写代码\n        return null;\n    }\n}', 'class Solution {\n    public ListNode mergeTwoLists(ListNode l1, ListNode l2) {\n        if (l1 == null) return l2;\n        if (l2 == null) return l1;\n        if (l1.val < l2.val) {\n            l1.next = mergeTwoLists(l1.next, l2);\n            return l1;\n        } else {\n            l2.next = mergeTwoLists(l1, l2.next);\n            return l2;\n        }\n    }\n}', '[{"input":"[1,2,4]\\n[1,3,4]","expected":"[1,1,2,3,4,4]"},{"input":"[]\\n[0]","expected":"[0]"}]'),
('三数之和', '给你一个包含n个整数的数组nums，判断nums中是否存在三个元素a，b，c，使得a+b+c=0？请你找出所有和为0且不重复的三元组。', 'MEDIUM', '数组', '数组,双指针,排序', 'java', 'class Solution {\n    public List<List<Integer>> threeSum(int[] nums) {\n        // 请在此编写代码\n        return null;\n    }\n}', 'import java.util.*;\nclass Solution {\n    public List<List<Integer>> threeSum(int[] nums) {\n        List<List<Integer>> result = new ArrayList<>();\n        Arrays.sort(nums);\n        for (int i = 0; i < nums.length - 2; i++) {\n            if (i > 0 && nums[i] == nums[i - 1]) continue;\n            int left = i + 1, right = nums.length - 1;\n            while (left < right) {\n                int sum = nums[i] + nums[left] + nums[right];\n                if (sum == 0) {\n                    result.add(Arrays.asList(nums[i], nums[left], nums[right]));\n                    while (left < right && nums[left] == nums[left + 1]) left++;\n                    while (left < right && nums[right] == nums[right - 1]) right--;\n                    left++; right--;\n                } else if (sum < 0) left++;\n                else right--;\n            }\n        }\n        return result;\n    }\n}', '[{"input":"[-1,0,1,2,-1,-4]","expected":"[[-1,-1,2],[-1,0,1]]"},{"input":"[0,1,1]","expected":"[]"}]'),
('二叉树的层序遍历', '给你二叉树的根节点root，返回其节点值的层序遍历。（即逐层地，从左到右访问所有节点）。', 'MEDIUM', '树', '树,BFS,队列', 'java', 'class Solution {\n    public List<List<Integer>> levelOrder(TreeNode root) {\n        // 请在此编写代码\n        return null;\n    }\n}', 'import java.util.*;\nclass Solution {\n    public List<List<Integer>> levelOrder(TreeNode root) {\n        List<List<Integer>> result = new ArrayList<>();\n        if (root == null) return result;\n        Queue<TreeNode> queue = new LinkedList<>();\n        queue.offer(root);\n        while (!queue.isEmpty()) {\n            int size = queue.size();\n            List<Integer> level = new ArrayList<>();\n            for (int i = 0; i < size; i++) {\n                TreeNode node = queue.poll();\n                level.add(node.val);\n                if (node.left != null) queue.offer(node.left);\n                if (node.right != null) queue.offer(node.right);\n            }\n            result.add(level);\n        }\n        return result;\n    }\n}', '[{"input":"[3,9,20,null,null,15,7]","expected":"[[3],[9,20],[15,7]]"}]'),
('斐波那契数列', '写一个函数，输入n，求斐波那契（Fibonacci）数列的第n项。F(0)=0, F(1)=1, F(N)=F(N-1)+F(N-2)。', 'EASY', '动态规划', '动态规划,递归,记忆化搜索', 'java', 'class Solution {\n    public int fib(int n) {\n        // 请在此编写代码\n        return 0;\n    }\n}', 'class Solution {\n    public int fib(int n) {\n        if (n <= 1) return n;\n        int a = 0, b = 1;\n        for (int i = 2; i <= n; i++) {\n            int sum = a + b;\n            a = b;\n            b = sum;\n        }\n        return b;\n    }\n}', '[{"input":"2","expected":"1"},{"input":"5","expected":"5"},{"input":"10","expected":"55"}]'),
('字符串转换整数 (atoi)', '请实现一个atoi函数，使其能将字符串转换成整数。首先，该函数会根据需要丢弃无用的开头空格字符，直到寻找到第一个非空格的字符为止。', 'MEDIUM', '字符串', '字符串,数学,状态机', 'java', 'class Solution {\n    public int myAtoi(String s) {\n        // 请在此编写代码\n        return 0;\n    }\n}', 'class Solution {\n    public int myAtoi(String s) {\n        int i = 0, n = s.length();\n        while (i < n && s.charAt(i) == \" \") i++;\n        if (i == n) return 0;\n        int sign = 1;\n        if (s.charAt(i) == \"+\" || s.charAt(i) == \"-\") {\n            sign = s.charAt(i) == \"+\" ? 1 : -1;\n            i++;\n        }\n        long result = 0;\n        while (i < n && Character.isDigit(s.charAt(i))) {\n            result = result * 10 + (s.charAt(i) - \"0\");\n            if (sign * result > Integer.MAX_VALUE) return Integer.MAX_VALUE;\n            if (sign * result < Integer.MIN_VALUE) return Integer.MIN_VALUE;\n            i++;\n        }\n        return (int)(sign * result);\n    }\n}', '[{"input":"42","expected":"42"},{"input":"   -42","expected":"-42"},{"input":"4193 with words","expected":"4193"}]')
;

-- ==================== 知识图谱初始化数据 ====================

-- 插入知识点节点
INSERT IGNORE INTO knowledge_node (name, description, category, difficulty, icon, sort_order) VALUES
-- 编程基础
('编程基础', '编程入门基础知识体系', 'basic', 1, '📚', 1),
('变量与数据类型', '变量的定义、基本数据类型、类型转换', 'basic', 1, '🔤', 2),
('运算符', '算术、比较、逻辑、赋值运算符', 'basic', 1, '🔢', 3),
('条件判断', 'if/else、switch等条件控制结构', 'basic', 1, '🔀', 4),
('循环结构', 'for、while、do-while循环', 'basic', 1, '🔄', 5),
('函数与方法', '函数的定义、参数传递、返回值', 'basic', 2, '⚙️', 6),
-- 数据结构
('数据结构', '常见数据结构的组织方式与特点', 'structure', 2, '🗂️', 7),
('数组', '数组的定义、遍历、常见操作', 'structure', 1, '📊', 8),
('链表', '单/双链表、链表的增删改查', 'structure', 2, '🔗', 9),
('栈', '栈的定义、入栈出栈操作、应用场景', 'structure', 2, '📚', 10),
('队列', '队列的定义、入队出队、循环队列', 'structure', 2, '🚶', 11),
('哈希表', '哈希表原理、冲突解决、HashMap实现', 'structure', 3, '🔑', 12),
('树', '二叉树、二叉搜索树、树的遍历', 'structure', 3, '🌳', 13),
('堆', '最大堆/最小堆、堆排序基础', 'structure', 3, '⛰️', 14),
('图', '图的表示、邻接矩阵/邻接表', 'structure', 4, '🕸️', 15),
-- 算法基础
('算法基础', '算法分析与设计基础知识', 'algorithm', 2, '🧮', 16),
('时间复杂度', '大O表示法、常见复杂度分析', 'algorithm', 2, '⏱️', 17),
('空间复杂度', '内存消耗分析与优化', 'algorithm', 2, '💾', 18),
('递归', '递归思想、递归与迭代转换', 'algorithm', 2, '♻️', 19),
-- 排序算法
('排序算法', '常见排序算法的原理与实现', 'sort', 2, '📋', 20),
('冒泡排序', '冒泡排序原理与优化', 'sort', 1, '🫧', 21),
('选择排序', '选择排序原理与实现', 'sort', 1, '🎯', 22),
('插入排序', '插入排序原理与实现', 'sort', 1, '📥', 23),
('归并排序', '归并排序的分治思想与实现', 'sort', 3, '🔄', 24),
('快速排序', '快速排序的分治思想与实现', 'sort', 3, '⚡', 25),
-- 搜索算法
('搜索算法', '常见搜索算法的原理与实现', 'search', 2, '🔍', 26),
('线性搜索', '线性遍历搜索', 'search', 1, '➡️', 27),
('二分搜索', '二分搜索原理与变体', 'search', 2, '↔️', 28),
('深度优先搜索(DFS)', 'DFS原理与递归/迭代实现', 'search', 3, '⬇️', 29),
('广度优先搜索(BFS)', 'BFS原理与队列实现', 'search', 3, '➡️', 30),
-- 高级算法
('高级算法', '进阶算法思想与方法', 'advanced', 3, '🚀', 31),
('动态规划', 'DP思想、状态转移方程、常见DP问题', 'advanced', 4, '📐', 32),
('贪心算法', '贪心思想与最优子结构', 'advanced', 3, '💎', 33),
('回溯算法', '回溯思想与剪枝优化', 'advanced', 4, '↩️', 34),
('分治算法', '分治思想与经典应用', 'advanced', 3, '✂️', 35),
-- 字符串
('字符串', '字符串处理与匹配算法', 'string', 1, '📝', 36),
('字符串匹配', 'KMP、BM等字符串匹配算法', 'string', 3, '🎯', 37),
-- 面向对象
('面向对象', '面向对象编程思想与三大特性', 'oop', 2, '🧩', 38),
('类与对象', '类的定义、对象创建、构造方法', 'oop', 2, '📦', 39),
('封装', '访问控制、getter/setter', 'oop', 2, '🔒', 40),
('继承', '继承机制、super关键字、方法重写', 'oop', 2, '🧬', 41),
('多态', '多态实现、接口与抽象类', 'oop', 3, '🔀', 42);

-- 插入知识点关系
INSERT IGNORE INTO knowledge_relation (source_id, target_id, relation_type, description) VALUES
-- 编程基础包含关系
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='变量与数据类型'), 'PARENT', '基础包含'),
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='运算符'), 'PARENT', '基础包含'),
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='条件判断'), 'PARENT', '基础包含'),
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='循环结构'), 'PARENT', '基础包含'),
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='函数与方法'), 'PARENT', '基础包含'),
-- 数据结构包含关系
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='数组'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='链表'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='栈'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='队列'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='哈希表'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='树'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='堆'), 'PARENT', '数据结构包含'),
((SELECT id FROM knowledge_node WHERE name='数据结构'), (SELECT id FROM knowledge_node WHERE name='图'), 'PARENT', '数据结构包含'),
-- 算法基础包含关系
((SELECT id FROM knowledge_node WHERE name='算法基础'), (SELECT id FROM knowledge_node WHERE name='时间复杂度'), 'PARENT', '算法基础包含'),
((SELECT id FROM knowledge_node WHERE name='算法基础'), (SELECT id FROM knowledge_node WHERE name='空间复杂度'), 'PARENT', '算法基础包含'),
((SELECT id FROM knowledge_node WHERE name='算法基础'), (SELECT id FROM knowledge_node WHERE name='递归'), 'PARENT', '算法基础包含'),
-- 排序算法包含关系
((SELECT id FROM knowledge_node WHERE name='排序算法'), (SELECT id FROM knowledge_node WHERE name='冒泡排序'), 'PARENT', '排序算法包含'),
((SELECT id FROM knowledge_node WHERE name='排序算法'), (SELECT id FROM knowledge_node WHERE name='选择排序'), 'PARENT', '排序算法包含'),
((SELECT id FROM knowledge_node WHERE name='排序算法'), (SELECT id FROM knowledge_node WHERE name='插入排序'), 'PARENT', '排序算法包含'),
((SELECT id FROM knowledge_node WHERE name='排序算法'), (SELECT id FROM knowledge_node WHERE name='归并排序'), 'PARENT', '排序算法包含'),
((SELECT id FROM knowledge_node WHERE name='排序算法'), (SELECT id FROM knowledge_node WHERE name='快速排序'), 'PARENT', '排序算法包含'),
-- 搜索算法包含关系
((SELECT id FROM knowledge_node WHERE name='搜索算法'), (SELECT id FROM knowledge_node WHERE name='线性搜索'), 'PARENT', '搜索算法包含'),
((SELECT id FROM knowledge_node WHERE name='搜索算法'), (SELECT id FROM knowledge_node WHERE name='二分搜索'), 'PARENT', '搜索算法包含'),
((SELECT id FROM knowledge_node WHERE name='搜索算法'), (SELECT id FROM knowledge_node WHERE name='深度优先搜索(DFS)'), 'PARENT', '搜索算法包含'),
((SELECT id FROM knowledge_node WHERE name='搜索算法'), (SELECT id FROM knowledge_node WHERE name='广度优先搜索(BFS)'), 'PARENT', '搜索算法包含'),
-- 高级算法包含关系
((SELECT id FROM knowledge_node WHERE name='高级算法'), (SELECT id FROM knowledge_node WHERE name='动态规划'), 'PARENT', '高级算法包含'),
((SELECT id FROM knowledge_node WHERE name='高级算法'), (SELECT id FROM knowledge_node WHERE name='贪心算法'), 'PARENT', '高级算法包含'),
((SELECT id FROM knowledge_node WHERE name='高级算法'), (SELECT id FROM knowledge_node WHERE name='回溯算法'), 'PARENT', '高级算法包含'),
((SELECT id FROM knowledge_node WHERE name='高级算法'), (SELECT id FROM knowledge_node WHERE name='分治算法'), 'PARENT', '高级算法包含'),
-- 面向对象包含关系
((SELECT id FROM knowledge_node WHERE name='面向对象'), (SELECT id FROM knowledge_node WHERE name='类与对象'), 'PARENT', '面向对象包含'),
((SELECT id FROM knowledge_node WHERE name='面向对象'), (SELECT id FROM knowledge_node WHERE name='封装'), 'PARENT', '面向对象包含'),
((SELECT id FROM knowledge_node WHERE name='面向对象'), (SELECT id FROM knowledge_node WHERE name='继承'), 'PARENT', '面向对象包含'),
((SELECT id FROM knowledge_node WHERE name='面向对象'), (SELECT id FROM knowledge_node WHERE name='多态'), 'PARENT', '面向对象包含'),
-- 字符串包含关系
((SELECT id FROM knowledge_node WHERE name='字符串'), (SELECT id FROM knowledge_node WHERE name='字符串匹配'), 'PARENT', '字符串包含'),
-- 前置依赖关系
((SELECT id FROM knowledge_node WHERE name='变量与数据类型'), (SELECT id FROM knowledge_node WHERE name='运算符'), 'PREREQUISITE', '先学变量再学运算符'),
((SELECT id FROM knowledge_node WHERE name='运算符'), (SELECT id FROM knowledge_node WHERE name='条件判断'), 'PREREQUISITE', '先学运算符再学条件判断'),
((SELECT id FROM knowledge_node WHERE name='条件判断'), (SELECT id FROM knowledge_node WHERE name='循环结构'), 'PREREQUISITE', '先学条件判断再学循环'),
((SELECT id FROM knowledge_node WHERE name='循环结构'), (SELECT id FROM knowledge_node WHERE name='函数与方法'), 'PREREQUISITE', '先学循环再学函数'),
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='数据结构'), 'PREREQUISITE', '先学编程基础再学数据结构'),
((SELECT id FROM knowledge_node WHERE name='编程基础'), (SELECT id FROM knowledge_node WHERE name='算法基础'), 'PREREQUISITE', '先学编程基础再学算法'),
((SELECT id FROM knowledge_node WHERE name='数组'), (SELECT id FROM knowledge_node WHERE name='排序算法'), 'PREREQUISITE', '先学数组再学排序'),
((SELECT id FROM knowledge_node WHERE name='递归'), (SELECT id FROM knowledge_node WHERE name='树'), 'PREREQUISITE', '先学递归再学树'),
((SELECT id FROM knowledge_node WHERE name='递归'), (SELECT id FROM knowledge_node WHERE name='深度优先搜索(DFS)'), 'PREREQUISITE', 'DFS常基于递归实现'),
((SELECT id FROM knowledge_node WHERE name='队列'), (SELECT id FROM knowledge_node WHERE name='广度优先搜索(BFS)'), 'PREREQUISITE', 'BFS常基于队列实现'),
((SELECT id FROM knowledge_node WHERE name='树'), (SELECT id FROM knowledge_node WHERE name='深度优先搜索(DFS)'), 'PREREQUISITE', '先学树再学DFS'),
((SELECT id FROM knowledge_node WHERE name='树'), (SELECT id FROM knowledge_node WHERE name='广度优先搜索(BFS)'), 'PREREQUISITE', '先学树再学BFS'),
((SELECT id FROM knowledge_node WHERE name='数组'), (SELECT id FROM knowledge_node WHERE name='二分搜索'), 'PREREQUISITE', '二分搜索作用于有序数组'),
((SELECT id FROM knowledge_node WHERE name='排序算法'), (SELECT id FROM knowledge_node WHERE name='二分搜索'), 'PREREQUISITE', '二分搜索需要有序数据'),
((SELECT id FROM knowledge_node WHERE name='递归'), (SELECT id FROM knowledge_node WHERE name='分治算法'), 'PREREQUISITE', '分治常基于递归实现'),
((SELECT id FROM knowledge_node WHERE name='递归'), (SELECT id FROM knowledge_node WHERE name='动态规划'), 'PREREQUISITE', 'DP常基于递归思想'),
((SELECT id FROM knowledge_node WHERE name='递归'), (SELECT id FROM knowledge_node WHERE name='回溯算法'), 'PREREQUISITE', '回溯常基于递归实现'),
((SELECT id FROM knowledge_node WHERE name='分治算法'), (SELECT id FROM knowledge_node WHERE name='归并排序'), 'PREREQUISITE', '归并排序基于分治思想'),
((SELECT id FROM knowledge_node WHERE name='分治算法'), (SELECT id FROM knowledge_node WHERE name='快速排序'), 'PREREQUISITE', '快排基于分治思想'),
((SELECT id FROM knowledge_node WHERE name='数组'), (SELECT id FROM knowledge_node WHERE name='动态规划'), 'PREREQUISITE', 'DP常用于数组问题'),
((SELECT id FROM knowledge_node WHERE name='哈希表'), (SELECT id FROM knowledge_node WHERE name='字符串匹配'), 'PREREQUISITE', '哈希表可优化字符串匹配'),
((SELECT id FROM knowledge_node WHERE name='类与对象'), (SELECT id FROM knowledge_node WHERE name='封装'), 'PREREQUISITE', '先学类与对象再学封装'),
((SELECT id FROM knowledge_node WHERE name='封装'), (SELECT id FROM knowledge_node WHERE name='继承'), 'PREREQUISITE', '先学封装再学继承'),
((SELECT id FROM knowledge_node WHERE name='继承'), (SELECT id FROM knowledge_node WHERE name='多态'), 'PREREQUISITE', '先学继承再学多态'),
-- 关联关系
((SELECT id FROM knowledge_node WHERE name='数组'), (SELECT id FROM knowledge_node WHERE name='字符串'), 'RELATED', '都涉及索引和遍历操作'),
((SELECT id FROM knowledge_node WHERE name='栈'), (SELECT id FROM knowledge_node WHERE name='队列'), 'RELATED', '互为兄弟线性结构'),
((SELECT id FROM knowledge_node WHERE name='动态规划'), (SELECT id FROM knowledge_node WHERE name='贪心算法'), 'RELATED', '都是优化问题的求解方法'),
((SELECT id FROM knowledge_node WHERE name='深度优先搜索(DFS)'), (SELECT id FROM knowledge_node WHERE name='回溯算法'), 'RELATED', 'DFS是回溯算法的核心');
-- ==================== 交流社区 数据库表结构 ====================

-- 社区帖子表
CREATE TABLE IF NOT EXISTS community_post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '帖子ID',
    title VARCHAR(200) NOT NULL COMMENT '帖子标题',
    content TEXT COMMENT '帖子内容',
    user_id INT NOT NULL COMMENT '发帖用户ID',
    username VARCHAR(50) COMMENT '用户名',
    tags VARCHAR(500) COMMENT '标签 逗号分隔',
    view_count INT DEFAULT 0 COMMENT '浏览量',
    reply_count INT DEFAULT 0 COMMENT '回复数',
    is_pinned TINYINT DEFAULT 0 COMMENT '是否置顶 0-否 1-是',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除 0-未删除 1-已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子表';

-- 社区回复表
CREATE TABLE IF NOT EXISTS community_reply (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '回复ID',
    post_id BIGINT NOT NULL COMMENT '帖子ID',
    user_id INT NOT NULL COMMENT '回复用户ID',
    username VARCHAR(50) COMMENT '用户名',
    content TEXT NOT NULL COMMENT '回复内容',
    parent_id BIGINT DEFAULT NULL COMMENT '父回复ID(支持嵌套回复)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除 0-未删除 1-已删除',
    INDEX idx_post_id (post_id),
    INDEX idx_user_id (user_id),
    FOREIGN KEY (post_id) REFERENCES community_post(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区回复表';

-- 社区点赞表
CREATE TABLE IF NOT EXISTS community_like (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id INT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_post_user (post_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区点赞表';
