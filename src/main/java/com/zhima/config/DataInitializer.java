package com.zhima.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhima.modules.knowledge.entity.KnowledgeNode;
import com.zhima.modules.knowledge.entity.KnowledgeRelation;
import com.zhima.modules.knowledge.mapper.KnowledgeNodeMapper;
import com.zhima.modules.knowledge.mapper.KnowledgeRelationMapper;
import com.zhima.modules.question.entity.Question;
import com.zhima.modules.question.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据初始化器：应用启动时检查并初始化必要的初始数据（UTF-8 安全，中文说明）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final QuestionMapper questionMapper;
    private final KnowledgeNodeMapper knowledgeNodeMapper;
    private final KnowledgeRelationMapper knowledgeRelationMapper;

    // 将计数器提升为类字段，保证 insertQuestion 可更新
    private long added = 0L;

    @Override
    public void run(String... args) {
        initQuestions();
        initKnowledgeGraph();
    }

    private void initQuestions() {
        log.info("检查题库并按标题增量添加缺失题目...");
        added = 0L;

        insertQuestion(
                "两数之和",
                "给定一个整数数组 `nums` 和一个整数目标值 `target`，请你在该数组中找出和为目标值 `target` 的那两个整数，并返回它们的数组下标。\n\n" +
                "**示例 1：**\n输入: nums = [2,7,11,15], target = 9\n输出: [0,1]\n\n" +
                "**示例 2：**\n输入: nums = [3,2,4], target = 6\n输出: [1,2]",
                "EASY", "简单",
                "数组", "数组,哈希表",
                "java",
                "CODE_COMPLETION",
                "class Solution {\n    public int[] twoSum(int[] nums, int target) {\n        // 请在此编写代码\n        return null;\n    }\n}",
                "class Solution {\n    public int[] twoSum(int[] nums, int target) {\n        java.util.Map<Integer, Integer> map = new java.util.HashMap<>();\n        for (int i = 0; i < nums.length; i++) {\n            int complement = target - nums[i];\n            if (map.containsKey(complement)) {\n                return new int[]{map.get(complement), i};\n            }\n            map.put(nums[i], i);\n        }\n        return new int[0];\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[2,7,11,15]\\n9\",\"expected\":\"[0,1]\"},{\"name\":\"示例2\",\"input\":\"[3,2,4]\\n6\",\"expected\":\"[1,2]\"}]"
        );

        insertQuestion(
                "反转链表",
                "给你单链表的头节点 `head`，请你反转链表，并返回反转后的链表。\n\n" +
                "**示例 1：**\n输入: head = [1,2,3,4,5]\n输出: [5,4,3,2,1]",
                "EASY", "简单",
                "链表", "链表,迭代",
                "java",
                "CODE_COMPLETION",
                "class Solution {\n    public ListNode reverseList(ListNode head) {\n        // 请在此编写代码\n        return null;\n    }\n}",
                "class Solution {\n    public ListNode reverseList(ListNode head) {\n        ListNode prev = null;\n        ListNode curr = head;\n        while (curr != null) {\n            ListNode next = curr.next;\n            curr.next = prev;\n            prev = curr;\n            curr = next;\n        }\n        return prev;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[1,2,3,4,5]\",\"expected\":\"[5,4,3,2,1]\"}]"
        );

        insertQuestion(
                "移动零",
                "给定一个数组 `nums`，编写一个函数将所有 `0` 移动到数组的末尾，同时保持非零元素的相对顺序。请注意，必须在不复制数组的情况下原地对数组进行操作。",
                "EASY", "简单", "数组", "数组,双指针", "java", "CODE_COMPLETION",
                "class Solution {\n    public void moveZeroes(int[] nums) {\n        // 请在此编写代码\n    }\n}",
                "class Solution {\n    public void moveZeroes(int[] nums) {\n        int slow = 0;\n        for (int fast = 0; fast < nums.length; fast++) {\n            if (nums[fast] != 0) {\n                int tmp = nums[slow];\n                nums[slow] = nums[fast];\n                nums[fast] = tmp;\n                slow++;\n            }\n        }\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[0,1,0,3,12]\",\"expected\":\"[1,3,12,0,0]\"},{\"name\":\"示例2\",\"input\":\"[0]\",\"expected\":\"[0]\"}]",
                "使用快慢双指针：慢指针指向下一个非零元素应放置的位置，快指针遍历数组并在遇到非零元素时交换。"
        );

        insertQuestion(
                "验证回文串",
                "如果在将所有大写字符转换为小写字符、并移除所有非字母数字字符之后，短语正着读和反着读都一样，则可以认为该短语是一个回文串。给你一个字符串 `s`，如果它是回文串，返回 `true`；否则，返回 `false`。",
                "EASY", "简单", "字符串", "字符串,双指针", "java", "CODE_COMPLETION",
                "class Solution {\n    public boolean isPalindrome(String s) {\n        // 请在此编写代码\n        return false;\n    }\n}",
                "class Solution {\n    public boolean isPalindrome(String s) {\n        int l = 0, r = s.length() - 1;\n        while (l < r) {\n            while (l < r && !Character.isLetterOrDigit(s.charAt(l))) l++;\n            while (l < r && !Character.isLetterOrDigit(s.charAt(r))) r--;\n            if (Character.toLowerCase(s.charAt(l)) != Character.toLowerCase(s.charAt(r))) return false;\n            l++;\n            r--;\n        }\n        return true;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"\\\"A man, a plan, a canal: Panama\\\"\",\"expected\":\"true\"},{\"name\":\"示例2\",\"input\":\"\\\"race a car\\\"\",\"expected\":\"false\"}]",
                "左右双指针向中间靠拢，跳过非字母数字字符后忽略大小写进行比较。"
        );

        insertQuestion(
                "只出现一次的数字",
                "给你一个非空整数数组 `nums`，除了某个元素只出现一次以外，其余每个元素均出现两次。请你找出那个只出现一次的元素。要求线性时间复杂度，且只使用常量额外空间。",
                "EASY", "简单", "数组", "数组,位运算", "java", "CODE_COMPLETION",
                "class Solution {\n    public int singleNumber(int[] nums) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int singleNumber(int[] nums) {\n        int ans = 0;\n        for (int num : nums) {\n            ans ^= num;\n        }\n        return ans;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[2,2,1]\",\"expected\":\"1\"},{\"name\":\"示例2\",\"input\":\"[4,1,2,1,2]\",\"expected\":\"4\"}]",
                "利用异或运算的性质：a ^ a = 0，a ^ 0 = a，且异或满足交换律与结合律。"
        );

        insertQuestion(
                "用栈实现队列",
                "请你仅使用两个栈实现先入先出队列。队列应当支持一般队列支持的所有操作（`push`、`pop`、`peek`、`empty`）。",
                "EASY", "简单", "栈", "栈,队列,设计", "java", "CODE_COMPLETION",
                "class MyQueue {\n    public MyQueue() {\n        // 初始化\n    }\n    public void push(int x) {}\n    public int pop() { return 0; }\n    public int peek() { return 0; }\n    public boolean empty() { return true; }\n}",
                "class MyQueue {\n    private final java.util.Deque<Integer> in = new java.util.ArrayDeque<>();\n    private final java.util.Deque<Integer> out = new java.util.ArrayDeque<>();\n    public void push(int x) { in.push(x); }\n    public int pop() { move(); return out.pop(); }\n    public int peek() { move(); return out.peek(); }\n    public boolean empty() { return in.isEmpty() && out.isEmpty(); }\n    private void move() { if (out.isEmpty()) { while (!in.isEmpty()) out.push(in.pop()); } }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[\\\"MyQueue\\\",\\\"push\\\",\\\"push\\\",\\\"peek\\\",\\\"pop\\\",\\\"empty\\\"]\\n[[],[1],[2],[],[],[]]\",\"expected\":\"[null,null,null,1,1,false]\"}]",
                "维护输入栈与输出栈，仅当输出栈为空时把输入栈元素全部倒入输出栈。"
        );

        insertQuestion(
                "无重复字符的最长子串",
                "给定一个字符串 `s`，请你找出其中不含有重复字符的最长子串的长度。",
                "MEDIUM", "中等", "字符串", "哈希表,字符串,滑动窗口", "java", "CODE_COMPLETION",
                "class Solution {\n    public int lengthOfLongestSubstring(String s) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int lengthOfLongestSubstring(String s) {\n        java.util.Map<Character, Integer> map = new java.util.HashMap<>();\n        int maxLen = 0, left = 0;\n        for (int right = 0; right < s.length(); right++) {\n            char c = s.charAt(right);\n            if (map.containsKey(c)) left = Math.max(left, map.get(c) + 1);\n            map.put(c, right);\n            maxLen = Math.max(maxLen, right - left + 1);\n        }\n        return maxLen;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"\\\"abcabcbb\\\"\",\"expected\":\"3\"},{\"name\":\"示例2\",\"input\":\"\\\"bbbbb\\\"\",\"expected\":\"1\"}]",
                "使用滑动窗口 + 哈希表记录字符最近一次出现的下标，遇到重复字符时左边界跳到重复位置下一位。"
        );

        insertQuestion(
                "盛最多水的容器",
                "给定一个长度为 `n` 的整数数组 `height`。找出其中的两条线，使得它们与 x 轴共同构成的容器可以容纳最多的水，返回容器可以储存的最大水量。",
                "MEDIUM", "中等", "数组", "数组,双指针,贪心", "java", "CODE_COMPLETION",
                "class Solution {\n    public int maxArea(int[] height) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int maxArea(int[] height) {\n        int l = 0, r = height.length - 1, ans = 0;\n        while (l < r) {\n            ans = Math.max(ans, Math.min(height[l], height[r]) * (r - l));\n            if (height[l] < height[r]) l++; else r--;\n        }\n        return ans;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[1,8,6,2,5,4,8,3,7]\",\"expected\":\"49\"},{\"name\":\"示例2\",\"input\":\"[1,1]\",\"expected\":\"1\"}]",
                "双指针从两端向中间移动，每次移动较短的那一侧指针才有可能获得更大的面积。"
        );

        insertQuestion(
                "全排列",
                "给定一个不含重复数字的数组 `nums`，返回其所有可能的全排列。你可以按任意顺序返回答案。",
                "MEDIUM", "中等", "回溯", "数组,回溯", "java", "CODE_COMPLETION",
                "class Solution {\n    public java.util.List<java.util.List<Integer>> permute(int[] nums) {\n        // 请在此编写代码\n        return new java.util.ArrayList<>();\n    }\n}",
                "class Solution {\n    public java.util.List<java.util.List<Integer>> permute(int[] nums) {\n        java.util.List<java.util.List<Integer>> res = new java.util.ArrayList<>();\n        boolean[] used = new boolean[nums.length];\n        backtrack(nums, used, new java.util.ArrayList<>(), res);\n        return res;\n    }\n    private void backtrack(int[] nums, boolean[] used, java.util.List<Integer> path, java.util.List<java.util.List<Integer>> res) {\n        if (path.size() == nums.length) { res.add(new java.util.ArrayList<>(path)); return; }\n        for (int i = 0; i < nums.length; i++) {\n            if (used[i]) continue;\n            used[i] = true; path.add(nums[i]);\n            backtrack(nums, used, path, res);\n            path.remove(path.size() - 1); used[i] = false;\n        }\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[1,2,3]\",\"expected\":\"[[1,2,3],[1,3,2],[2,1,3],[2,3,1],[3,1,2],[3,2,1]]\"},{\"name\":\"示例2\",\"input\":\"[0,1]\",\"expected\":\"[[0,1],[1,0]]\"}]",
                "经典回溯法：使用 boolean[] used 数组标记当前路径已选数字，递归回退时撤销选择。"
        );

        insertQuestion(
                "岛屿数量",
                "给你一个由 `'1'`（陆地）和 `'0'`（水）组成的二维网格，请你计算网格中岛屿的数量。岛屿总是被水包围，并且每座岛屿只能由水平方向和/或竖直方向上相邻的陆地连接形成。",
                "MEDIUM", "中等", "图论", "深度优先搜索,广度优先搜索,图", "java", "CODE_COMPLETION",
                "class Solution {\n    public int numIslands(char[][] grid) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int numIslands(char[][] grid) {\n        int count = 0;\n        for (int i = 0; i < grid.length; i++) {\n            for (int j = 0; j < grid[0].length; j++) {\n                if (grid[i][j] == '1') { count++; dfs(grid, i, j); }\n            }\n        }\n        return count;\n    }\n    private void dfs(char[][] g, int r, int c) {\n        if (r < 0 || r >= g.length || c < 0 || c >= g[0].length || g[r][c] != '1') return;\n        g[r][c] = '0';\n        dfs(g, r + 1, c); dfs(g, r - 1, c); dfs(g, r, c + 1); dfs(g, r, c - 1);\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[[\\\"1\\\",\\\"1\\\",\\\"1\\\",\\\"1\\\",\\\"0\\\"],[\\\"1\\\",\\\"1\\\",\\\"0\\\",\\\"1\\\",\\\"0\\\"],[\\\"1\\\",\\\"1\\\",\\\"0\\\",\\\"0\\\",\\\"0\\\"],[\\\"0\\\",\\\"0\\\",\\\"0\\\",\\\"0\\\",\\\"0\\\"]]\",\"expected\":\"1\"},{\"name\":\"示例2\",\"input\":\"[[\\\"1\\\",\\\"1\\\",\\\"0\\\",\\\"0\\\",\\\"0\\\"],[\\\"1\\\",\\\"1\\\",\\\"0\\\",\\\"0\\\",\\\"0\\\"],[\\\"0\\\",\\\"0\\\",\\\"1\\\",\\\"0\\\",\\\"0\\\"],[\\\"0\\\",\\\"0\\\",\\\"0\\\",\\\"1\\\",\\\"1\\\"]]\",\"expected\":\"3\"}]",
                "遍历网格，每遇到一个 '1' 就将岛屿计数加 1，并用 DFS/BFS 将相连的所有 '1' 标记为 '0'。"
        );

        insertQuestion(
                "零钱兑换",
                "给你一个整数数组 `coins`，表示不同面额的硬币；以及一个整数 `amount`，表示总金额。计算并返回可以凑成总金额所需的最少的硬币个数。如果没有任何一种硬币组合能组成总金额，返回 `-1`。",
                "MEDIUM", "中等", "动态规划", "动态规划,广度优先搜索", "java", "CODE_COMPLETION",
                "class Solution {\n    public int coinChange(int[] coins, int amount) {\n        // 请在此编写代码\n        return -1;\n    }\n}",
                "class Solution {\n    public int coinChange(int[] coins, int amount) {\n        int[] dp = new int[amount + 1];\n        java.util.Arrays.fill(dp, amount + 1);\n        dp[0] = 0;\n        for (int i = 1; i <= amount; i++) {\n            for (int c : coins) {\n                if (i >= c) dp[i] = Math.min(dp[i], dp[i - c] + 1);\n            }\n        }\n        return dp[amount] > amount ? -1 : dp[amount];\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[1,2,5]\\n11\",\"expected\":\"3\"},{\"name\":\"示例2\",\"input\":\"[2]\\n3\",\"expected\":\"-1\"}]",
                "完全背包动态规划：dp[i] 表示凑出金额 i 所需的最少硬币数，状态转移方程为 dp[i] = min(dp[i], dp[i - c] + 1)。"
        );

        insertQuestion(
                "合并K个升序链表",
                "给你一个链表数组，每个链表都已经按升序排列。请你将所有链表合并到一个升序链表中，返回合并后的链表。",
                "HARD", "困难", "链表", "链表,分治,堆", "java", "CODE_COMPLETION",
                "class Solution {\n    public ListNode mergeKLists(ListNode[] lists) {\n        // 请在此编写代码\n        return null;\n    }\n}",
                "class Solution {\n    public ListNode mergeKLists(ListNode[] lists) {\n        java.util.PriorityQueue<ListNode> pq = new java.util.PriorityQueue<>((a, b) -> a.val - b.val);\n        for (ListNode node : lists) if (node != null) pq.offer(node);\n        ListNode dummy = new ListNode(0), curr = dummy;\n        while (!pq.isEmpty()) {\n            ListNode min = pq.poll();\n            curr.next = min;\n            curr = curr.next;\n            if (min.next != null) pq.offer(min.next);\n        }\n        return dummy.next;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[[1,4,5],[1,3,4],[2,6]]\",\"expected\":\"[1,1,2,3,4,4,5,6]\"},{\"name\":\"示例2\",\"input\":\"[]\",\"expected\":\"[]\"}]",
                "使用小根堆（PriorityQueue）维护 K 个链表的当前头节点，每次弹出最小值节点并加入其 next 节点。"
        );

        insertQuestion(
                "接雨水",
                "给定 `n` 个非负整数表示每个宽度为 `1` 的柱子的高度图，计算按此排列的柱子，下雨之后能接多少雨水。",
                "HARD", "困难", "栈", "栈,数组,双指针,动态规划", "java", "CODE_COMPLETION",
                "class Solution {\n    public int trap(int[] height) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int trap(int[] height) {\n        int l = 0, r = height.length - 1, leftMax = 0, rightMax = 0, ans = 0;\n        while (l < r) {\n            if (height[l] < height[r]) {\n                leftMax = Math.max(leftMax, height[l]);\n                ans += leftMax - height[l++];\n            } else {\n                rightMax = Math.max(rightMax, height[r]);\n                ans += rightMax - height[r--];\n            }\n        }\n        return ans;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[0,1,0,2,1,0,1,3,2,1,2,1]\",\"expected\":\"6\"},{\"name\":\"示例2\",\"input\":\"[4,2,0,3,2,5]\",\"expected\":\"9\"}]",
                "双指针或单调栈：每个位置能接的雨水量等于两侧最大高度的较小值减去当前柱子高度。"
        );

        insertQuestion(
                "编辑距离",
                "给你两个单词 `word1` 和 `word2`，请返回将 `word1` 转换成 `word2` 所使用的最少操作数（允许插入、删除或替换一个字符）。",
                "HARD", "困难", "动态规划", "字符串,动态规划", "java", "CODE_COMPLETION",
                "class Solution {\n    public int minDistance(String word1, String word2) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int minDistance(String word1, String word2) {\n        int m = word1.length(), n = word2.length();\n        int[][] dp = new int[m + 1][n + 1];\n        for (int i = 0; i <= m; i++) dp[i][0] = i;\n        for (int j = 0; j <= n; j++) dp[0][j] = j;\n        for (int i = 1; i <= m; i++) {\n            for (int j = 1; j <= n; j++) {\n                if (word1.charAt(i - 1) == word2.charAt(j - 1)) dp[i][j] = dp[i - 1][j - 1];\n                else dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]));\n            }\n        }\n        return dp[m][n];\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"\\\"horse\\\"\\n\\\"ros\\\"\",\"expected\":\"3\"},{\"name\":\"示例2\",\"input\":\"\\\"intention\\\"\\n\\\"execution\\\"\",\"expected\":\"5\"}]",
                "二维动态规划：dp[i][j] 表示 word1 前 i 个字符转换为 word2 前 j 个字符的最少操作数。"
        );

        insertQuestion(
                "有效的括号",
                "给定一个只包括 `'('`，`')'`，`'{'`，`'}'`，`'['`，`']'` 的字符串 `s`，判断字符串是否有效（左括号必须用相同类型的右括号以正确顺序闭合）。",
                "EASY", "简单", "栈", "栈,字符串", "java", "CODE_COMPLETION",
                "class Solution {\n    public boolean isValid(String s) {\n        // 请在此编写代码\n        return false;\n    }\n}",
                "class Solution {\n    public boolean isValid(String s) {\n        java.util.Deque<Character> stack = new java.util.ArrayDeque<>();\n        for (char c : s.toCharArray()) {\n            if (c == '(') stack.push(')');\n            else if (c == '{') stack.push('}');\n            else if (c == '[') stack.push(']');\n            else if (stack.isEmpty() || stack.pop() != c) return false;\n        }\n        return stack.isEmpty();\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"\\\"()[]{}\\\"\",\"expected\":\"true\"},{\"name\":\"示例2\",\"input\":\"\\\"(]\\\"\",\"expected\":\"false\"}]",
                "遇到左括号时将对应的右括号入栈，遇到右括号时弹出栈顶比对即可。"
        );

        insertQuestion(
                "二分查找",
                "给定一个 `n` 个元素有序的（升序）整型数组 `nums` 和一个目标值 `target`，写一个函数搜索 `nums` 中的 `target`，如果存在返回下标，否则返回 `-1`。",
                "EASY", "简单", "二分查找", "数组,二分查找", "java", "CODE_COMPLETION",
                "class Solution {\n    public int search(int[] nums, int target) {\n        // 请在此编写代码\n        return -1;\n    }\n}",
                "class Solution {\n    public int search(int[] nums, int target) {\n        int l = 0, r = nums.length - 1;\n        while (l <= r) {\n            int mid = l + ((r - l) >>> 1);\n            if (nums[mid] == target) return mid;\n            if (nums[mid] < target) l = mid + 1;\n            else r = mid - 1;\n        }\n        return -1;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[-1,0,3,5,9,12]\\n9\",\"expected\":\"4\"},{\"name\":\"示例2\",\"input\":\"[-1,0,3,5,9,12]\\n2\",\"expected\":\"-1\"}]",
                "注意使用 l + ((r - l) >>> 1) 计算中点，避免整数溢出。"
        );

        insertQuestion(
                "爬楼梯",
                "假设你正在爬楼梯，需要 `n` 阶才能到达楼顶。每次你可以爬 `1` 或 `2` 个台阶，有多少种不同的方法可以爬到楼顶？",
                "EASY", "简单", "动态规划", "动态规划,记忆化搜索", "java", "CODE_COMPLETION",
                "class Solution {\n    public int climbStairs(int n) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int climbStairs(int n) {\n        if (n <= 2) return n;\n        int a = 1, b = 2;\n        for (int i = 3; i <= n; i++) {\n            int c = a + b;\n            a = b;\n            b = c;\n        }\n        return b;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"2\",\"expected\":\"2\"},{\"name\":\"示例2\",\"input\":\"3\",\"expected\":\"3\"}]",
                "第 n 阶的方法数等于第 n-1 阶与第 n-2 阶之和，可用滚动变量将空间优化到 O(1)。"
        );

        insertQuestion(
                "买卖股票的最佳时机",
                "给定一个数组 `prices`，其中 `prices[i]` 表示第 `i` 天的股票价格。你只能选择某一天买入并在未来某一天卖出，返回能获取的最大利润；若无法获利返回 `0`。",
                "EASY", "简单", "动态规划", "数组,动态规划,贪心", "java", "CODE_COMPLETION",
                "class Solution {\n    public int maxProfit(int[] prices) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int maxProfit(int[] prices) {\n        int minPrice = Integer.MAX_VALUE, maxProfit = 0;\n        for (int p : prices) {\n            minPrice = Math.min(minPrice, p);\n            maxProfit = Math.max(maxProfit, p - minPrice);\n        }\n        return maxProfit;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[7,1,5,3,6,4]\",\"expected\":\"5\"},{\"name\":\"示例2\",\"input\":\"[7,6,4,3,1]\",\"expected\":\"0\"}]",
                "一次遍历维护历史最低买入价 minPrice，同时更新当天卖出的最大利润。"
        );

        insertQuestion(
                "合并两个有序链表",
                "将两个升序链表合并为一个新的升序链表并返回，新链表是通过拼接给定的两个链表的所有节点组成的。",
                "EASY", "简单", "链表", "链表,递归", "java", "CODE_COMPLETION",
                "class Solution {\n    public ListNode mergeTwoLists(ListNode list1, ListNode list2) {\n        // 请在此编写代码\n        return null;\n    }\n}",
                "class Solution {\n    public ListNode mergeTwoLists(ListNode list1, ListNode list2) {\n        ListNode dummy = new ListNode(0), cur = dummy;\n        while (list1 != null && list2 != null) {\n            if (list1.val <= list2.val) { cur.next = list1; list1 = list1.next; }\n            else { cur.next = list2; list2 = list2.next; }\n            cur = cur.next;\n        }\n        cur.next = list1 != null ? list1 : list2;\n        return dummy.next;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[1,2,4]\\n[1,3,4]\",\"expected\":\"[1,1,2,3,4,4]\"},{\"name\":\"示例2\",\"input\":\"[]\\n[0]\",\"expected\":\"[0]\"}]",
                "使用虚拟头节点 dummy 可以避免单独处理空链表的边界。"
        );

        insertQuestion(
                "二叉树的最大深度",
                "给定一个二叉树根节点 `root`，返回其最大深度（从根节点到最远叶子节点的最长路径上的节点数）。",
                "EASY", "简单", "二叉树", "二叉树,DFS,BFS", "java", "CODE_COMPLETION",
                "class Solution {\n    public int maxDepth(TreeNode root) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int maxDepth(TreeNode root) {\n        if (root == null) return 0;\n        return 1 + Math.max(maxDepth(root.left), maxDepth(root.right));\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[3,9,20,null,null,15,7]\",\"expected\":\"3\"},{\"name\":\"示例2\",\"input\":\"[1,null,2]\",\"expected\":\"2\"}]",
                "二叉树最大深度等于左右子树最大深度的较大值加 1。"
        );

        insertQuestion(
                "最大子数组和",
                "给你一个整数数组 `nums`，请你找出一个具有最大和的连续子数组（子数组最少包含一个元素），返回其最大和。",
                "MEDIUM", "中等", "动态规划", "数组,动态规划,Kadane", "java", "CODE_COMPLETION",
                "class Solution {\n    public int maxSubArray(int[] nums) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int maxSubArray(int[] nums) {\n        int cur = nums[0], best = nums[0];\n        for (int i = 1; i < nums.length; i++) {\n            cur = Math.max(nums[i], cur + nums[i]);\n            best = Math.max(best, cur);\n        }\n        return best;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[-2,1,-3,4,-1,2,1,-5,4]\",\"expected\":\"6\"},{\"name\":\"示例2\",\"input\":\"[5,4,-1,7,8]\",\"expected\":\"23\"}]",
                "Kadane 算法：若前面子数组和为负数，则直接从当前元素重新开始。"
        );

        insertQuestion(
                "三数之和",
                "给你一个整数数组 `nums`，判断是否存在三元组 `[nums[i], nums[j], nums[k]]` 满足互不相同且三数之和为 `0`，返回所有不重复的三元组。",
                "MEDIUM", "中等", "数组", "数组,双指针,排序", "java", "CODE_COMPLETION",
                "class Solution {\n    public java.util.List<java.util.List<Integer>> threeSum(int[] nums) {\n        // 请在此编写代码\n        return new java.util.ArrayList<>();\n    }\n}",
                "class Solution {\n    public java.util.List<java.util.List<Integer>> threeSum(int[] nums) {\n        java.util.Arrays.sort(nums);\n        java.util.List<java.util.List<Integer>> res = new java.util.ArrayList<>();\n        for (int i = 0; i < nums.length - 2; i++) {\n            if (i > 0 && nums[i] == nums[i - 1]) continue;\n            int l = i + 1, r = nums.length - 1;\n            while (l < r) {\n                int sum = nums[i] + nums[l] + nums[r];\n                if (sum == 0) {\n                    res.add(java.util.Arrays.asList(nums[i], nums[l++], nums[r--]));\n                    while (l < r && nums[l] == nums[l - 1]) l++;\n                    while (l < r && nums[r] == nums[r + 1]) r--;\n                } else if (sum < 0) l++;\n                else r--;\n            }\n        }\n        return res;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[-1,0,1,2,-1,-4]\",\"expected\":\"[[-1,-1,2],[-1,0,1]]\"},{\"name\":\"示例2\",\"input\":\"[0,1,1]\",\"expected\":\"[]\"}]",
                "先排序，固定第一个数后用左右双指针逼近 0，注意跳过相邻重复元素去重。"
        );

        insertQuestion(
                "二叉树的层序遍历",
                "给你二叉树的根节点 `root`，返回其节点值的层序遍历（即逐层地、从左到右访问所有节点）。",
                "MEDIUM", "中等", "二叉树", "二叉树,BFS,队列", "java", "CODE_COMPLETION",
                "class Solution {\n    public java.util.List<java.util.List<Integer>> levelOrder(TreeNode root) {\n        // 请在此编写代码\n        return new java.util.ArrayList<>();\n    }\n}",
                "class Solution {\n    public java.util.List<java.util.List<Integer>> levelOrder(TreeNode root) {\n        java.util.List<java.util.List<Integer>> res = new java.util.ArrayList<>();\n        if (root == null) return res;\n        java.util.Queue<TreeNode> q = new java.util.LinkedList<>();\n        q.offer(root);\n        while (!q.isEmpty()) {\n            int size = q.size();\n            java.util.List<Integer> level = new java.util.ArrayList<>();\n            for (int i = 0; i < size; i++) {\n                TreeNode node = q.poll();\n                level.add(node.val);\n                if (node.left != null) q.offer(node.left);\n                if (node.right != null) q.offer(node.right);\n            }\n            res.add(level);\n        }\n        return res;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[3,9,20,null,null,15,7]\",\"expected\":\"[[3],[9,20],[15,7]]\"},{\"name\":\"示例2\",\"input\":\"[]\",\"expected\":\"[]\"}]",
                "使用队列并在每层开始时记录当前队列长度 size，循环处理该层的全部节点。"
        );

        insertQuestion(
                "最长递增子序列",
                "给你一个整数数组 `nums`，找到其中最长严格递增子序列的长度。",
                "MEDIUM", "中等", "动态规划", "数组,动态规划,二分查找", "java", "CODE_COMPLETION",
                "class Solution {\n    public int lengthOfLIS(int[] nums) {\n        // 请在此编写代码\n        return 0;\n    }\n}",
                "class Solution {\n    public int lengthOfLIS(int[] nums) {\n        int[] tails = new int[nums.length];\n        int len = 0;\n        for (int x : nums) {\n            int l = 0, r = len;\n            while (l < r) {\n                int mid = (l + r) >>> 1;\n                if (tails[mid] < x) l = mid + 1;\n                else r = mid;\n            }\n            tails[l] = x;\n            if (l == len) len++;\n        }\n        return len;\n    }\n}",
                "[{\"name\":\"示例1\",\"input\":\"[10,9,2,5,3,7,101,18]\",\"expected\":\"4\"},{\"name\":\"示例2\",\"input\":\"[0,1,0,3,2,3]\",\"expected\":\"4\"}]",
                "维护长度为 k 的递增子序列最小末尾数组 tails，并用二分查找替换更新，时间复杂度 O(n log n)。"
        );

        log.info("题库初始化完成，新增 {} 道题目", added);
    }

    private void initKnowledgeGraph() {
        Long nodeCount = knowledgeNodeMapper.selectCount(new QueryWrapper<>());
        if (nodeCount != null && nodeCount > 0) {
            log.info("知识图谱已有 {} 个节点，跳过初始化", nodeCount);
            return;
        }

        log.info("知识图谱为空，开始初始化知识点...");

        // 插入少量示例知识点（中文说明，UTF-8 安全）
        insertKnowledgeNode("编程基础", "编程入门基础知识体系", "basic", 1, "book", 1);
        insertKnowledgeNode("数据结构", "数组、链表、栈、队列等常见数据结构", "structure", 2, "structure", 2);
        insertKnowledgeNode("算法基础", "排序、搜索等算法概念与实现", "algorithm", 2, "algorithm", 3);

        // 查询所有节点 ID 并构建映射
        Map<String, Long> nodeIdMap = new HashMap<>();
        knowledgeNodeMapper.selectList(new QueryWrapper<KnowledgeNode>().orderByAsc("sort_order"))
                .forEach(n -> nodeIdMap.put(n.getName(), n.getId()));

        // 插入关系（带空值检查）
        insertKnowledgeRelation(nodeIdMap.get("编程基础"), nodeIdMap.get("数据结构"), "PARENT", "基础包含数据结构");
        insertKnowledgeRelation(nodeIdMap.get("数据结构"), nodeIdMap.get("算法基础"), "PREREQUISITE", "数据结构是学习算法的前置知识");

        log.info("知识图谱初始化完成（最小示例）");
    }

    private void insertKnowledgeNode(String name, String description, String category, int difficulty, String icon, int sortOrder) {
        KnowledgeNode node = new KnowledgeNode();
        node.setName(name);
        node.setDescription(description);
        node.setCategory(category);
        node.setDifficulty(difficulty);
        node.setIcon(icon);
        node.setSortOrder(sortOrder);
        knowledgeNodeMapper.insert(node);
    }

    private void insertKnowledgeRelation(Long sourceId, Long targetId, String relationType, String description) {
        if (sourceId == null || targetId == null) {
            log.warn("跳过关系插入：sourceId={}, targetId={}, type={}", sourceId, targetId, relationType);
            return;
        }
        KnowledgeRelation relation = new KnowledgeRelation();
        relation.setSourceId(sourceId);
        relation.setTargetId(targetId);
        relation.setRelationType(relationType);
        relation.setDescription(description);
        knowledgeRelationMapper.insert(relation);
    }

    private void insertQuestion(String title, String description, String difficulty, String difficultyCn,
                                 String category, String tags, String language, String problemType,
                                 String templateCode, String answerCode, String testCases) {
        insertQuestion(title, description, difficulty, difficultyCn, category, tags, language, problemType,
                templateCode, answerCode, testCases, null);
    }

    private void insertQuestion(String title, String description, String difficulty, String difficultyCn,
                                 String category, String tags, String language, String problemType,
                                 String templateCode, String answerCode, String testCases, String hints) {
        Long exist = questionMapper.selectCount(new QueryWrapper<Question>().eq("title", title));
        if (exist != null && exist > 0) {
            log.debug("题目 '{}' 已存在，跳过", title);
            return;
        }
        Question question = new Question();
        question.setTitle(title);
        question.setDescription(description);
        question.setDifficulty(difficulty);
        question.setDifficultyCn(difficultyCn);
        question.setCategory(category);
        question.setTags(tags);
        question.setLanguage(language);
        question.setProblemType(problemType);
        question.setTemplateCode(templateCode);
        question.setAnswerCode(answerCode);
        question.setTestCases(testCases);
        question.setHints(hints);
        question.setAcceptCount(0);
        question.setSubmitCount(0);
        questionMapper.insert(question);
        added++;
    }
}
