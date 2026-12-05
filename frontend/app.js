// ==================== Global State ====================
const API = '';
let codeEditor = null; // CodeMirror instance (Sandbox)
let detailCodeEditor = null; // CodeMirror instance (Question Detail)

function getStoredToken() {
    try {
        return localStorage.getItem('token');
    } catch (e) {
        return null;
    }
}

function getStoredUserInfo() {
    try {
        const stored = localStorage.getItem('userInfo');
        if (!stored || stored === 'null' || stored === 'undefined') return null;
        return JSON.parse(stored);
    } catch (e) {
        localStorage.removeItem('userInfo');
        return null;
    }
}

function toggleAuthPwd(btn) {
    const wrap = btn && btn.closest('.auth-pwd-wrap');
    const input = wrap && wrap.querySelector('input');
    if (!input) return;
    const nextType = input.type === 'password' ? 'text' : 'password';
    input.type = nextType;
    btn.classList.toggle('is-visible', nextType === 'text');
}

let token = getStoredToken();
let userInfo = getStoredUserInfo();
let currentSessionId = null;

// ==================== Global fetch guard ====================
// 统一处理登录过期（401），避免每个请求各自判断
const _nativeFetch = window.fetch.bind(window);
window.fetch = async function (input, init) {
    const res = await _nativeFetch(input, init);
    if (res.status === 401) {
        const url = typeof input === 'string' ? input : (input && input.url) || '';
        const isAuthEndpoint = url.includes('/api/user/login') || url.includes('/api/user/register');
        if (!isAuthEndpoint) {
            showToast('登录已过期，请重新登录', 'error');
            logout();
        }
    }
    return res;
};

// ==================== Init ====================
function initApp() {
    const authPage = document.getElementById('auth-page');
    const dashboardPage = document.getElementById('dashboard-page');

    if (token && userInfo && userInfo.username) {
        // 已登录，显示主界面
        authPage.classList.add('hidden');
        dashboardPage.classList.remove('hidden');
        showDashboard();
    } else {
        // 未登录，确保只显示登录界面
        authPage.classList.remove('hidden');
        dashboardPage.classList.add('hidden');
    }
    
    // 初始化 CodeMirror 编辑器（CDN 可能失败，不影响页面基本功能）
    try { initCodeEditor(); } catch (e) { console.warn('CodeMirror init failed:', e); }
}

initApp();

// ==================== Toast ====================
function showToast(msg, type) {
    const t = document.getElementById('toast');
    t.textContent = msg; t.className = 'toast ' + type;
    setTimeout(() => t.className = 'toast hidden', 3000);
}

function authHeaders() {
    return { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token };
}

// ==================== Auth Logic ====================
function switchAuthTab(tab) {
    const isLogin = tab === 'login';
    document.getElementById('tab-login-btn').classList.toggle('active', isLogin);
    document.getElementById('tab-register-btn').classList.toggle('active', !isLogin);
    document.getElementById('login-form').classList.toggle('hidden', !isLogin);
    document.getElementById('register-form').classList.toggle('hidden', isLogin);
    document.getElementById('login-error').style.display = 'none';
    document.getElementById('register-error').style.display = 'none';
}

document.getElementById('tab-login-btn').onclick = () => switchAuthTab('login');
document.getElementById('tab-register-btn').onclick = () => switchAuthTab('register');

document.getElementById('login-form').onsubmit = async (e) => {
    e.preventDefault();
    const err = document.getElementById('login-error');
    err.style.display = 'none';
    try {
        const res = await fetch(API + '/api/user/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: document.getElementById('login-username').value,
                password: document.getElementById('login-password').value,
            })
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            token = data.data.token;
            userInfo = {
                userId: data.data.userId,
                username: data.data.username,
                role: data.data.role,
                email: data.data.email
            };
            localStorage.setItem('token', token);
            localStorage.setItem('userInfo', JSON.stringify(userInfo));
            showDashboard();
        } else {
            err.textContent = data.msg || '登录失败';
            err.style.display = 'block';
        }
    } catch (ex) {
        err.textContent = '网络错误，请检查后端服务是否启动';
        err.style.display = 'block';
    }
};

document.getElementById('register-form').onsubmit = async (e) => {
    e.preventDefault();
    const err = document.getElementById('register-error');
    err.style.display = 'none';
    try {
        const res = await fetch(API + '/api/user/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: document.getElementById('reg-username').value,
                password: document.getElementById('reg-password').value,
                email: document.getElementById('reg-email').value,
            })
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('注册成功，请登录', 'success');
            switchAuthTab('login');
            document.getElementById('login-username').value = document.getElementById('reg-username').value;
        } else {
            err.textContent = data.msg || '注册失败';
            err.style.display = 'block';
        }
    } catch (ex) {
        err.textContent = '网络错误，请检查后端服务是否启动';
        err.style.display = 'block';
    }
};

function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('userInfo');
    token = null; userInfo = null; currentSessionId = null;
    const authPage = document.getElementById('auth-page');
    const dashboardPage = document.getElementById('dashboard-page');
    dashboardPage.classList.add('hidden');
    const agentRoot = document.getElementById('zhima-agent-root');
    if (agentRoot) agentRoot.classList.add('hidden');
    authPage.classList.remove('hidden');
    authPage.classList.remove('fade-out');
}

function showDashboard() {
    const authPage = document.getElementById('auth-page');
    const dashboardPage = document.getElementById('dashboard-page');

    // 先给登录页添加淡出动画
    authPage.classList.add('fade-out');

    setTimeout(() => {
        authPage.classList.add('hidden');
        authPage.classList.remove('fade-out');
        dashboardPage.classList.remove('hidden');

        // 显示用户名
        if (userInfo && userInfo.username) {
            document.getElementById('display-username').textContent = userInfo.username;
            const avatarEl = document.getElementById('header-avatar-initial');
            if (avatarEl) avatarEl.textContent = userInfo.username.charAt(0).toUpperCase();
            const roleTagEl = document.getElementById('header-role-tag');
            if (roleTagEl) roleTagEl.textContent = ROLE_LABELS_CN[userInfo.role] || userInfo.role || '用户';
        }

        // 根据角色显示/隐藏管理员元素
        if (userInfo && (userInfo.role === 'TEACHER' || userInfo.role === 'ADMIN')) {
            document.querySelectorAll('.admin-only').forEach(el => el.style.display = '');
        } else {
            document.querySelectorAll('.admin-only').forEach(el => el.style.display = 'none');
        }

        if (!currentSessionId) createNewSession();
        switchTab('chat-tab');
        const agentRoot = document.getElementById('zhima-agent-root');
        if (agentRoot) agentRoot.classList.remove('hidden');
        initZhimaAgent();
    }, 400);
}

// ==================== Navigation ====================
function switchTab(tabId, skipAutoLoad) {
    document.querySelectorAll('.tab-content').forEach(t => t.classList.remove('active'));
    document.getElementById(tabId).classList.add('active');
    document.querySelectorAll('.sidebar .nav-item').forEach(n => n.classList.remove('active'));
    document.querySelector('.sidebar .nav-item[data-tab="' + tabId + '"]').classList.add('active');

    // CodeMirror 在隐藏容器中初始化或更新后，切换到可见时需要主动 refresh
    if (tabId === 'sandbox-tab' && codeEditor) {
        requestAnimationFrame(() => codeEditor.refresh());
        setTimeout(() => codeEditor.refresh(), 60);
    }
    updateZhimaAgentContext();

    if (skipAutoLoad) return;

    if (tabId === 'history-tab') {
        switchHistoryTab('chat-history');
    } else if (tabId === 'question-tab') {
        searchQuestions();
    } else if (tabId === 'submission-tab') {
        loadSubmissions();
    } else if (tabId === 'favorite-tab') {
        switchFavTab('favorites');
    } else if (tabId === 'progress-tab') {
        loadProgress();
    } else if (tabId === 'knowledge-tab') {
        loadKnowledgeGraph();
        loadWeaknessAnalysis();
    } else if (tabId === 'learning-path-tab') {
        loadLearningPath();
    } else if (tabId === 'community-tab') {
        loadCommunityPosts();
        loadCommunityTags();
    } else if (tabId === 'admin-question-tab') {
        loadAdminQuestions();
    }
}

document.querySelectorAll('.sidebar .nav-item').forEach(item => {
    item.addEventListener('click', () => switchTab(item.dataset.tab));
});

// ==================== Chat ====================
const CHAT_STARTERS = [
    { tag: '算法复杂度', prompt: 'O(n log n) 和 O(n²) 差距有多大？' },
    { tag: '解题技巧', prompt: '双指针和滑动窗口怎么区分使用？' },
    { tag: '报错排查', prompt: 'Java 空指针异常常见原因与避坑' },
    { tag: '学习路线', prompt: '零基础学数据结构怎么安排顺序？' }
];

function useChatStarter(idx) {
    const item = CHAT_STARTERS[idx];
    const input = document.getElementById('chat-input');
    if (!item || !input) return;
    input.value = item.prompt;
    sendMessage();
}

function createNewSession() {
    currentSessionId = 's_' + Date.now() + '_' + Math.random().toString(36).slice(2, 6);
    const cardsHtml = CHAT_STARTERS.map((s, idx) =>
        '<button type="button" class="chat-starter-card" onclick="useChatStarter(' + idx + ')">' +
            '<div class="chat-starter-head">' +
                '<span class="chat-starter-tag">' + s.tag + '</span>' +
                '<span class="chat-starter-arrow">↗</span>' +
            '</div>' +
            '<div class="chat-starter-text">' + escapeHtml(s.prompt) + '</div>' +
        '</button>'
    ).join('');
    document.getElementById('chat-messages').innerHTML =
        '<div class="chat-welcome-hub">' +
            '<div class="chat-welcome-badge">✦</div>' +
            '<h3 class="chat-welcome-title">有什么编程问题，随时问我</h3>' +
            '<p class="chat-welcome-sub">代码答疑 · 报错排查 · 算法思路引导</p>' +
            '<div class="chat-starter-grid">' + cardsHtml + '</div>' +
        '</div>';
    updateSessionChips();
}

function updateSessionChips() {
    document.getElementById('session-list').innerHTML =
        '<button class="session-chip active">当前对话</button>' +
        '<button class="new-session-btn" onclick="createNewSession()">+ 新对话</button>' +
        '<button class="new-session-btn" style="background:#f8fafc;color:#475569;border:1px solid #e2e8f0;" onclick="openChatHistoryModal()">🕒 历史对话</button>';
}

function handleChatKey(event) {
    if (event.key === 'Enter' && !event.shiftKey) {
        event.preventDefault(); sendMessage();
    }
}

function escapeHtml(text) {
    const map = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' };
    return text.replace(/[&<>"']/g, m => map[m]);
}

function copyChatCode(btn) {
    const wrap = btn && btn.closest('.chat-code-wrap');
    const codeEl = wrap && wrap.querySelector('pre code');
    if (!codeEl) return;
    navigator.clipboard.writeText(codeEl.textContent).then(() => {
        const orig = btn.textContent;
        btn.textContent = '已复制';
        setTimeout(() => { btn.textContent = orig; }, 1500);
    }).catch(() => {
        showToast('复制失败，请手动复制', 'error');
    });
}

function renderChatMarkdown(rawText) {
    if (!rawText) return '';
    const codeBlocks = [];
    let text = String(rawText).replace(/\r\n/g, '\n');

    // 1. 提取代码块，避免内部被行内规则破坏
    text = text.replace(/```([a-zA-Z0-9_+-]*)\n([\s\S]*?)```/g, (_, lang, code) => {
        const idx = codeBlocks.length;
        const langLabel = lang ? escapeHtml(lang) : 'CODE';
        const header = '<div class="chat-code-header"><span class="chat-code-lang">' + langLabel + '</span><button type="button" class="chat-code-copy" onclick="copyChatCode(this)">复制</button></div>';
        codeBlocks.push('<div class="chat-code-wrap">' + header + '<pre><code>' + escapeHtml(code.replace(/\n$/, '')) + '</code></pre></div>');
        return '@@CODEBLOCK_' + idx + '@@';
    });

    // 2. 清理常见 LaTeX 数学记号为清晰可读形式
    const formatMath = (expr) => expr
        .replace(/\\frac\{([^}]+)\}\{([^}]+)\}/g, '($1) / ($2)')
        .replace(/\\approx/g, '≈')
        .replace(/\\times/g, '×')
        .replace(/\\le/g, '≤')
        .replace(/\\ge/g, '≥')
        .replace(/\\log_2/g, 'log₂')
        .replace(/\\log/g, 'log')
        .replace(/\^2/g, '²')
        .replace(/\^\{([^}]+)\}/g, '^$1')
        .replace(/\\([a-zA-Z]+)/g, '$1')
        .trim();

    text = text.replace(/\\\[([\s\S]*?)\\\]/g, (_, m) => '\n<div class="chat-math-block">' + escapeHtml(formatMath(m)) + '</div>\n');
    text = text.replace(/\\\(([\s\S]*?)\\\)/g, (_, m) => '<span class="chat-math-inline">' + escapeHtml(formatMath(m)) + '</span>');

    const lines = text.split('\n');
    const out = [];
    let i = 0;

    const formatInline = (s) => {
        let escaped = escapeHtml(s);
        // 还原已生成的安全占位符
        escaped = escaped
            .replace(/&lt;span class=&quot;chat-math-inline&quot;&gt;([\s\S]*?)&lt;\/span&gt;/g, '<span class="chat-math-inline">$1</span>')
            .replace(/&lt;div class=&quot;chat-math-block&quot;&gt;([\s\S]*?)&lt;\/div&gt;/g, '<div class="chat-math-block">$1</div>');
        return escaped
            .replace(/`([^`]+)`/g, '<code class="chat-inline-code">$1</code>')
            .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
            .replace(/\*([^*\n]+)\*/g, '<em>$1</em>');
    };

    const isUnorderedItem = (t) => /^[-*•](?!-)\s*\S/.test(t) && !/^\*{2}/.test(t);
    const isOrderedItem = (t) => /^\d+\.\s*\S/.test(t);

    while (i < lines.length) {
        const line = lines[i];
        const trimmed = line.trim();

        if (!trimmed) {
            i++;
            continue;
        }
        if (/^---+$/.test(trimmed)) {
            out.push('<hr class="chat-md-hr">');
            i++;
            continue;
        }
        if (/^@@CODEBLOCK_(\d+)@@$/.test(trimmed)) {
            const idx = Number(trimmed.match(/^@@CODEBLOCK_(\d+)@@$/)[1]);
            out.push(codeBlocks[idx]);
            i++;
            continue;
        }
        if (trimmed.startsWith('<div class="chat-math-block">')) {
            out.push(trimmed);
            i++;
            continue;
        }
        // 引用块
        if (trimmed.startsWith('>')) {
            let bq = '<blockquote class="chat-md-quote">';
            while (i < lines.length && lines[i].trim().startsWith('>')) {
                bq += '<div>' + formatInline(lines[i].trim().replace(/^>\s*/, '')) + '</div>';
                i++;
            }
            bq += '</blockquote>';
            out.push(bq);
            continue;
        }
        // 标题
        const headingMatch = trimmed.match(/^(#{1,4})\s*(.+)$/);
        if (headingMatch) {
            const level = Math.min(headingMatch[1].length + 1, 5);
            out.push('<h' + level + ' class="chat-md-h">' + formatInline(headingMatch[2]) + '</h' + level + '>');
            i++;
            continue;
        }
        // Markdown 表格
        if (trimmed.startsWith('|') && i + 1 < lines.length && /^\|?[\s:|-]+\|/.test(lines[i + 1].trim())) {
            const parseRow = (r) => r.trim().replace(/^\||\|$/g, '').split('|').map(c => c.trim());
            const headers = parseRow(trimmed);
            i += 2; // 跳过表头和分隔行
            let tbl = '<div class="chat-table-wrap"><table class="chat-md-table"><thead><tr>' +
                headers.map(h => '<th>' + formatInline(h) + '</th>').join('') +
                '</tr></thead><tbody>';
            while (i < lines.length && lines[i].trim().startsWith('|')) {
                const cells = parseRow(lines[i]);
                tbl += '<tr>' + headers.map((_, ci) => '<td>' + formatInline(cells[ci] || '') + '</td>').join('') + '</tr>';
                i++;
            }
            tbl += '</tbody></table></div>';
            out.push(tbl);
            continue;
        }
        // 无序列表（兼容 `-文字` 无空格）
        if (isUnorderedItem(trimmed)) {
            let ul = '<ul class="chat-md-list">';
            while (i < lines.length && isUnorderedItem(lines[i].trim())) {
                ul += '<li>' + formatInline(lines[i].trim().replace(/^[-*•]\s*/, '')) + '</li>';
                i++;
            }
            ul += '</ul>';
            out.push(ul);
            continue;
        }
        // 有序列表
        if (isOrderedItem(trimmed)) {
            let ol = '<ol class="chat-md-list">';
            while (i < lines.length && isOrderedItem(lines[i].trim())) {
                ol += '<li>' + formatInline(lines[i].trim().replace(/^\d+\.\s*/, '')) + '</li>';
                i++;
            }
            ol += '</ol>';
            out.push(ol);
            continue;
        }
        // 普通段落
        out.push('<p class="chat-md-p">' + formatInline(trimmed) + '</p>');
        i++;
    }
    return out.join('');
}

function appendMessage(role, content) {
    const msgDiv = document.getElementById('chat-messages');
    const placeholder = msgDiv.querySelector('.chat-welcome-hub, div[style*="text-align:center"]');
    if (placeholder) placeholder.remove();
    const div = document.createElement('div');
    div.className = 'chat-message ' + role;
    const userInitial = (userInfo && userInfo.username) ? escapeHtml(userInfo.username.charAt(0).toUpperCase()) : 'U';
    const icon = role === 'user' ? userInitial : '✦';
    const bodyHtml = role === 'assistant' ? renderChatMarkdown(content) : escapeHtml(content);
    div.innerHTML = '<div class="avatar">' + icon + '</div><div class="bubble">' + bodyHtml + '</div>';
    msgDiv.appendChild(div);
    msgDiv.scrollTop = msgDiv.scrollHeight;
    return div;
}

async function sendMessage() {
    const input = document.getElementById('chat-input');
    const msg = input.value.trim();
    if (!msg) return;
    input.value = '';
    document.getElementById('send-btn').disabled = true;

    appendMessage('user', msg);

    const aiDiv = appendMessage('assistant', '');
    const bubble = aiDiv.querySelector('.bubble');
    bubble.innerHTML =
        '<div class="chat-thought-bar is-thinking">' +
            '<span class="chat-thought-icon">✦</span>' +
            '<span class="chat-thought-label">正在分析问题</span>' +
            '<span class="chat-thought-timer">0.0s</span>' +
        '</div>' +
        '<div class="chat-answer-body"></div>';

    const thoughtBar = bubble.querySelector('.chat-thought-bar');
    const thoughtLabel = bubble.querySelector('.chat-thought-label');
    const thoughtTimerEl = bubble.querySelector('.chat-thought-timer');
    const answerBody = bubble.querySelector('.chat-answer-body');
    const thoughtStart = performance.now();
    let thoughtFinished = false;
    const timerId = setInterval(() => {
        if (thoughtFinished || !thoughtTimerEl) return;
        thoughtTimerEl.textContent = ((performance.now() - thoughtStart) / 1000).toFixed(1) + 's';
    }, 100);

    const finishThought = () => {
        if (thoughtFinished) return;
        thoughtFinished = true;
        clearInterval(timerId);
        const elapsed = ((performance.now() - thoughtStart) / 1000).toFixed(1);
        if (thoughtBar) {
            thoughtBar.classList.remove('is-thinking');
            thoughtBar.classList.add('is-done');
        }
        if (thoughtLabel) thoughtLabel.textContent = '已思考 ' + elapsed + 's';
        if (thoughtTimerEl) thoughtTimerEl.remove();
    };

    try {
        const res = await fetch(API + '/api/chat/send/stream', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ sessionId: currentSessionId, message: msg })
        });

        if (!res.ok) {
            if (res.status === 401) {
                clearInterval(timerId);
                aiDiv.remove();
                logout();
                return;
            }
            throw new Error('HTTP ' + res.status);
        }

        await readChatSseStream(res, (rawMarkdown) => {
            finishThought();
            answerBody.innerHTML = renderChatMarkdown(rawMarkdown);
            const box = document.getElementById('chat-messages');
            if (box) box.scrollTop = box.scrollHeight;
        });
        finishThought();
    } catch (err) {
        console.error('Send error:', err);
        clearInterval(timerId);
        if (aiDiv && aiDiv.parentNode && !answerBody.innerHTML) {
            aiDiv.remove();
        }
        showToast('发送失败: ' + err.message, 'error');
    } finally {
        document.getElementById('send-btn').disabled = false;
    }
}

async function readChatSseStream(res, onUpdate) {
    const reader = res.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';
    let rawMarkdown = '';
    let eventDataLines = [];

    const flushEvent = () => {
        if (eventDataLines.length === 0) return;
        const payload = eventDataLines.join('\n');
        eventDataLines = [];
        if (payload && payload !== '[DONE]') {
            rawMarkdown += payload;
            if (typeof onUpdate === 'function') onUpdate(rawMarkdown);
        }
    };

    while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });
        const lines = buffer.split(/\r?\n/);
        buffer = lines.pop() || '';
        for (const line of lines) {
            if (line === '') {
                flushEvent();
            } else if (line.startsWith('data:')) {
                eventDataLines.push(line.slice(5));
            }
        }
    }
    flushEvent();
    return rawMarkdown;
}

const CODE_SNIPPETS = {
    java: {
        sout: { text: 'System.out.println(|);', desc: 'System.out.println()' },
        souf: { text: 'System.out.printf("|%n");', desc: 'System.out.printf()' },
        psvm: { text: 'public static void main(String[] args) {\n    |\n}', desc: 'main 方法' },
        fori: { text: 'for (int i = 0; i < |; i++) {\n    \n}', desc: 'for 循环' },
        ifn:  { text: 'if (| == null) {\n    \n}', desc: '判空 if' },
        list: { text: 'List<|> list = new ArrayList<>();', desc: 'ArrayList' },
        map:  { text: 'Map<|, > map = new HashMap<>();', desc: 'HashMap' }
    },
    python: {
        pr:   { text: 'print(|)', desc: 'print()' },
        sout: { text: 'print(|)', desc: 'print()' },
        fori: { text: 'for i in range(|):\n    ', desc: 'for range 循环' },
        def:  { text: 'def |():\n    pass', desc: '定义函数' },
        main: { text: 'if __name__ == "__main__":\n    |', desc: '主入口' }
    },
    javascript: {
        clg:  { text: 'console.log(|);', desc: 'console.log()' },
        sout: { text: 'console.log(|);', desc: 'console.log()' },
        fori: { text: 'for (let i = 0; i < |; i++) {\n    \n}', desc: 'for 循环' },
        fn:   { text: 'function |() {\n    \n}', desc: '函数声明' }
    },
    typescript: {
        clg:  { text: 'console.log(|);', desc: 'console.log()' },
        sout: { text: 'console.log(|);', desc: 'console.log()' },
        fori: { text: 'for (let i = 0; i < |; i++) {\n    \n}', desc: 'for 循环' },
        fn:   { text: 'function |(): void {\n    \n}', desc: '函数声明' }
    },
    cpp: {
        cout: { text: 'cout << | << endl;', desc: 'cout 输出' },
        sout: { text: 'cout << | << endl;', desc: 'cout 输出' },
        fori: { text: 'for (int i = 0; i < |; i++) {\n    \n}', desc: 'for 循环' }
    },
    c: {
        pf:   { text: 'printf("|\\n");', desc: 'printf()' },
        sout: { text: 'printf("|\\n");', desc: 'printf()' },
        fori: { text: 'for (int i = 0; i < |; i++) {\n    \n}', desc: 'for 循环' }
    },
    go: {
        fp:   { text: 'fmt.Println(|)', desc: 'fmt.Println()' },
        sout: { text: 'fmt.Println(|)', desc: 'fmt.Println()' },
        fori: { text: 'for i := 0; i < |; i++ {\n    \n}', desc: 'for 循环' }
    },
    rust: {
        pl:   { text: 'println!("{}", |);', desc: 'println!()' },
        sout: { text: 'println!("{}", |);', desc: 'println!()' },
        fori: { text: 'for i in 0..| {\n    \n}', desc: 'for 循环' }
    }
};

function expandSnippetAt(cm, from, to, templateText) {
    const lineText = cm.getLine(from.line);
    const indentMatch = lineText.match(/^\s*/);
    const baseIndent = indentMatch ? indentMatch[0] : '';
    const lines = templateText.split('\n').map((l, idx) => idx === 0 ? l : baseIndent + l);
    const joined = lines.join('\n');
    const cursorIdx = joined.indexOf('|');
    const cleanText = joined.replace('|', '');

    cm.replaceRange(cleanText, from, to, '+snippet');
    if (cursorIdx !== -1) {
        const beforeCursor = cleanText.slice(0, cursorIdx).split('\n');
        const targetLine = from.line + beforeCursor.length - 1;
        const targetCh = (beforeCursor.length === 1 ? from.ch : 0) + beforeCursor[beforeCursor.length - 1].length;
        cm.setCursor({ line: targetLine, ch: targetCh });
    }
}

function getWordBeforeCursor(cm) {
    const cur = cm.getCursor();
    const line = cm.getLine(cur.line);
    const prefix = line.slice(0, cur.ch);
    const match = prefix.match(/[a-zA-Z_][a-zA-Z0-9_]*$/);
    if (!match) return null;
    return {
        word: match[0],
        from: { line: cur.line, ch: cur.ch - match[0].length },
        to: cur
    };
}

function attachSnippetSupport(editor, getLangFn) {
    if (!editor) return;

    const showSnippetHints = (cm) => {
        if (typeof CodeMirror.showHint !== 'function') return;
        const token = getWordBeforeCursor(cm);
        if (!token || token.word.length < 2) return;
        const lang = (getLangFn() || 'java').toLowerCase();
        const dict = CODE_SNIPPETS[lang] || {};
        const lower = token.word.toLowerCase();
        const list = Object.entries(dict)
            .filter(([key]) => key.startsWith(lower))
            .map(([key, item]) => ({
                text: key,
                displayText: key + '  →  ' + item.desc,
                hint: (cmInstance) => expandSnippetAt(cmInstance, token.from, token.to, item.text)
            }));
        if (list.length === 0) return;
        CodeMirror.showHint(cm, () => ({
            list,
            from: token.from,
            to: token.to
        }), { completeSingle: false });
    };

    editor.addKeyMap({
        Tab: (cm) => {
            const token = getWordBeforeCursor(cm);
            const lang = (getLangFn() || 'java').toLowerCase();
            const dict = CODE_SNIPPETS[lang] || {};
            if (token && dict[token.word]) {
                expandSnippetAt(cm, token.from, token.to, dict[token.word].text);
                return;
            }
            if (cm.somethingSelected()) {
                cm.indentSelection('add');
            } else {
                cm.replaceSelection('    ', 'end');
            }
        },
        'Ctrl-Space': (cm) => showSnippetHints(cm)
    });

    editor.on('inputRead', (cm, change) => {
        if (change.origin === '+input' && change.text && /^[a-zA-Z_]$/.test(change.text[0])) {
            showSnippetHints(cm);
        }
    });
}

// ==================== Code Sandbox ====================
function initCodeEditor() {
    const textarea = document.getElementById('code-editor');
    const getSandboxLang = () => document.getElementById('code-language')?.value || 'python';

    codeEditor = CodeMirror.fromTextArea(textarea, {
        mode: getEditorMode(getSandboxLang()),
        theme: 'dracula',
        lineNumbers: true,
        styleActiveLine: true,
        matchBrackets: true,
        autoCloseBrackets: true,
        indentUnit: 4,
        tabSize: 4,
        indentWithTabs: false,
        lineWrapping: true,
        extraKeys: {
            "Alt-F": "findPersistent"
        }
    });

    attachSnippetSupport(codeEditor, getSandboxLang);
    updateCodePlaceholder();
    initSandboxResizer();
    initSandboxColumnResizer();

    document.getElementById('code-language').addEventListener('change', function() {
        updateEditorMode(this.value);
        updateCodePlaceholder();
    });
}

function initSandboxResizer() {
    const resizer = document.getElementById('sandbox-terminal-resizer');
    const terminal = document.getElementById('sandbox-terminal');
    const panel = document.getElementById('file-drop-zone');
    if (!resizer || !terminal || !panel) return;

    try {
        const savedH = parseInt(localStorage.getItem('sandbox_terminal_height'), 10);
        if (isFinite(savedH) && savedH >= 80 && savedH <= 460) {
            terminal.style.height = savedH + 'px';
        }
    } catch (e) {}

    let startY = 0, startH = 0, dragging = false;
    resizer.addEventListener('pointerdown', (e) => {
        dragging = true;
        startY = e.clientY;
        startH = terminal.getBoundingClientRect().height;
        resizer.classList.add('dragging');
        if (resizer.setPointerCapture) resizer.setPointerCapture(e.pointerId);
    });

    resizer.addEventListener('pointermove', (e) => {
        if (!dragging) return;
        const maxH = Math.max(140, panel.getBoundingClientRect().height - 210);
        const nextH = Math.min(Math.max(80, startH + (startY - e.clientY)), maxH);
        terminal.style.height = nextH + 'px';
        if (codeEditor) codeEditor.refresh();
    });

    const stopResize = () => {
        if (!dragging) return;
        dragging = false;
        resizer.classList.remove('dragging');
        try {
            localStorage.setItem('sandbox_terminal_height', String(Math.round(terminal.getBoundingClientRect().height)));
        } catch (e) {}
        if (codeEditor) codeEditor.refresh();
    };
    resizer.addEventListener('pointerup', stopResize);
    resizer.addEventListener('pointercancel', stopResize);
}

function initSandboxColumnResizer() {
    const resizer = document.getElementById('sandbox-col-resizer');
    const grid = document.querySelector('#sandbox-tab .sandbox-grid');
    if (!resizer || !grid) return;

    try {
        const savedRatio = parseFloat(localStorage.getItem('sandbox_left_ratio'));
        if (isFinite(savedRatio) && savedRatio >= 35 && savedRatio <= 75) {
            grid.style.setProperty('--sandbox-left-width', savedRatio + '%');
        }
    } catch (e) {}

    let dragging = false;
    resizer.addEventListener('pointerdown', (e) => {
        dragging = true;
        resizer.classList.add('dragging');
        if (resizer.setPointerCapture) resizer.setPointerCapture(e.pointerId);
    });

    resizer.addEventListener('pointermove', (e) => {
        if (!dragging) return;
        const rect = grid.getBoundingClientRect();
        if (rect.width <= 0) return;
        const pct = ((e.clientX - rect.left) / rect.width) * 100;
        const clamped = Math.min(Math.max(pct, 35), 75);
        grid.style.setProperty('--sandbox-left-width', clamped.toFixed(2) + '%');
        if (codeEditor) codeEditor.refresh();
    });

    const stopResize = () => {
        if (!dragging) return;
        dragging = false;
        resizer.classList.remove('dragging');
        try {
            const val = parseFloat(grid.style.getPropertyValue('--sandbox-left-width'));
            if (isFinite(val)) localStorage.setItem('sandbox_left_ratio', String(val));
        } catch (e) {}
        if (codeEditor) codeEditor.refresh();
    };
    resizer.addEventListener('pointerup', stopResize);
    resizer.addEventListener('pointercancel', stopResize);
}

function getEditorMode(language) {
    const modeMap = {
        'python': 'python',
        'java': 'text/x-java',
        'javascript': 'javascript',
        'js': 'javascript',
        'typescript': 'text/typescript',
        'ts': 'text/typescript',
        'cpp': 'text/x-c++src',
        'c++': 'text/x-c++src',
        'c': 'text/x-csrc',
        'go': 'go',
        'rust': 'rust',
        'rs': 'rust'
    };
    return modeMap[(language || '').toLowerCase()] || 'text/x-csrc';
}

function updateEditorMode(language) {
    if (codeEditor) {
        codeEditor.setOption('mode', getEditorMode(language));
    }
}

function ensureDetailCodeEditor() {
    if (detailCodeEditor || typeof CodeMirror === 'undefined') return detailCodeEditor;
    const textarea = document.getElementById('detail-code-editor');
    if (!textarea) return null;
    detailCodeEditor = CodeMirror.fromTextArea(textarea, {
        mode: 'text/x-java',
        theme: 'dracula',
        lineNumbers: true,
        styleActiveLine: true,
        matchBrackets: true,
        autoCloseBrackets: true,
        indentUnit: 4,
        tabSize: 4,
        indentWithTabs: false,
        lineWrapping: true
    });
    attachSnippetSupport(detailCodeEditor, () => document.getElementById('detail-language')?.value || 'java');
    return detailCodeEditor;
}

function setDetailEditorValue(code, language) {
    const editor = ensureDetailCodeEditor();
    if (editor) {
        if (language) {
            editor.setOption('mode', getEditorMode(language));
        }
        editor.setValue(code || '');
        setTimeout(() => editor.refresh(), 10);
    } else {
        const textarea = document.getElementById('detail-code-editor');
        if (textarea) textarea.value = code || '';
    }
}

function getDetailEditorValue() {
    return detailCodeEditor
        ? detailCodeEditor.getValue()
        : (document.getElementById('detail-code-editor')?.value || '');
}

function updateCodePlaceholder() {
    if (!codeEditor) return;
    
    const lang = document.getElementById('code-language').value;
    const placeholders = {
        python: '# Python 示例\nprint("Hello, World!")\n\nfor i in range(5):\n    print(f"Number: {i}")',
        java: 'public class Main {\n    public static void main(String[] args) {\n        System.out.println("Hello, World!");\n    }\n}',
        javascript: '// JavaScript 示例\nconsole.log("Hello, World!");\n\nfor (let i = 0; i < 5; i++) {\n    console.log("Number: " + i);\n}',
        typescript: '// TypeScript 示例\nconst greet = (name: string): string => {\n    return `Hello, ${name}!`;\n};\n\nconsole.log(greet("World"));',
        cpp: '#include <iostream>\nusing namespace std;\n\nint main() {\n    cout << "Hello, World!" << endl;\n    return 0;\n}',
        c: '#include <stdio.h>\n\nint main() {\n    printf("Hello, World!\\n");\n    return 0;\n}',
        go: 'package main\n\nimport "fmt"\n\nfunc main() {\n    fmt.Println("Hello, World!")\n}',
        rust: 'fn main() {\n    println!("Hello, World!");\n}',
    };
    
    const currentValue = codeEditor.getValue();
    if (!currentValue || Object.values(placeholders).includes(currentValue)) {
        codeEditor.setValue(placeholders[lang] || '');
        requestAnimationFrame(() => codeEditor.refresh());
        setTimeout(() => codeEditor.refresh(), 60);
    }
}

async function executeCode() {
    const outputDiv = document.getElementById('code-output');
    outputDiv.textContent = '⏳ 正在执行...';
    const code = codeEditor.getValue();
    const language = document.getElementById('code-language').value;
    const timeout = parseInt(document.getElementById('code-timeout').value);

    if (!code.trim()) { outputDiv.textContent = '❌ 请先输入代码'; return; }

    try {
        const res = await fetch(API + '/api/sandbox/execute', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ language, code, timeout })
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const d = data.data;
            let badge = '';
            if (d.status === 'SUCCESS') badge = '✅ 执行成功';
            else if (d.status === 'TIMEOUT') badge = ' 执行超时';
            else badge = '❌ 执行失败';
            outputDiv.textContent = badge + '\n\n' + (d.output || '') + (d.error ? '\n\n[错误]\n' + d.error : '');
        } else {
            outputDiv.textContent = '❌ ' + (data.msg || '执行失败');
        }
    } catch (err) {
        outputDiv.textContent = '❌ 网络错误: ' + err.message;
    }
}

async function analyzeCode(type) {
    const resultDiv = document.getElementById('analysis-result');
    resultDiv.innerHTML =
        '<div class="chat-thought-bar is-thinking">' +
            '<span class="chat-thought-icon">✦</span>' +
            '<span class="chat-thought-label">正在分析代码...</span>' +
        '</div>';
    const code = codeEditor.getValue();
    const language = document.getElementById('code-language').value;

    if (!code.trim()) {
        resultDiv.innerHTML = '<div class="judge-error-box">❌ 请先输入代码</div>';
        return;
    }

    try {
        const res = await fetch(API + '/api/sandbox/analyze', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ language, code, analysisType: type })
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const result = data.data.content || '';
            resultDiv.innerHTML = renderChatMarkdown(result);
        } else {
            resultDiv.innerHTML = '<div class="judge-error-box">❌ ' + escapeHtml(data.msg || '分析失败') + '</div>';
        }
    } catch (err) {
        resultDiv.innerHTML = '<div class="judge-error-box">❌ 网络错误：' + escapeHtml(err.message) + '</div>';
    }
}

async function handleFileUpload(files) {
    if (!files || files.length === 0) return;
    const resultDiv = document.getElementById('upload-result');
    resultDiv.textContent = '⏳ 正在上传解析...';

    const formData = new FormData();
    for (const file of files) { formData.append('files', file); }

    try {
        const res = await fetch(API + '/api/file/upload/batch', {
            method: 'POST',
            headers: { 'Authorization': 'Bearer ' + token },
            body: formData
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const firstFile = data.data[0];
            if (firstFile && firstFile.content) {
                codeEditor.setValue(firstFile.content);
                // Auto-detect language
                const langMap = { 
                    java: 'java', python: 'python', 
                    js: 'javascript', javascript: 'javascript',
                    ts: 'typescript', typescript: 'typescript',
                    cpp: 'cpp', 'c++': 'cpp', cc: 'cpp',
                    c: 'c',
                    go: 'go',
                    rs: 'rust', rust: 'rust'
                };
                const detected = firstFile.language || '';
                if (langMap[detected]) {
                    document.getElementById('code-language').value = langMap[detected];
                    updateEditorMode(langMap[detected]);
                }
                resultDiv.textContent = '✅ 已加载: ' + firstFile.fileName + ' (' + firstFile.language + ')';
            } else {
                resultDiv.textContent = '✅ 上传成功';
            }
        } else {
            resultDiv.textContent = '❌ ' + (data.msg || '上传失败');
        }
    } catch (err) {
        resultDiv.textContent = '❌ 网络错误: ' + err.message;
    }
}

// Drag & drop support
const dropZone = document.getElementById('file-drop-zone');
dropZone.addEventListener('dragover', (e) => { e.preventDefault(); dropZone.style.borderColor = 'var(--primary)'; });
dropZone.addEventListener('dragleave', () => { dropZone.style.borderColor = 'var(--border)'; });
dropZone.addEventListener('drop', (e) => {
    e.preventDefault();
    dropZone.style.borderColor = 'var(--border)';
    handleFileUpload(e.dataTransfer.files);
});

// ==================== History ====================
function openChatHistoryModal() {
    document.getElementById('chat-history-modal')?.classList.remove('hidden');
    loadChatHistory();
}

function closeChatHistoryModal() {
    document.getElementById('chat-history-modal')?.classList.add('hidden');
}

function openCodeHistoryModal() {
    document.getElementById('code-history-modal')?.classList.remove('hidden');
    loadHistory();
}

function closeCodeHistoryModal() {
    document.getElementById('code-history-modal')?.classList.add('hidden');
}

function switchHistoryTab(tabId) {
    if (tabId === 'chat-history') openChatHistoryModal();
    else if (tabId === 'code-history') openCodeHistoryModal();
}

async function loadChatHistory() {
    const container = document.getElementById('chat-history-list');
    container.innerHTML = '<div style="text-align: center; color: var(--text-light); padding: 40px;">加载中...</div>';
    
    try {
        const res = await fetch(API + '/api/history/list?page=1&size=20', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        
        if (data.code === 200 && data.data && data.data.sessions) {
            const sessions = data.data.sessions;
            if (sessions.length === 0) {
                container.innerHTML = '<div style="text-align: center; color: #94a3b8; padding: 40px;">暂无对话历史</div>';
                return;
            }
            
            container.innerHTML = sessions.map(session => {
                const rawTime = session.createTime || session.updateTime || '-';
                const time = String(rawTime).replace('T', ' ').slice(0, 16);
                const messageCount = session.messageCount || 0;
                return '<div class="history-item" onclick="loadSession(\'' + session.sessionId + '\')">' +
                    '<div class="history-item-title"> ' + escapeHtml(session.title || '对话 #' + session.sessionId.slice(-6)) + '</div>' +
                    '<div class="history-item-meta">' +
                        '<span>📅 ' + time + '</span>' +
                        '<span> ' + messageCount + ' 条消息</span>' +
                    '</div>' +
                    '</div>';
            }).join('');
        } else {
            container.innerHTML = '<div style="text-align: center; color: var(--danger); padding: 40px;">加载失败</div>';
        }
    } catch (err) {
        container.innerHTML = '<div style="text-align: center; color: var(--danger); padding: 40px;">加载失败: ' + err.message + '</div>';
    }
}

async function loadSession(sessionId) {
    try {
        const res = await fetch(API + '/api/history/session/' + sessionId, {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        
        if (data.code === 200 && data.data && data.data.history) {
            closeChatHistoryModal();
            switchTab('chat-tab');
            
            // 设置当前会话 ID
            currentSessionId = sessionId;
            
            // 清空聊天区域
            const msgDiv = document.getElementById('chat-messages');
            msgDiv.innerHTML = '';
            
            // 加载历史消息
            data.data.history.forEach(msg => {
                if (msg.role && msg.message) {
                    appendMessage(msg.role, msg.message);
                }
            });
            
            // 更新会话列表
            updateSessionChips();
            
            showToast('已加载历史对话', 'success');
        } else {
            showToast('加载失败: ' + (data.msg || '未知错误'), 'error');
        }
    } catch (err) {
        showToast('加载失败: ' + err.message, 'error');
    }
}

async function loadHistory() {
    const tbody = document.getElementById('history-tbody');
    tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--text-light);">加载中...</td></tr>';

    try {
        const res = await fetch(API + '/api/sandbox/history?page=1&size=15', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data && data.data.records) {
            const records = data.data.records;
            if (records.length === 0) {
                tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--text-light);">暂无执行记录</td></tr>';
                return;
            }
            tbody.innerHTML = records.map(r => {
                let badge = '<span class="status-badge success">成功</span>';
                if (r.status === 'FAILED') badge = '<span class="status-badge failed">失败</span>';
                else if (r.status === 'TIMEOUT') badge = '<span class="status-badge timeout">超时</span>';
                const output = r.output ? r.output.substring(0, 60) + (r.output.length > 60 ? '...' : '') : '-';
                return '<tr>' +
                    '<td>' + (r.language || '-') + '</td>' +
                    '<td>' + badge + '</td>' +
                    '<td style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;" title="' + escapeHtml(r.output||'') + '">' + escapeHtml(output) + '</td>' +
                    '<td>' + (r.executionTime ? r.executionTime + 'ms' : '-') + '</td>' +
                    '<td>' + String(r.createTime || '-').replace('T', ' ').slice(0, 16) + '</td>' +
                    '</tr>';
            }).join('');
        }
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--danger);">加载失败: ' + err.message + '</td></tr>';
    }
}

// ==================== Question Bank ====================
let currentQuestionId = null;
let currentQuestionSampleInput = '';
let currentFavState = { favorited: false, wrong: false };

const PROBLEM_TYPE_LABELS = {
    'CODE_COMPLETION': '补全代码',
    'OUTPUT_PREDICTION': '输出预测',
    'DEBUG': '调试找错',
    'FILL_BLANK': '填空题'
};

async function updateQuestionCodeTemplate(questionId, language) {
    try {
        const res = await fetch(API + '/api/question/' + questionId + '/template?language=' + language, {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            setDetailEditorValue(data.data.templateCode || '', language);
        } else {
            console.log('Failed to get template for language:', language);
        }
    } catch (err) {
        console.error('Error updating code template:', err);
    }
}

async function searchQuestions(locateQuestionId) {
    const container = document.getElementById('question-list');
    container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:60px;">加载中...</div>';
    const keyword = document.getElementById('question-search').value;
    const difficulty = document.getElementById('question-difficulty').value;
    const category = document.getElementById('question-category').value;
    const problemType = document.getElementById('question-problem-type') ? document.getElementById('question-problem-type').value : '';

    try {
        let url = API + '/api/question/list?page=1&size=50';
        if (difficulty) url += '&difficulty=' + difficulty;
        if (category) url += '&category=' + category;
        if (problemType) url += '&problemType=' + problemType;
        if (keyword) url += '&keyword=' + encodeURIComponent(keyword);

        const res = await fetch(url, { headers: { 'Authorization': 'Bearer ' + token } });
        const data = await res.json();
        if (data.code === 200 && data.data && data.data.records) {
            const records = data.data.records;
            // 更新题目总数
            const countEl = document.getElementById('question-count');
            if (countEl) countEl.textContent = records.length + ' 题';

            if (records.length === 0) {
                container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:60px;">暂无匹配题目</div>';
                return;
            }
            let html = '';
            records.forEach(q => {
                let diffCls = 'easy';
                let diffLabel = '简单';
                if (q.difficulty === 'MEDIUM') { diffLabel = '中等'; diffCls = 'medium'; }
                else if (q.difficulty === 'HARD') { diffLabel = '困难'; diffCls = 'hard'; }

                const passRate = q.passRate !== undefined ? q.passRate.toFixed(1) + '%' : '-';
                const typeLabel = PROBLEM_TYPE_LABELS[q.problemType] || q.problemType || '补全代码';

                // 确定状态指示（后面可以加上已通过/未通过）
                let statusIcon = ''; // 空表示未做过

                const isTarget = (locateQuestionId && q.id === locateQuestionId);
                html += '<div class="question-list-item' + (isTarget ? ' highlight-card' : '') + '" onclick="openQuestionDetail(' + q.id + ')" data-id="' + q.id + '">' +
                    '<div class="col-status">' + statusIcon + '</div>' +
                    '<div class="col-title">' + escapeHtml(q.title) + '</div>' +
                    '<div class="col-difficulty ' + diffCls + '">' + diffLabel + '</div>' +
                    '<div class="col-passrate">' + passRate + '</div>' +
                    '<div class="col-type">' + typeLabel + '</div>' +
                '</div>';
            });
            container.innerHTML = html;

            if (locateQuestionId) {
                const targetCard = container.querySelector('[data-id="' + locateQuestionId + '"]');
                if (targetCard) {
                    targetCard.scrollIntoView({ behavior: 'smooth', block: 'center' });
                }
            }
        }
    } catch (err) {
        container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">加载失败: ' + err.message + '</div>';
    }
}

async function openQuestionDetail(id, isFromWrongBook = false) {
    currentQuestionId = id;
    try {
        const res = await fetch(API + '/api/question/' + id, {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const q = data.data;
            document.getElementById('detail-title').textContent = q.title;
            let diffLabel = '简单';
            let diffCls = 'easy';
            if (q.difficulty === 'MEDIUM') { diffLabel = '中等'; diffCls = 'medium'; }
            else if (q.difficulty === 'HARD') { diffLabel = '困难'; diffCls = 'hard'; }

            const typeLabel = PROBLEM_TYPE_LABELS[q.problemType] || q.problemType || '';
            const passRate = (q.submitCount > 0) ? ((q.acceptCount / q.submitCount * 100).toFixed(1) + '%') : '0%';

            document.getElementById('detail-meta').innerHTML =
                '<span class="diff-badge ' + diffCls + '">' + diffLabel + '</span>' +
                '<span class="detail-meta-pill">' + escapeHtml(q.category || '未分类') + '</span>' +
                (q.tags ? '<span class="detail-meta-pill">' + escapeHtml(q.tags) + '</span>' : '') +
                '<span class="detail-meta-pill">通过率 ' + passRate + '</span>' +
                (typeLabel ? '<span class="detail-meta-pill">' + escapeHtml(typeLabel) + '</span>' : '');

            document.getElementById('detail-desc').innerHTML = renderChatMarkdown(q.description || '');

            // 重置并显示测试用例预览
            const testWrapEl = document.getElementById('detail-testcases');
            const testListEl = document.getElementById('detail-testcases-list');
            testWrapEl.style.display = 'none';
            testListEl.innerHTML = '';
            currentQuestionSampleInput = '';
            if (q.testCases) {
                try {
                    const testCases = JSON.parse(q.testCases);
                    if (Array.isArray(testCases) && testCases.length > 0) {
                        currentQuestionSampleInput = testCases[0].input || '';
                        let tcHtml = '';
                        testCases.forEach((tc, i) => {
                            const rawName = (tc.name || '').trim();
                            const defaultTitle = '示例 ' + (i + 1);
                            const showExtraName = rawName && rawName !== defaultTitle && rawName !== ('示例' + (i + 1));
                            tcHtml += '<div class="detail-tc-card">' +
                                '<div class="detail-tc-title">' + defaultTitle + (showExtraName ? ' · ' + escapeHtml(rawName) : '') + '</div>' +
                                '<div class="detail-tc-row"><span class="detail-tc-label">输入：</span><code class="detail-tc-in">' + escapeHtml(tc.input || '') + '</code></div>' +
                                '<div class="detail-tc-row"><span class="detail-tc-label">期望输出：</span><code class="detail-tc-out">' + escapeHtml(tc.expected || '') + '</code></div>' +
                            '</div>';
                        });
                        testListEl.innerHTML = tcHtml;
                        testWrapEl.style.display = '';
                    }
                } catch(e) {}
            }

            // 重置并显示提示
            const hintsWrapEl = document.getElementById('detail-hints-section');
            hintsWrapEl.style.display = 'none';
            if (q.hints) {
                document.getElementById('detail-hints').textContent = q.hints;
                hintsWrapEl.style.display = '';
            }

            // 加载代码模板
            let initialCode = q.templateCode || '';
            if (isFromWrongBook) {
                try {
                    const submissionRes = await fetch(API + '/api/submission/latest?questionId=' + id, {
                        headers: { 'Authorization': 'Bearer ' + token }
                    });
                    const submissionData = await submissionRes.json();
                    if (submissionData.code === 200 && submissionData.data && submissionData.data.code) {
                        initialCode = submissionData.data.code;
                    }
                } catch (err) {
                    // 回退使用题目默认模板
                }
            }

            // 隐藏之前的结果
            document.getElementById('submit-result').style.display = 'none';
            document.getElementById('answer-section').style.display = 'none';
            const answerPre = document.getElementById('answer-code');
            if (answerPre) answerPre.textContent = '';

            // 设置语言
            if (q.language) {
                const langMap = { 'java': 'java', 'python': 'python', 'javascript': 'javascript', 'js': 'javascript', 'typescript': 'typescript', 'ts': 'typescript', 'cpp': 'cpp', 'c++': 'cpp', 'c': 'c', 'go': 'go', 'rust': 'rust', 'rs': 'rust' };
                const mappedLang = langMap[q.language.toLowerCase()] || q.language;
                const langSelect = document.getElementById('detail-language');
                if (langSelect) {
                    for (let i = 0; i < langSelect.options.length; i++) {
                        if (langSelect.options[i].value === mappedLang) {
                            langSelect.value = mappedLang;
                            break;
                        }
                    }
                }
            }

            const langSelect = document.getElementById('detail-language');
            if (langSelect) {
                langSelect.onchange = function() {
                    updateQuestionCodeTemplate(q.id, this.value);
                };
            }

            currentFavState = { favorited: false, wrong: false };
            await checkFavoriteStatus(id);

            document.getElementById('question-detail-modal').classList.remove('hidden');
            setDetailEditorValue(initialCode, langSelect ? langSelect.value : q.language);
        }
    } catch (err) {
        showToast('加载题目失败: ' + err.message, 'error');
    }
}

function closeQuestionDetail() {
    document.getElementById('question-detail-modal').classList.add('hidden');
    currentQuestionId = null;
}

function toggleAnswerSection() {
    const content = document.getElementById('answer-code-content');
    const icon = document.getElementById('answer-toggle-icon');
    const isHidden = content.style.display === 'none' || content.style.display === '';
    content.style.display = isHidden ? 'block' : 'none';
    icon.textContent = isHidden ? '▲' : '▼';
    // 首次展开且还没有内容时，按需加载参考答案
    const pre = document.getElementById('answer-code');
    if (isHidden && pre && !pre.textContent.trim()) {
        loadAnswer();
    }
}

// 加载参考答案（后端仅在已通过该题或教师/管理员时返回）
async function loadAnswer() {
    if (!currentQuestionId) return;
    const section = document.getElementById('answer-section');
    const content = document.getElementById('answer-code-content');
    const pre = document.getElementById('answer-code');
    if (!section || !pre) return;

    section.style.display = 'block';
    if (content) content.style.display = 'block';
    pre.textContent = '加载中...';

    try {
        const res = await fetch(API + '/api/question/' + currentQuestionId + '/answer', {
            headers: authHeaders()
        });
        const data = await res.json();
        if (data.code === 200 && data.data && data.data.answerCode) {
            pre.textContent = data.data.answerCode;
        } else {
            pre.textContent = data.msg || '暂无参考答案';
        }
    } catch (e) {
        pre.textContent = '加载失败：' + e.message;
    }
}

async function checkFavoriteStatus(questionId) {
    try {
        const [favRes, wrongRes] = await Promise.all([
            fetch(API + '/api/favorite/check?questionId=' + questionId + '&type=FAVORITE', { headers: { 'Authorization': 'Bearer ' + token } }),
            fetch(API + '/api/favorite/check?questionId=' + questionId + '&type=WRONG', { headers: { 'Authorization': 'Bearer ' + token } })
        ]);
        const favData = await favRes.json();
        const wrongData = await wrongRes.json();
        currentFavState.favorited = favData.data === true;
        currentFavState.wrong = wrongData.data === true;
        updateFavButtons();
    } catch (e) {
        // 忽略检查失败
    }
}

function updateFavButtons() {
    const btnFav = document.getElementById('btn-fav');
    const btnWrong = document.getElementById('btn-wrong');
    btnFav.textContent = currentFavState.favorited ? '⭐ 已收藏' : '⭐ 收藏';
    btnFav.style.background = currentFavState.favorited ? 'rgba(234,179,8,.3)' : '';
    btnWrong.textContent = currentFavState.wrong ? '❌ 已加入错题本' : '❌ 加入错题本';
    btnWrong.style.background = currentFavState.wrong ? 'rgba(239,68,68,.3)' : '';
}

async function toggleFavorite() {
    if (!currentQuestionId) return;
    if (currentFavState.favorited) {
        await callFavAPI('DELETE', 'remove', 'FAVORITE');
        currentFavState.favorited = false;
    } else {
        await callFavAPI('POST', 'add', 'FAVORITE');
        currentFavState.favorited = true;
    }
    updateFavButtons();
}

async function toggleWrong() {
    if (!currentQuestionId) return;
    if (currentFavState.wrong) {
        await callFavAPI('DELETE', 'remove', 'WRONG');
        currentFavState.wrong = false;
    } else {
        await callFavAPI('POST', 'add', 'WRONG');
        currentFavState.wrong = true;
    }
    updateFavButtons();
}

async function callFavAPI(method, action, type) {
    try {
        let res;
        if (method === 'POST') {
            res = await fetch(API + '/api/favorite/add', {
                method: 'POST',
                headers: authHeaders(),
                body: JSON.stringify({ questionId: currentQuestionId, type: type, notes: '' })
            });
        } else {
            res = await fetch(API + '/api/favorite/remove?questionId=' + currentQuestionId + '&type=' + type, {
                method: 'DELETE',
                headers: { 'Authorization': 'Bearer ' + token }
            });
        }
        const data = await res.json();
        if (data.code === 200) {
            showToast(action === 'add' ? '操作成功' : '已移除', 'success');
        }
    } catch (err) {
        showToast('操作失败: ' + err.message, 'error');
    }
}

async function runSampleTest() {
    if (!currentQuestionId) return;
    const code = getDetailEditorValue();
    if (!code.trim()) { showToast('请先编写代码', 'error'); return; }

    const resultDiv = document.getElementById('submit-result');
    resultDiv.style.display = 'block';
    resultDiv.style.padding = '12px 16px';
    resultDiv.style.background = '#f8fafc';
    resultDiv.style.color = '#334155';
    resultDiv.textContent = '⏳ 正在运行示例自测...';

    try {
        const res = await fetch(API + '/api/sandbox/execute', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({
                code: code,
                language: document.getElementById('detail-language').value,
                input: currentQuestionSampleInput || '',
                timeout: 5
            })
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const exec = data.data;
            const ok = exec.status === 'SUCCESS';
            resultDiv.style.background = ok ? '#f0fdf4' : '#fef2f2';
            resultDiv.style.color = ok ? '#15803d' : '#b91c1c';
            const out = exec.output || exec.error || '（无输出）';
            resultDiv.innerHTML = '<div style="font-weight:600;margin-bottom:4px;">' +
                (ok ? '✅ 自测运行完成' : '❌ 自测运行出错') +
                (exec.executionTime != null ? ' (' + exec.executionTime + 'ms)' : '') +
                '</div><pre style="margin:0;white-space:pre-wrap;font-family:Consolas,monospace;font-size:12px;">' + escapeHtml(out) + '</pre>';
        } else {
            resultDiv.style.background = '#fef2f2';
            resultDiv.style.color = '#b91c1c';
            resultDiv.textContent = '❌ 自测失败: ' + (data.msg || '未知错误');
        }
    } catch (err) {
        resultDiv.style.background = '#fef2f2';
        resultDiv.style.color = '#b91c1c';
        resultDiv.textContent = '❌ 自测异常: ' + err.message;
    }
}

function renderJudgeResult(sub) {
    const isPass = sub.status === 'PASS';
    const raw = String(sub.output || '').replace(/\r\n/g, '\n').trim();
    const timeMatch = raw.match(/耗时[:：]\s*([^\n]+)/);
    const summaryMatch = raw.match(/(\d+\/\d+\s*个测试用例通过)/);
    const timeText = timeMatch ? timeMatch[1].trim() : (sub.executionTime != null ? sub.executionTime + 'ms' : '');
    const summaryText = summaryMatch ? summaryMatch[1] : '';

    // 拆出逐条测试用例
    const cleaned = raw
        .replace(/(\d+\/\d+\s*个测试用例通过)/g, '')
        .replace(/耗时[:：]\s*[^\n]+/g, '')
        .trim();
    const caseBlocks = cleaned.split(/(?=[✅❌]\s*测试用例\s*\d+)/).map(s => s.trim()).filter(Boolean);

    let bodyHtml = '';
    if (caseBlocks.length > 0 && /^[✅❌]\s*测试用例/.test(caseBlocks[0])) {
        bodyHtml = caseBlocks.map(block => {
            const lines = block.split('\n').map(l => l.trim()).filter(Boolean);
            const title = lines[0] || '';
            const ok = title.startsWith('✅');
            const rowsHtml = lines.slice(1).map(line => {
                const idx = line.search(/[:：]/);
                if (idx > 0) {
                    const k = line.slice(0, idx).trim();
                    const v = line.slice(idx + 1).trim();
                    return '<div class="judge-kv-row"><span class="judge-k">' + escapeHtml(k) + '：</span><code class="judge-v">' + escapeHtml(v) + '</code></div>';
                }
                return '<div class="judge-kv-row">' + escapeHtml(line) + '</div>';
            }).join('');
            return '<div class="judge-case-card ' + (ok ? 'is-pass' : 'is-fail') + '">' +
                '<div class="judge-case-title">' + escapeHtml(title) + '</div>' +
                rowsHtml +
            '</div>';
        }).join('');
    } else {
        bodyHtml = '<pre class="judge-raw-pre">' + escapeHtml(cleaned || raw || '判题完成') + '</pre>';
    }

    return '<div class="judge-header">' +
        '<div class="judge-header-left">' +
            '<span class="judge-status-pill ' + (isPass ? 'is-pass' : 'is-fail') + '">' + (isPass ? '✅ 通过' : '❌ 未通过') + '</span>' +
            (summaryText ? '<span class="judge-summary-text">' + escapeHtml(summaryText) + '</span>' : '') +
        '</div>' +
        (timeText ? '<span class="judge-time-text">⏱ ' + escapeHtml(timeText) + '</span>' : '') +
    '</div>' +
    '<div class="judge-cases-list">' + bodyHtml + '</div>';
}

async function submitCode() {
    if (!currentQuestionId) return;
    const code = getDetailEditorValue();
    if (!code.trim()) { showToast('请先编写代码', 'error'); return; }

    const resultDiv = document.getElementById('submit-result');
    resultDiv.style.display = 'block';
    resultDiv.className = 'judge-result-panel';
    resultDiv.style.background = '';
    resultDiv.style.color = '';
    resultDiv.innerHTML = '<div class="judge-loading">⏳ 正在提交判题...</div>';

    try {
        const res = await fetch(API + '/api/submission/submit', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ questionId: currentQuestionId, code: code, language: document.getElementById('detail-language').value })
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const sub = data.data;
            resultDiv.innerHTML = renderJudgeResult(sub);
            if (sub.status === 'PASS') {
                loadAnswer();
                if (currentFavState.wrong) {
                    await toggleWrong();
                }
            } else {
                if (!currentFavState.wrong) {
                    await toggleWrong();
                }
            }
        } else {
            resultDiv.innerHTML = '<div class="judge-error-box">❌ 提交失败：' + escapeHtml(data.msg || '未知错误') + '</div>';
        }
    } catch (err) {
        resultDiv.innerHTML = '<div class="judge-error-box">❌ 网络错误：' + escapeHtml(err.message) + '</div>';
    }
}

// ==================== Submissions ====================
function openSubmissionHistoryModal() {
    document.getElementById('submission-history-modal')?.classList.remove('hidden');
    loadSubmissions();
}

function closeSubmissionHistoryModal() {
    document.getElementById('submission-history-modal')?.classList.add('hidden');
}

async function loadSubmissions() {
    const tbody = document.getElementById('submission-tbody');
    tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:#94a3b8;">加载中...</td></tr>';

    try {
        const res = await fetch(API + '/api/submission/history?page=1&size=15', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data && data.data.records) {
            const records = data.data.records;
            if (records.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:#94a3b8;">暂无提交记录</td></tr>';
                return;
            }
            tbody.innerHTML = records.map(r => {
                let badge = '<span class="status-badge success">通过</span>';
                if (r.status === 'FAIL') badge = '<span class="status-badge failed">未通过</span>';
                else if (r.status === 'ERROR') badge = '<span class="status-badge timeout">错误</span>';
                const output = r.output ? r.output.substring(0, 50) + (r.output.length > 50 ? '...' : '') : '-';
                return '<tr>' +
                    '<td style="cursor:pointer;color:var(--primary);" onclick="closeSubmissionHistoryModal();openQuestionDetail(' + r.questionId + ')">' + escapeHtml(r.questionTitle || '题目#' + r.questionId) + '</td>' +
                    '<td>' + (r.language || '-') + '</td>' +
                    '<td>' + badge + '</td>' +
                    '<td>' + (r.score !== undefined ? r.score : '-') + '</td>' +
                    '<td style="max-width:180px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;" title="' + escapeHtml(r.output||'') + '">' + escapeHtml(output) + '</td>' +
                    '<td>' + (r.executionTime ? r.executionTime + 'ms' : '-') + '</td>' +
                    '<td>' + String(r.createTime || '-').replace('T', ' ').slice(0, 16) + '</td>' +
                    '</tr>';
            }).join('');
        }
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:var(--danger);">加载失败: ' + err.message + '</td></tr>';
    }
}

// ==================== Favorites ====================
let currentFavType = 'FAVORITE';
let cachedFavRecords = [];

function switchFavTab(type) {
    currentFavType = type === 'favorites' ? 'FAVORITE' : 'WRONG';
    document.getElementById('fav-fav-tab').classList.toggle('active', type === 'favorites');
    document.getElementById('fav-wrong-tab').classList.toggle('active', type === 'wrong');
    loadFavorites();
}

async function loadFavorites() {
    const container = document.getElementById('fav-list');
    container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:48px;">加载中...</div>';

    try {
        const otherType = currentFavType === 'FAVORITE' ? 'WRONG' : 'FAVORITE';
        const [res, otherRes] = await Promise.all([
            fetch(API + '/api/favorite/list?type=' + currentFavType, { headers: { 'Authorization': 'Bearer ' + token } }),
            fetch(API + '/api/favorite/list?type=' + otherType, { headers: { 'Authorization': 'Bearer ' + token } })
        ]);
        const data = await res.json();
        const otherData = await otherRes.json();

        const currentCount = (data.code === 200 && data.data && Array.isArray(data.data.records)) ? data.data.records.length : 0;
        const otherCount = (otherData.code === 200 && otherData.data && Array.isArray(otherData.data.records)) ? otherData.data.records.length : 0;
        const favBadge = document.getElementById('fav-fav-count');
        const wrongBadge = document.getElementById('fav-wrong-count');
        if (favBadge) favBadge.textContent = currentFavType === 'FAVORITE' ? currentCount : otherCount;
        if (wrongBadge) wrongBadge.textContent = currentFavType === 'WRONG' ? currentCount : otherCount;

        if (data.code === 200 && data.data && data.data.records) {
            cachedFavRecords = data.data.records;
            renderFilteredFavorites();
        } else {
            container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:48px;">暂无数据</div>';
        }
    } catch (err) {
        container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">加载失败: ' + err.message + '</div>';
    }
}

function renderFilteredFavorites() {
    const container = document.getElementById('fav-list');
    if (!container) return;
    const kw = (document.getElementById('fav-search')?.value || '').trim().toLowerCase();
    const diff = document.getElementById('fav-difficulty')?.value || '';

    if (cachedFavRecords.length === 0) {
        const isFav = currentFavType === 'FAVORITE';
        container.innerHTML =
            '<div style="text-align:center;padding:56px 20px;background:#f8fafc;border:1px dashed #cbd5e1;border-radius:12px;">' +
                '<div style="font-size:36px;margin-bottom:10px;">' + (isFav ? '⭐' : '🎉') + '</div>' +
                '<div style="font-size:15px;font-weight:600;color:#1e293b;margin-bottom:6px;">' + (isFav ? '还没有收藏题目' : '错题本还是空的') + '</div>' +
                '<div style="font-size:13px;color:#64748b;margin-bottom:16px;">' + (isFav ? '做题时点击「⭐ 收藏」，即可把重点题目收入这里' : '提交未通过的题目会自动收录到这里，方便集中复盘') + '</div>' +
                '<button type="button" class="btn btn-sm btn-primary" style="width:auto;padding:8px 18px;" onclick="switchTab(\'question-tab\')">去编程题库挑题 →</button>' +
            '</div>';
        return;
    }

    const filtered = cachedFavRecords.filter(r => {
        const matchKw = !kw || (r.questionTitle || '').toLowerCase().includes(kw) || (r.category || '').toLowerCase().includes(kw);
        const matchDiff = !diff || r.difficulty === diff;
        return matchKw && matchDiff;
    });

    if (filtered.length === 0) {
        container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:48px;">没有匹配当前筛选条件的题目</div>';
        return;
    }

    container.innerHTML = filtered.map(r => {
        let diffLabel = '简单';
        let diffCls = 'easy';
        if (r.difficulty === 'MEDIUM') { diffLabel = '中等'; diffCls = 'medium'; }
        else if (r.difficulty === 'HARD') { diffLabel = '困难'; diffCls = 'hard'; }
        const timeStr = r.createTime ? String(r.createTime).replace('T', ' ').slice(0, 16) : '';
        const isWrong = String(currentFavType || '').toUpperCase() === 'WRONG';
        const actionLabel = isWrong ? '继续重练' : '开始练习';
        return '<div class="fav-item ' + (isWrong ? 'is-wrong' : '') + '">' +
            '<div class="fav-info">' +
                '<div class="fav-title" onclick="openQuestionDetail(' + r.questionId + ', true)">' + escapeHtml(r.questionTitle) + '</div>' +
                '<div class="fav-meta">' +
                    '<span class="diff-badge ' + diffCls + '">' + diffLabel + '</span>' +
                    (r.category ? '<span>' + escapeHtml(r.category) + '</span>' : '') +
                    (timeStr ? '<span>· ' + timeStr + '</span>' : '') +
                '</div>' +
            '</div>' +
            '<div class="fav-actions">' +
                '<button type="button" class="fav-practice-btn" onclick="practiceQuestion(' + r.questionId + ')">' + actionLabel + '</button>' +
                '<button type="button" class="fav-remove-btn" onclick="removeFavItem(' + r.questionId + ')" title="移除" aria-label="移除">' +
                    '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>' +
                '</button>' +
            '</div>' +
        '</div>';
    }).join('');
}

async function removeFavItem(questionId) {
    try {
        const res = await fetch(API + '/api/favorite/remove?questionId=' + questionId + '&type=' + currentFavType, {
            method: 'DELETE',
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('已移除', 'success');
            loadFavorites();
        }
    } catch (err) {
        showToast('移除失败: ' + err.message, 'error');
    }
}

async function practiceQuestion(questionId) {
    // 切换到题库tab，跳过自动搜索避免竞态冲突
    switchTab('question-tab', true);

    // 清空筛选条件，确保能搜到目标题目
    var searchInput = document.getElementById('question-search');
    var diffSelect = document.getElementById('question-difficulty');
    var catSelect = document.getElementById('question-category');
    if (searchInput) searchInput.value = '';
    if (diffSelect) diffSelect.value = '';
    if (catSelect) catSelect.value = '';

    // 等待搜索完成（searchQuestions是async函数）
    await searchQuestions(questionId);

    // 搜索完成后再打开题目详情
    await openQuestionDetail(questionId, true);
}

function showLoginPrompt() {
    showToast('请先登录再进行操作', 'error');
    // 可以打开登录面板
    document.getElementById('auth-page').classList.remove('hidden');
    document.getElementById('dashboard-page').classList.add('hidden');
}

// ==================== Learning Progress ====================
function practiceCategoryFromProgress(category) {
    const catSelect = document.getElementById('question-category');
    const searchInput = document.getElementById('question-search');
    if (searchInput) searchInput.value = '';
    if (catSelect) {
        const hasOption = Array.from(catSelect.options).some(o => o.value === category);
        catSelect.value = hasOption ? category : '';
        if (!hasOption && searchInput) searchInput.value = category;
    }
    switchTab('question-tab');
}

async function loadProgress() {
    try {
        const res = await fetch(API + '/api/progress/stats', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const stats = data.data;
            // 更新概览卡片
            const totalSub = stats.totalQuestions || 0;
            const totalPass = stats.totalCorrect || 0;
            const passRate = totalSub > 0 ? Math.round((totalPass / totalSub) * 100) : 0;
            document.getElementById('stat-total').textContent = totalSub;
            document.getElementById('stat-correct').textContent = totalPass;
            const passRateEl = document.getElementById('stat-pass-rate');
            if (passRateEl) passRateEl.textContent = passRate + '%';
            document.getElementById('stat-mastery').textContent = (stats.overallMastery || 0) + '%';

            const emptyCta = document.getElementById('progress-empty-cta');
            if (emptyCta) emptyCta.style.display = totalSub === 0 ? 'inline-flex' : 'none';

            // 知识点掌握度条（支持点击直达题库对应分类）
            const barsContainer = document.getElementById('category-bars');
            if (stats.categories && stats.categories.length > 0) {
                barsContainer.innerHTML = stats.categories.map(c => {
                    const pct = Math.round(c.mastery || 0);
                    const cat = c.category || '未知';
                    return '<div class="progress-bar-wrap" style="cursor:pointer;" title="点击练习「' + escapeHtml(cat) + '」相关题目" onclick="practiceCategoryFromProgress(\'' + escapeHtml(cat) + '\')">' +
                        '<div class="progress-bar-label">' + escapeHtml(cat) + '</div>' +
                        '<div class="progress-bar-track"><div class="progress-bar-fill" style="width:' + pct + '%"></div></div>' +
                        '<div class="progress-bar-value" style="font-variant-numeric:tabular-nums;">' + pct + '% (' + (c.correct||0) + '/' + (c.total||0) + ')</div>' +
                    '</div>';
                }).join('');
            } else {
                barsContainer.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:20px;">暂无学习数据，请先练习题目</div>';
            }

            // ECharts 趋势图
            setTimeout(function() {
                drawTrendChart(stats.recentTrend || []);
            }, 100);
        }
    } catch (err) {
        showToast('加载学习进度失败: ' + err.message, 'error');
    }
}

function drawTrendChart(trends) {
    const chartDom = document.getElementById('trend-chart');
    if (!chartDom) return;
    if (!trends || trends.length === 0) {
        chartDom.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:40px;">暂无数据</div>';
        return;
    }

    // 销毁旧实例
    if (chartDom._echartInstance) {
        chartDom._echartInstance.dispose();
    }

    const chart = echarts.init(chartDom);
    chartDom._echartInstance = chart;

    const maxVal = Math.max(0, ...trends.map(t => Math.max(t.count || 0, t.passCount || 0)));
    const option = {
        tooltip: {
            trigger: 'axis',
            backgroundColor: '#fff',
            borderColor: '#e2e8f0',
            textStyle: { color: '#1e293b', fontSize: 12 }
        },
        legend: {
            data: ['提交数', '通过数'],
            top: 0,
            right: 12,
            textStyle: { color: '#64748b', fontSize: 12 }
        },
        grid: { top: 36, right: 16, bottom: 26, left: 36 },
        xAxis: {
            type: 'category',
            data: trends.map(t => t.date || ''),
            axisLine: { lineStyle: { color: '#e2e8f0' } },
            axisLabel: { color: '#94a3b8', fontSize: 11 },
            axisTick: { show: false }
        },
        yAxis: {
            type: 'value',
            min: 0,
            minInterval: 1,
            max: maxVal === 0 ? 5 : null,
            axisLine: { show: false },
            axisTick: { show: false },
            splitLine: { lineStyle: { color: '#f1f5f9' } },
            axisLabel: { color: '#94a3b8', fontSize: 11 }
        },
        series: [
            {
                name: '提交数',
                type: 'bar',
                data: trends.map(t => t.count || 0),
                barWidth: 14,
                itemStyle: {
                    color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                        { offset: 0, color: '#6366f1' },
                        { offset: 1, color: '#a5b4fc' }
                    ]),
                    borderRadius: [6, 6, 0, 0]
                }
            },
            {
                name: '通过数',
                type: 'bar',
                data: trends.map(t => t.passCount || 0),
                barWidth: 14,
                itemStyle: {
                    color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                        { offset: 0, color: '#22c55e' },
                        { offset: 1, color: '#86efac' }
                    ]),
                    borderRadius: [6, 6, 0, 0]
                }
            }
        ]
    };
    chart.setOption(option);
    window.addEventListener('resize', () => chart.resize());
}

// ==================== Knowledge Graph ====================
let graphSimulation = null;
let graphSvg = null;
let graphZoom = null;
let graphDataCache = null;
let searchKeyword = '';
let hiddenRelationTypes = new Set();
let graphLayoutMode = 'hierarchical';
let currentGraphFitFn = null;

function fitCurrentGraphView() {
    if (typeof currentGraphFitFn === 'function') {
        currentGraphFitFn(350);
    }
}

const KG_CATEGORY_COLORS = {
    'basic': '#6366f1', 'structure': '#f59e0b', 'algorithm': '#10b981',
    'sort': '#ef4444', 'search': '#8b5cf6', 'advanced': '#ec4899',
    'string': '#14b8a6', 'oop': '#f97316'
};
const KG_CATEGORY_NAMES = {
    'basic': '编程基础', 'structure': '数据结构', 'algorithm': '算法基础',
    'sort': '排序算法', 'search': '搜索算法', 'advanced': '高级算法',
    'string': '字符串', 'oop': '面向对象'
};
const KG_RELATION_COLORS = { 'PREREQUISITE': '#6366f1', 'PARENT': '#f59e0b', 'RELATED': '#10b981' };
const KG_RELATION_DASH = { 'PREREQUISITE': '6,4', 'PARENT': '', 'RELATED': '3,3' };
const KG_RELATION_LABELS = { 'PREREQUISITE': '前置依赖', 'PARENT': '包含', 'RELATED': '关联' };

function toggleGraphLayoutMode() {
    graphLayoutMode = graphLayoutMode === 'hierarchical' ? 'force' : 'hierarchical';
    const btn = document.getElementById('btn-graph-mode');
    if (btn) {
        btn.textContent = graphLayoutMode === 'hierarchical' ? '🕸️ 切换力导向图' : '🌳 切换分层视图';
    }
    if (graphDataCache) {
        renderKnowledgeGraph(graphDataCache);
    }
}

function renderGraphCategoryLegend(nodes) {
    const legendContainer = document.getElementById('category-legend');
    if (!legendContainer) return;
    legendContainer.innerHTML = '';
    Object.keys(KG_CATEGORY_COLORS).forEach(cat => {
        const item = document.createElement('span');
        item.className = 'category-legend-item';
        const dot = document.createElement('span');
        dot.className = 'category-legend-dot';
        dot.style.background = KG_CATEGORY_COLORS[cat];
        item.appendChild(dot);
        const label = document.createElement('span');
        label.textContent = KG_CATEGORY_NAMES[cat] || cat;
        item.appendChild(label);
        const firstNode = nodes.find(n => n.category === cat);
        if (firstNode) {
            item.style.cursor = 'pointer';
            item.title = '点击定位到 ' + (KG_CATEGORY_NAMES[cat] || cat) + ' 节点';
            item.addEventListener('click', () => {
                showNodeDetail(firstNode);
                d3.selectAll('.graph-node-group').each(function(d) {
                    const isCat = d && d.category === cat;
                    const circle = d3.select(this).select('circle');
                    const rect = d3.select(this).select('.kg-capsule-bg');
                    if (!circle.empty()) {
                        circle.attr('stroke', isCat ? '#facc15' : '#fff').attr('stroke-width', isCat ? 4 : 2);
                    }
                    if (!rect.empty()) {
                        rect.attr('stroke', isCat ? '#facc15' : '#e2e8f0').attr('stroke-width', isCat ? 2.5 : 1.2);
                    }
                });
            });
        }
        legendContainer.appendChild(item);
    });
}

async function loadKnowledgeGraph() {
    const container = document.getElementById('knowledge-graph');
    container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:80px 20px;"><div style="font-size:48px;margin-bottom:16px;">🗺️</div><p>加载知识图谱中...</p></div>';

    try {
        const res = await fetch(API + '/api/knowledge/graph', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            graphDataCache = data.data;
            renderKnowledgeGraph(data.data);
            updateGraphStats(data.data);
        } else {
            container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:80px 20px;">❌ 加载失败: ' + (data.msg || '未知错误') + '</div>';
        }
    } catch (err) {
        container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:80px 20px;">❌ 网络错误: ' + err.message + '</div>';
    }
}

function updateGraphStats(data) {
    const statsEl = document.getElementById('graph-stats');
    if (statsEl && data) {
        statsEl.textContent = '节点 ' + (data.nodes ? data.nodes.length : 0) + ' · 关系 ' + (data.relations ? data.relations.length : 0);
    }
    // Update detailed stats bar
    const statNodes = document.getElementById('stat-nodes');
    const statRelations = document.getElementById('stat-relations');
    const statCategories = document.getElementById('stat-categories');
    const statMastery = document.getElementById('stat-mastery-progress');
    if (data) {
        if (statNodes) statNodes.textContent = '节点: ' + (data.nodes ? data.nodes.length : 0);
        if (statRelations) statRelations.textContent = '关系: ' + (data.relations ? data.relations.length : 0);
        const categories = new Set((data.nodes || []).map(n => n.category).filter(Boolean));
        if (statCategories) statCategories.textContent = '分类: ' + categories.size;
        const nodes = data.nodes || [];
        const mastered = nodes.filter(n => n.mastery !== undefined && n.mastery !== null && n.mastery >= 80).length;
        if (statMastery) statMastery.textContent = '已掌握: ' + mastered + '/' + nodes.length;
    }
}

// ====== Search & Filter ======
function searchGraphNodes(keyword) {
    searchKeyword = keyword.trim().toLowerCase();
    // 重新渲染当前图谱（高亮匹配节点）
    if (graphDataCache) {
        renderKnowledgeGraph(graphDataCache);
    }
}

function toggleRelationType(type) {
    if (hiddenRelationTypes.has(type)) {
        hiddenRelationTypes.delete(type);
    } else {
        hiddenRelationTypes.add(type);
    }
    // 更新图例行样式
    document.querySelectorAll('.graph-legend span').forEach(span => {
        const text = span.textContent || span.innerText;
        if (text.includes(type === 'PREREQUISITE' ? '前置依赖' : type === 'PARENT' ? '包含' : '关联')) {
            span.style.opacity = hiddenRelationTypes.has(type) ? '0.3' : '1';
        }
    });
    if (graphDataCache) {
        renderKnowledgeGraph(graphDataCache);
    }
}

function renderHierarchicalGraph(graphData) {
    const container = document.getElementById('knowledge-graph');
    container.innerHTML = '';
    if (graphSimulation) {
        graphSimulation.stop();
        graphSimulation = null;
    }

    const width = container.clientWidth || 800;
    const height = 580;

    graphSvg = d3.select(container)
        .append('svg')
        .attr('width', width)
        .attr('height', height)
        .style('cursor', 'grab');

    graphSvg.append('defs').selectAll('marker')
        .data(['PREREQUISITE', 'PARENT', 'RELATED'])
        .enter().append('marker')
        .attr('id', d => 'h-arrow-' + d)
        .attr('viewBox', '0 -5 10 10')
        .attr('refX', 8)
        .attr('refY', 0)
        .attr('markerWidth', 5)
        .attr('markerHeight', 5)
        .attr('orient', 'auto')
        .append('path')
        .attr('fill', d => KG_RELATION_COLORS[d])
        .attr('d', 'M0,-5L10,0L0,5');

    const g = graphSvg.append('g');
    graphZoom = d3.zoom()
        .scaleExtent([0.25, 2.5])
        .on('zoom', (event) => { g.attr('transform', event.transform); });
    graphSvg.call(graphZoom);

    const nodes = (graphData.nodes || []).map(n => ({ ...n, id: Number(n.id) }));
    const nodeMap = new Map(nodes.map(n => [n.id, n]));
    const allRelations = (graphData.relations || []).map(r => ({
        ...r,
        sourceId: Number(r.sourceId),
        targetId: Number(r.targetId)
    }));
    const filteredRelations = allRelations.filter(r =>
        !hiddenRelationTypes.has(r.relationType) &&
        nodeMap.has(r.sourceId) && nodeMap.has(r.targetId)
    );

    // 按逻辑学习阶段分 5 列排布
    const STAGE_COLUMNS = [
        { title: '阶段 1 · 编程基础', cats: ['basic'] },
        { title: '阶段 2 · 数据结构与对象', cats: ['structure', 'oop'] },
        { title: '阶段 3 · 算法与字符串', cats: ['algorithm', 'string'] },
        { title: '阶段 4 · 排序与搜索', cats: ['sort', 'search'] },
        { title: '阶段 5 · 高级算法', cats: ['advanced'] }
    ];

    const parentTargetIds = new Set(
        allRelations.filter(r => r.relationType === 'PARENT').map(r => r.targetId)
    );

    const columns = STAGE_COLUMNS.map(s => ({ ...s, nodes: [] }));
    const otherNodes = [];
    nodes.forEach(n => {
        const colIdx = STAGE_COLUMNS.findIndex(s => s.cats.includes(n.category));
        if (colIdx >= 0) columns[colIdx].nodes.push(n);
        else otherNodes.push(n);
    });
    if (otherNodes.length > 0) {
        columns.push({ title: '扩展知识点', cats: [], nodes: otherNodes });
    }
    const activeColumns = columns.filter(c => c.nodes.length > 0);

    const cardW = 166;
    const cardH = 42;
    const colGap = 230;
    const rowGap = 54;
    const headerH = 40;

    activeColumns.forEach((col, cIdx) => {
        // 同列内：父节点在前，按分类与 sortOrder 排列
        col.nodes.sort((a, b) => {
            const aRoot = parentTargetIds.has(a.id) ? 1 : 0;
            const bRoot = parentTargetIds.has(b.id) ? 1 : 0;
            if (aRoot !== bRoot) return aRoot - bRoot;
            if ((a.category || '') !== (b.category || '')) return (a.category || '').localeCompare(b.category || '');
            return (a.sortOrder || 0) - (b.sortOrder || 0);
        });
        col.x = 40 + cIdx * colGap;
        col.nodes.forEach((n, rIdx) => {
            n.x = col.x + cardW / 2;
            n.y = headerH + 28 + rIdx * rowGap + cardH / 2;
        });
    });

    // 绘制列标题背景与文字
    g.append('g').selectAll('text')
        .data(activeColumns)
        .enter().append('text')
        .attr('x', c => c.x + cardW / 2)
        .attr('y', 22)
        .attr('text-anchor', 'middle')
        .attr('font-size', '12px')
        .attr('font-weight', '600')
        .attr('fill', '#475569')
        .text(c => c.title + ' (' + c.nodes.length + ')');

    const neighborMap = new Map();
    nodes.forEach(n => neighborMap.set(n.id, new Set([n.id])));
    filteredRelations.forEach(r => {
        neighborMap.get(r.sourceId)?.add(r.targetId);
        neighborMap.get(r.targetId)?.add(r.sourceId);
    });

    const buildCurvePath = (r) => {
        const s = nodeMap.get(r.sourceId);
        const t = nodeMap.get(r.targetId);
        if (!s || !t) return '';
        const sameCol = Math.abs(s.x - t.x) < 10;
        if (sameCol) {
            const sx = s.x - cardW / 2;
            const tx = t.x - cardW / 2;
            const bend = Math.min(48, 20 + Math.abs(t.y - s.y) * 0.15);
            return `M${sx},${s.y} C${sx - bend},${s.y} ${tx - bend},${t.y} ${tx},${t.y}`;
        }
        const goRight = t.x >= s.x;
        const sx = goRight ? s.x + cardW / 2 : s.x - cardW / 2;
        const tx = goRight ? t.x - cardW / 2 : t.x + cardW / 2;
        const mx = (sx + tx) / 2;
        return `M${sx},${s.y} C${mx},${s.y} ${mx},${t.y} ${tx},${t.y}`;
    };

    const getCurveMid = (r) => {
        const s = nodeMap.get(r.sourceId);
        const t = nodeMap.get(r.targetId);
        if (!s || !t) return { x: 0, y: 0 };
        const sameCol = Math.abs(s.x - t.x) < 10;
        if (sameCol) {
            const bend = Math.min(48, 20 + Math.abs(t.y - s.y) * 0.15);
            return { x: s.x - cardW / 2 - bend * 0.75, y: (s.y + t.y) / 2 };
        }
        return { x: (s.x + t.x) / 2, y: (s.y + t.y) / 2 };
    };

    // 连线：默认只轻描 PARENT 主干，跨列依赖默认极淡，悬停节点时显形
    const baseEdgeOpacity = (r) => r.relationType === 'PARENT' ? 0.36 : 0.08;
    const link = g.append('g')
        .selectAll('path')
        .data(filteredRelations)
        .enter().append('path')
        .attr('d', buildCurvePath)
        .attr('fill', 'none')
        .attr('stroke', d => KG_RELATION_COLORS[d.relationType] || '#94a3b8')
        .attr('stroke-width', d => d.relationType === 'PARENT' ? 1.5 : 1.3)
        .attr('stroke-dasharray', d => KG_RELATION_DASH[d.relationType] || '')
        .attr('opacity', baseEdgeOpacity);

    const linkLabel = g.append('g')
        .selectAll('text')
        .data(filteredRelations)
        .enter().append('text')
        .attr('x', d => getCurveMid(d).x)
        .attr('y', d => getCurveMid(d).y)
        .attr('font-size', '10px')
        .attr('font-weight', '600')
        .attr('fill', d => KG_RELATION_COLORS[d.relationType] || '#64748b')
        .attr('stroke', '#f8fafc')
        .attr('stroke-width', 3)
        .attr('paint-order', 'stroke')
        .attr('text-anchor', 'middle')
        .attr('pointer-events', 'none')
        .attr('opacity', 0)
        .text(d => KG_RELATION_LABELS[d.relationType] || d.relationType);

    // 胶囊节点
    const node = g.append('g')
        .selectAll('g')
        .data(nodes)
        .enter().append('g')
        .attr('class', 'graph-node-group')
        .attr('transform', d => `translate(${d.x - cardW / 2}, ${d.y - cardH / 2})`)
        .style('cursor', 'pointer')
        .on('mouseenter', function(event, d) {
            const neighbors = neighborMap.get(d.id) || new Set([d.id]);
            node.transition().duration(150).attr('opacity', n => neighbors.has(n.id) ? 1 : 0.2);
            link.transition().duration(150)
                .attr('opacity', r => (r.sourceId === d.id || r.targetId === d.id) ? 0.95 : 0.04)
                .attr('stroke-width', r => (r.sourceId === d.id || r.targetId === d.id) ? 2.4 : 1.2)
                .attr('marker-end', r => (r.sourceId === d.id || r.targetId === d.id) ? ('url(#h-arrow-' + r.relationType + ')') : null);
            linkLabel.transition().duration(150)
                .attr('opacity', r => (r.sourceId === d.id || r.targetId === d.id) ? 1 : 0);
        })
        .on('mouseleave', function() {
            node.transition().duration(150).attr('opacity', 1);
            link.transition().duration(150)
                .attr('opacity', baseEdgeOpacity)
                .attr('stroke-width', r => r.relationType === 'PARENT' ? 1.5 : 1.3)
                .attr('marker-end', null);
            linkLabel.transition().duration(150).attr('opacity', 0);
        })
        .on('click', function(event, d) {
            showNodeDetail(d);
            g.selectAll('.kg-capsule-bg')
                .attr('stroke', n => (searchKeyword && n.name.toLowerCase().includes(searchKeyword)) ? '#facc15' : '#e2e8f0')
                .attr('stroke-width', n => (searchKeyword && n.name.toLowerCase().includes(searchKeyword)) ? 2.5 : 1.2);
            d3.select(this).select('.kg-capsule-bg')
                .attr('stroke', '#6366f1')
                .attr('stroke-width', 2.5);
        });

    // 胶囊底板
    node.append('rect')
        .attr('class', 'kg-capsule-bg')
        .attr('width', cardW)
        .attr('height', cardH)
        .attr('rx', 10)
        .attr('ry', 10)
        .attr('fill', '#ffffff')
        .attr('stroke', d => (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) ? '#facc15' : '#e2e8f0')
        .attr('stroke-width', d => (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) ? 2.5 : 1.2)
        .attr('opacity', d => (searchKeyword && !d.name.toLowerCase().includes(searchKeyword)) ? 0.28 : 1);

    // 左侧分类色条
    node.append('rect')
        .attr('x', 0)
        .attr('y', 6)
        .attr('width', 4)
        .attr('height', cardH - 12)
        .attr('rx', 2)
        .attr('fill', d => KG_CATEGORY_COLORS[d.category] || '#64748b');

    // 图标
    node.append('text')
        .attr('x', 16)
        .attr('y', cardH / 2 + 1)
        .attr('dominant-baseline', 'middle')
        .attr('font-size', '15px')
        .text(d => d.icon || '📌');

    // 完整知识点名称
    node.append('text')
        .attr('x', 36)
        .attr('y', cardH / 2 + 1)
        .attr('dominant-baseline', 'middle')
        .attr('font-size', '12px')
        .attr('font-weight', '600')
        .attr('fill', '#0f172a')
        .text(d => d.name.length > 9 ? d.name.substring(0, 8) + '…' : d.name);

    // 右侧掌握度状态徽章
    node.append('text')
        .attr('x', cardW - 10)
        .attr('y', cardH / 2 + 1)
        .attr('dominant-baseline', 'middle')
        .attr('text-anchor', 'end')
        .attr('font-size', '11px')
        .attr('font-weight', '600')
        .attr('fill', d => {
            const m = d.mastery || 0;
            if (m >= 80) return '#16a34a';
            if (m > 0) return '#d97706';
            return '#94a3b8';
        })
        .text(d => {
            const m = d.mastery || 0;
            return m >= 80 ? '✅' : Math.round(m) + '%';
        });

    // 自适应缩放居中整个 5 列分层图谱
    const fitHierarchical = (duration = 0) => {
        if (nodes.length === 0) return;
        const minX = 20;
        const maxX = Math.max(...activeColumns.map(c => c.x + cardW)) + 20;
        const minY = 0;
        const maxY = Math.max(...nodes.map(n => n.y + cardH / 2)) + 24;
        const bw = maxX - minX;
        const bh = maxY - minY;
        const scale = Math.min(width / bw, height / bh, 1);
        const tx = (width - bw * scale) / 2 - minX * scale;
        const ty = Math.max(8, (height - bh * scale) / 2 - minY * scale);
        const t = d3.zoomIdentity.translate(tx, ty).scale(scale);
        if (duration > 0) {
            graphSvg.transition().duration(duration).call(graphZoom.transform, t);
        } else {
            graphSvg.call(graphZoom.transform, t);
        }
    };
    currentGraphFitFn = fitHierarchical;
    fitHierarchical(0);

    renderGraphCategoryLegend(nodes);

    graphSvg.append('text')
        .attr('x', width - 10).attr('y', height - 10)
        .attr('text-anchor', 'end').attr('font-size', '10px')
        .attr('fill', '#94a3b8')
        .text('悬停节点查看前置/包含依赖 · 点击查看详情 · 滚轮缩放');
}

function renderKnowledgeGraph(graphData) {
    if (graphLayoutMode === 'hierarchical') {
        renderHierarchicalGraph(graphData);
        return;
    }
    const container = document.getElementById('knowledge-graph');
    container.innerHTML = '';

    const width = container.clientWidth || 800;
    const height = 580;

    // 颜色映射
    const categoryColors = KG_CATEGORY_COLORS;
    const categoryNames = KG_CATEGORY_NAMES;
    const categoryKeys = Object.keys(categoryColors);
    const clusterCenters = {};
    const clusterRadius = Math.min(width, height) * 0.34;
    categoryKeys.forEach((cat, idx) => {
        const angle = (idx / categoryKeys.length) * Math.PI * 2 - Math.PI / 2;
        clusterCenters[cat] = {
            x: width / 2 + Math.cos(angle) * clusterRadius,
            y: height / 2 + Math.sin(angle) * clusterRadius
        };
    });

    const relationColors = { 'PREREQUISITE': '#6366f1', 'PARENT': '#f59e0b', 'RELATED': '#10b981' };
    const relationDash = { 'PREREQUISITE': '6,4', 'PARENT': '', 'RELATED': '3,3' };
    const relationLabels = { 'PREREQUISITE': '前置依赖', 'PARENT': '包含', 'RELATED': '关联' };

    graphSvg = d3.select(container)
        .append('svg')
        .attr('width', width)
        .attr('height', height)
        .style('cursor', 'grab');

    // 箭头定义
    graphSvg.append('defs').selectAll('marker')
        .data(['PREREQUISITE', 'PARENT', 'RELATED'])
        .enter().append('marker')
        .attr('id', d => 'arrow-' + d)
        .attr('viewBox', '0 -5 10 10')
        .attr('refX', 24)
        .attr('refY', 0)
        .attr('markerWidth', 5.5)
        .attr('markerHeight', 5.5)
        .attr('orient', 'auto')
        .append('path')
        .attr('fill', d => relationColors[d])
        .attr('d', 'M0,-5L10,0L0,5');

    const g = graphSvg.append('g');

    // 缩放
    graphZoom = d3.zoom()
        .scaleExtent([0.25, 3])
        .on('zoom', (event) => { g.attr('transform', event.transform); });
    graphSvg.call(graphZoom);

    // 确保节点id为数字类型，构建ID集合用于验证
    const nodes = graphData.nodes.map(n => ({ ...n, id: Number(n.id) }));
    const nodeIdSet = new Set(nodes.map(n => n.id));

    // 恢复本地保存的布局位置
    const savedLayout = loadSavedGraphLayout();
    if (savedLayout) {
        nodes.forEach(n => {
            const p = savedLayout[n.id];
            if (p && isFinite(p.x) && isFinite(p.y)) {
                n.x = p.x;
                n.y = p.y;
                n.fx = p.x;
                n.fy = p.y;
            }
        });
    }
    const allRelations = (graphData.relations || []).map(r => ({
        ...r,
        sourceId: Number(r.sourceId),
        targetId: Number(r.targetId)
    }));
    const filteredRelations = allRelations.filter(r =>
        !hiddenRelationTypes.has(r.relationType) &&
        !isNaN(r.sourceId) && !isNaN(r.targetId) &&
        nodeIdSet.has(r.sourceId) && nodeIdSet.has(r.targetId)
    );
    const relations = filteredRelations.map(r => ({ ...r, source: r.sourceId, target: r.targetId }));

    // 邻接表：用于悬停聚焦高亮
    const neighborMap = new Map();
    nodes.forEach(n => neighborMap.set(n.id, new Set([n.id])));
    filteredRelations.forEach(r => {
        neighborMap.get(r.sourceId)?.add(r.targetId);
        neighborMap.get(r.targetId)?.add(r.sourceId);
    });

    // 创建按分类聚类的力导向图
    graphSimulation = d3.forceSimulation(nodes)
        .force('link', d3.forceLink(relations)
            .id(d => d.id)
            .distance(d => d.relationType === 'PARENT' ? 95 : d.relationType === 'PREREQUISITE' ? 140 : 165)
            .strength(0.7))
        .force('charge', d3.forceManyBody().strength(-380))
        .force('x', d3.forceX(d => (clusterCenters[d.category]?.x ?? width / 2)).strength(0.14))
        .force('y', d3.forceY(d => (clusterCenters[d.category]?.y ?? height / 2)).strength(0.14))
        .force('center', d3.forceCenter(width / 2, height / 2))
        .force('collision', d3.forceCollide().radius(44));

    // ---- 拖拽连线状态 ----
    let dragLine = null;
    let dragSource = null;
    let isDraggingEdge = false;

    // 拖拽临时线
    dragLine = g.append('line')
        .attr('stroke', '#6366f1')
        .attr('stroke-width', 2)
        .attr('stroke-dasharray', '5,5')
        .attr('opacity', 0);

    // 绘制连线（默认轻量化透明度，悬停时高亮）
    const link = g.append('g')
        .selectAll('line')
        .data(relations)
        .enter().append('line')
        .attr('stroke', d => relationColors[d.relationType] || '#64748b')
        .attr('stroke-width', d => d.relationType === 'PREREQUISITE' ? 1.8 : 1.3)
        .attr('stroke-dasharray', d => relationDash[d.relationType] || '')
        .attr('marker-end', d => 'url(#arrow-' + d.relationType + ')')
        .attr('opacity', 0.42);

    // 关系标签：默认隐藏，仅在悬停关联节点或连线时显示，避免画面杂乱
    const linkLabel = g.append('g')
        .selectAll('text')
        .data(relations)
        .enter().append('text')
        .attr('font-size', '10px')
        .attr('font-weight', '500')
        .attr('fill', d => relationColors[d.relationType] || '#64748b')
        .attr('stroke', '#f8fafc')
        .attr('stroke-width', 3)
        .attr('paint-order', 'stroke')
        .attr('text-anchor', 'middle')
        .attr('pointer-events', 'none')
        .attr('opacity', 0)
        .text(d => relationLabels[d.relationType] || d.relationType);

    // 绘制节点组
    const node = g.append('g')
        .selectAll('g')
        .data(nodes)
        .enter().append('g')
        .style('cursor', 'pointer')
        .on('mouseenter', function(event, d) {
            if (isDraggingEdge) return;
            const neighbors = neighborMap.get(d.id) || new Set([d.id]);
            node.transition().duration(150).attr('opacity', n => neighbors.has(n.id) ? 1 : 0.16);
            link.transition().duration(150)
                .attr('opacity', r => (r.source.id === d.id || r.target.id === d.id) ? 0.95 : 0.08)
                .attr('stroke-width', r => (r.source.id === d.id || r.target.id === d.id) ? 2.5 : 1.2);
            linkLabel.transition().duration(150)
                .attr('opacity', r => (r.source.id === d.id || r.target.id === d.id) ? 1 : 0);
        })
        .on('mouseleave', function() {
            if (isDraggingEdge) return;
            node.transition().duration(150).attr('opacity', 1);
            link.transition().duration(150)
                .attr('opacity', 0.42)
                .attr('stroke-width', r => r.relationType === 'PREREQUISITE' ? 1.8 : 1.3);
            linkLabel.transition().duration(150).attr('opacity', 0);
        })
        .on('click', function(event, d) {
            if (isDraggingEdge) return;
            showNodeDetail(d);
            d3.selectAll('.graph-node-circle')
                .attr('stroke', '#fff')
                .attr('stroke-width', 2);
            d3.select(this).select('circle')
                .attr('stroke', '#fff')
                .attr('stroke-width', 4);
        })
        .call(d3.drag()
            .on('start', (event, d) => {
                if (!event.active) graphSimulation.alphaTarget(0.3).restart();
                d.fx = d.x;
                d.fy = d.y;
                // 从节点拖出创建关系
                if (event.sourceEvent.shiftKey) {
                    isDraggingEdge = true;
                    dragSource = d;
                    dragLine.attr('opacity', 0.8)
                        .attr('x1', d.x).attr('y1', d.y)
                        .attr('x2', d.x).attr('y2', d.y);
                }
            })
            .on('drag', (event, d) => {
                d.fx = event.x;
                d.fy = event.y;
                if (isDraggingEdge && dragSource) {
                    dragLine.attr('x2', event.x).attr('y2', event.y);
                }
            })
            .on('end', (event, d) => {
                if (!event.active) graphSimulation.alphaTarget(0);
                if (isDraggingEdge && dragSource) {
                    dragLine.attr('opacity', 0);
                    // 检查是否落到另一个节点上
                    const target = d3.selectAll('.graph-node-group').filter(function() {
                        const nd = d3.select(this).datum();
                        return nd.id !== dragSource.id;
                    }).filter(function() {
                        const nd = d3.select(this).datum();
                        const dx = event.x - nd.x, dy = event.y - nd.y;
                        return Math.sqrt(dx*dx + dy*dy) < 30;
                    }).datum();
                    if (target) {
                        showCreateRelationDialog(dragSource, target);
                    }
                    isDraggingEdge = false;
                    dragSource = null;
                } else {
                    d.fx = null;
                    d.fy = null;
                }
            }));

    // 节点背景圆
    node.append('circle')
        .attr('r', d => {
            // 搜索匹配放大
            if (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) return 26;
            return d.mastery !== undefined && d.mastery !== null ? 22 : 18;
        })
        .attr('class', 'graph-node-circle graph-node-group')
        .attr('fill', d => {
            const base = categoryColors[d.category] || '#6b7280';
            // 搜索不匹配时变暗
            if (searchKeyword && !d.name.toLowerCase().includes(searchKeyword)) {
                return d3.color(base).copy({ opacity: 0.2 });
            }
            if (d.mastery !== undefined && d.mastery !== null) {
                const alpha = 0.4 + (d.mastery / 100) * 0.6;
                return d3.color(base).copy({ opacity: alpha });
            }
            return base;
        })
        .attr('stroke', d => {
            if (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) return '#facc15';
            return '#fff';
        })
        .attr('stroke-width', d => {
            if (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) return 3;
            return 2;
        });

    // 掌握度进度环
    node.filter(d => d.mastery !== undefined && d.mastery !== null)
        .append('circle')
        .attr('r', 26)
        .attr('fill', 'none')
        .attr('stroke', d => {
            if (d.mastery >= 80) return '#4ade80';
            if (d.mastery >= 60) return '#facc15';
            if (d.mastery >= 30) return '#fb923c';
            return '#f87171';
        })
        .attr('stroke-width', 3)
        .attr('stroke-dasharray', d => {
            const r = 26;
            const circ = 2 * Math.PI * r;
            const pct = (d.mastery || 0) / 100;
            return (circ * pct) + ' ' + (circ * (1 - pct));
        })
        .attr('transform', 'rotate(-90)')
        .attr('stroke-linecap', 'round');

    // 节点图标/文字
    node.append('text')
        .attr('text-anchor', 'middle')
        .attr('dy', '.35em')
        .attr('font-size', d => searchKeyword && d.name.toLowerCase().includes(searchKeyword) ? '20px' : '16px')
        .text(d => d.icon || '📌');

    // 节点名称标签（带白底描边防连线遮挡）
    node.append('text')
        .attr('text-anchor', 'middle')
        .attr('dy', '3.1em')
        .attr('font-size', '11.5px')
        .attr('font-weight', '500')
        .attr('fill', d => searchKeyword && d.name.toLowerCase().includes(searchKeyword) ? '#ca8a04' : '#1e293b')
        .attr('stroke', '#f8fafc')
        .attr('stroke-width', 3.5)
        .attr('paint-order', 'stroke')
        .attr('class', 'graph-label')
        .text(d => d.name.length > 12 ? d.name.substring(0, 11) + '…' : d.name);

    const fitGraphToView = (duration = 350) => {
        if (!nodes.length || !graphSvg || !graphZoom) return;
        const xs = nodes.map(n => n.x).filter(isFinite);
        const ys = nodes.map(n => n.y).filter(isFinite);
        if (!xs.length || !ys.length) return;
        const minX = Math.min(...xs) - 55;
        const maxX = Math.max(...xs) + 55;
        const minY = Math.min(...ys) - 45;
        const maxY = Math.max(...ys) + 55;
        const bw = Math.max(maxX - minX, 1);
        const bh = Math.max(maxY - minY, 1);
        const scale = Math.min(width / bw, height / bh, 1.15);
        const tx = (width - bw * scale) / 2 - minX * scale;
        const ty = (height - bh * scale) / 2 - minY * scale;
        graphSvg.transition().duration(duration).call(
            graphZoom.transform,
            d3.zoomIdentity.translate(tx, ty).scale(scale)
        );
    };
    currentGraphFitFn = fitGraphToView;

    // Simulation tick
    graphSimulation.on('tick', () => {
        link
            .attr('x1', d => d.source.x).attr('y1', d => d.source.y)
            .attr('x2', d => d.target.x).attr('y2', d => d.target.y);

        linkLabel
            .attr('x', d => (d.source.x + d.target.x) / 2)
            .attr('y', d => (d.source.y + d.target.y) / 2);

        node.attr('transform', d => 'translate(' + d.x + ',' + d.y + ')');
    });

    // 模拟稳定后自适应居中缩放并保存布局
    graphSimulation.on('end', () => {
        fitGraphToView(400);
        autoSaveGraphLayout();
    });

    // Populate category legend as HTML (not SVG)
    const legendContainer = document.getElementById('category-legend');
    if (legendContainer) {
        legendContainer.innerHTML = '';
        Object.keys(categoryColors).forEach(cat => {
            const item = document.createElement('span');
            item.className = 'category-legend-item';
            const dot = document.createElement('span');
            dot.className = 'category-legend-dot';
            dot.style.background = categoryColors[cat];
            item.appendChild(dot);
            const label = document.createElement('span');
            label.textContent = categoryNames[cat] || cat;
            item.appendChild(label);
            // Click to navigate: find first node of this category in the graph
            const firstNode = nodes.find(n => n.category === cat);
            if (firstNode) {
                item.style.cursor = 'pointer';
                item.title = '点击定位到 ' + (categoryNames[cat] || cat) + ' 节点';
                item.addEventListener('click', () => {
                    showNodeDetail(firstNode);
                    // Also highlight in the SVG
                    d3.selectAll('.graph-node-circle')
                        .attr('stroke', '#fff')
                        .attr('stroke-width', 2);
                    d3.selectAll('.graph-node-group').filter(function(d) {
                        return d.category === cat;
                    }).select('circle')
                        .attr('stroke', '#facc15')
                        .attr('stroke-width', 4);
                });
            }
            legendContainer.appendChild(item);
        });
    }

    // 操作提示
    graphSvg.append('text')
        .attr('x', width - 10).attr('y', height - 10)
        .attr('text-anchor', 'end').attr('font-size', '10px')
        .attr('fill', '#94a3b8')
        .text('Shift+拖拽节点创建关系 · 滚轮缩放 · 拖拽移动');
}

function resetGraphView() {
    if (graphSvg && graphZoom) {
        graphSvg.transition().duration(500).call(
            graphZoom.transform,
            d3.zoomIdentity.translate(0, 0).scale(1)
        );
    }
}

// ==================== Graph layout persistence (localStorage) ====================
const GRAPH_LAYOUT_STORAGE_KEY = 'kg_graph_layout_v2';

function loadSavedGraphLayout() {
    try {
        const raw = localStorage.getItem(GRAPH_LAYOUT_STORAGE_KEY);
        if (!raw) return null;
        const arr = JSON.parse(raw);
        if (!Array.isArray(arr)) return null;
        const map = {};
        arr.forEach(p => {
            if (p && p.nodeId != null && isFinite(p.x) && isFinite(p.y)) {
                map[Number(p.nodeId)] = p;
            }
        });
        return map;
    } catch (e) {
        console.warn('读取图谱布局失败', e);
        return null;
    }
}

function collectGraphPositions() {
    if (!graphSimulation) return [];
    return graphSimulation.nodes().map(n => ({
        nodeId: n.id,
        x: Math.round(n.x),
        y: Math.round(n.y)
    }));
}

function persistGraphLayout() {
    try {
        localStorage.setItem(GRAPH_LAYOUT_STORAGE_KEY, JSON.stringify(collectGraphPositions()));
        return true;
    } catch (e) {
        console.warn('保存图谱布局失败', e);
        return false;
    }
}

// Save layout positions
async function saveGraphLayout() {
    if (!graphSimulation) return;
    if (persistGraphLayout()) {
        showToast('✅ 布局已保存到本地', 'success');
    } else {
        showToast('❌ 保存失败：浏览器本地存储不可用', 'error');
    }
}

// Debounced auto-save
let _autoSaveTimer = null;
function autoSaveGraphLayout() {
    if (_autoSaveTimer) clearTimeout(_autoSaveTimer);
    _autoSaveTimer = setTimeout(() => {
        persistGraphLayout();
        _autoSaveTimer = null;
    }, 2000);
}

// Center graph
function centerGraph() {
    if (graphSvg && graphZoom) {
        const container = document.getElementById('knowledge-graph');
        const cw = container ? container.clientWidth : 800;
        const ch = container ? container.clientHeight || 550 : 550;
        graphSvg.transition().duration(500).call(
            graphZoom.transform,
            d3.zoomIdentity.translate(cw / 2, ch / 2).scale(1)
        );
    }
}

// Export graph as PNG
function exportGraphAsPng() {
    const container = document.getElementById('knowledge-graph');
    const svg = container ? container.querySelector('svg') : null;
    if (!svg) {
        showToast('❌ 未找到图谱 SVG', 'error');
        return;
    }

    // Clone the SVG to avoid mutating the live one
    const clone = svg.cloneNode(true);
    // Get computed dimensions
    const bbox = svg.getBoundingClientRect();
    const width = bbox.width || parseInt(svg.getAttribute('width')) || 800;
    const height = bbox.height || parseInt(svg.getAttribute('height')) || 550;

    // Serialize to XML
    const serializer = new XMLSerializer();
    const svgString = serializer.serializeToString(clone);
    const svgBlob = new Blob([svgString], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(svgBlob);

    const img = new Image();
    img.onload = function() {
        // Create canvas at 2x for higher resolution
        const canvas = document.createElement('canvas');
        canvas.width = width * 2;
        canvas.height = height * 2;
        const ctx = canvas.getContext('2d');
        ctx.scale(2, 2);
        // White background
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, width, height);
        ctx.drawImage(img, 0, 0, width, height);

        // Convert to PNG blob and download
        canvas.toBlob(function(blob) {
            if (blob) {
                const link = document.createElement('a');
                link.href = URL.createObjectURL(blob);
                link.download = 'knowledge-graph-' + new Date().toISOString().slice(0, 10) + '.png';
                document.body.appendChild(link);
                link.click();
                document.body.removeChild(link);
                URL.revokeObjectURL(link.href);
                showToast('✅ 图谱已导出为 PNG', 'success');
            } else {
                showToast('❌ 导出失败', 'error');
            }
        }, 'image/png');
        URL.revokeObjectURL(url);
    };
    img.onerror = function() {
        showToast('❌ 导出失败: 无法加载图谱图像', 'error');
        URL.revokeObjectURL(url);
    };
    img.src = url;
}

// ====== 拖拽创建关系对话框 ======
function showCreateRelationDialog(sourceNode, targetNode) {
    document.getElementById('cr-source-name').textContent = (sourceNode.icon || '📌') + ' ' + sourceNode.name;
    document.getElementById('cr-target-name').textContent = (targetNode.icon || '📌') + ' ' + targetNode.name;
    document.getElementById('cr-source-id').value = sourceNode.id;
    document.getElementById('cr-target-id').value = targetNode.id;
    document.getElementById('cr-relation-type').value = 'PREREQUISITE';
    document.getElementById('cr-relation-desc').value = '';
    document.getElementById('cr-form-error').style.display = 'none';
    document.getElementById('create-relation-modal').classList.remove('hidden');
}

function closeCreateRelationModal() {
    document.getElementById('create-relation-modal').classList.add('hidden');
}

function submitCreateRelation() {
    const sourceId = parseInt(document.getElementById('cr-source-id').value);
    const targetId = parseInt(document.getElementById('cr-target-id').value);
    const relationType = document.getElementById('cr-relation-type').value;
    const description = document.getElementById('cr-relation-desc').value.trim();

    if (!sourceId || !targetId) {
        document.getElementById('cr-form-error').textContent = '❌ 节点信息不完整';
        document.getElementById('cr-form-error').style.display = 'block';
        return;
    }
    closeCreateRelationModal();
    createRelation(sourceId, targetId, relationType, description);
}

async function createRelation(sourceId, targetId, relationType, description) {
    try {
        const res = await fetch(API + '/api/knowledge/relation', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ sourceId, targetId, relationType, description })
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('✅ 关系已创建', 'success');
            loadKnowledgeGraph();
            loadManageRelations();
        } else {
            showToast('❌ ' + (data.msg || '创建失败'), 'error');
        }
    } catch (err) {
        showToast('❌ 网络错误: ' + err.message, 'error');
    }
}

// ====== 显示节点详情（增强版）======
function showNodeDetail(node) {
    const detailDiv = document.getElementById('node-detail');
    const relCountEl = document.getElementById('node-detail-relations');
    const mastery = node.mastery !== undefined && node.mastery !== null ? node.mastery : '未学习';
    let masteryColor = '#475569';
    let masteryText = '';
    if (typeof mastery === 'number') {
        if (mastery >= 80) { masteryColor = '#16a34a'; masteryText = '已掌握'; }
        else if (mastery >= 60) { masteryColor = '#ca8a04'; masteryText = '基本掌握'; }
        else if (mastery >= 30) { masteryColor = '#ea580c'; masteryText = '有待加强'; }
        else { masteryColor = '#dc2626'; masteryText = '薄弱'; }
    } else {
        masteryText = '未学习';
    }

    const catNames = {
        'basic': '编程基础', 'structure': '数据结构', 'algorithm': '算法基础',
        'sort': '排序算法', 'search': '搜索算法', 'advanced': '高级算法',
        'string': '字符串', 'oop': '面向对象'
    };
    const categoryColors = {
        'basic': '#6366f1', 'structure': '#f59e0b', 'algorithm': '#10b981',
        'sort': '#ef4444', 'search': '#8b5cf6', 'advanced': '#ec4899',
        'string': '#14b8a6', 'oop': '#f97316'
    };

    // 显示加载中的关系
    relCountEl.textContent = '加载关联...';

    detailDiv.innerHTML = `
        <div style="background:#ffffff;border:1px solid #e2e8f0;border-radius:10px;padding:16px;">
            <div style="display:flex;align-items:center;gap:10px;margin-bottom:12px;">
                <span style="font-size:28px;">${node.icon || '📌'}</span>
                <div>
                    <div style="font-size:16px;font-weight:600;color:#0f172a;">${escapeHtml(node.name)}</div>
                    <div style="font-size:12px;color:#64748b;">
                        <span style="cursor:pointer;color:${categoryColors[node.category] || '#64748b'};font-weight:500;text-decoration:underline;"
                              onclick="navigateToCategory('${node.category}')">${catNames[node.category] || node.category}</span>
                         · 难度${'⭐'.repeat(node.difficulty || 1)}
                    </div>
                </div>
                <div style="margin-left:auto;display:flex;gap:4px;">
                    <button class="btn btn-sm btn-outline" onclick="editNode(${node.id})" style="padding:2px 8px;font-size:11px;" title="编辑节点">✏️</button>
                    <button class="btn btn-sm btn-outline" onclick="showAddRelationFromNode(${node.id})" style="padding:2px 8px;font-size:11px;" title="添加关系">🔗</button>
                </div>
            </div>
            <p style="color:#475569;font-size:13px;line-height:1.6;margin-bottom:12px;">${escapeHtml(node.description || '暂无描述')}</p>
            <div style="display:flex;align-items:center;gap:8px;padding:8px 12px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:8px;margin-bottom:12px;">
                <span style="font-size:14px;">📊 掌握度:</span>
                <span style="color:${masteryColor};font-weight:600;">${typeof mastery === 'number' ? Math.round(mastery) + '%' : '未学习'}</span>
                <span style="font-size:12px;color:${masteryColor};">${masteryText}</span>
            </div>
            <div id="node-related-content" style="font-size:13px;color:#64748b;">加载关联关系中...</div>
            ${node.questionIds && node.questionIds.length > 0 ? `
                <div style="margin-top:12px;padding-top:12px;border-top:1px solid #e2e8f0;">
                    <div style="font-size:13px;color:#475569;margin-bottom:6px;">📝 相关题目 (${node.questionIds.length})</div>
                    <div style="display:flex;flex-direction:column;gap:4px;">
                        ${node.questionIds.map(qId =>
                            `<div style="padding:6px 10px;background:#eef2ff;border-radius:6px;cursor:pointer;font-size:12px;color:#4f46e5;"
                                  onmouseover="this.style.background='#e0e7ff'"
                                  onmouseout="this.style.background='#eef2ff'"
                                  onclick="practiceQuestion(${qId})">🔗 题目 #${qId}</div>`
                        ).join('')}
                    </div>
                </div>
            ` : ''}
        </div>
    `;

    // 异步加载关联节点
    loadRelatedNodes(node.id);
}

// Navigate to a node by category — find first node of that category and show its detail
function navigateToCategory(category) {
    if (!graphDataCache || !graphDataCache.nodes) return;
    const catNode = graphDataCache.nodes.find(n => n.category === category);
    if (catNode) {
        showNodeDetail(catNode);
        // Highlight nodes of this category in the graph
        if (graphSvg) {
            d3.selectAll('.graph-node-circle')
                .attr('stroke', '#fff')
                .attr('stroke-width', 2);
            d3.selectAll('.graph-node-group').filter(function(d) {
                return d.category === category;
            }).select('circle')
                .attr('stroke', '#facc15')
                .attr('stroke-width', 4);
        }
    }
}

async function loadRelatedNodes(nodeId) {
    const container = document.getElementById('node-related-content');
    if (!container) return;
    try {
        const relCountEl = document.getElementById('node-detail-relations');
        const res = await fetch(API + '/api/knowledge/node/' + nodeId + '/related', {
            headers: authHeaders()
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const info = data.data;
            let html = '';
            let totalRel = 0;

            // 前置依赖
            if (info.prerequisites && info.prerequisites.length > 0) {
                totalRel += info.prerequisites.length;
                html += '<div style="margin-bottom:8px;"><span style="color:#6366f1;font-weight:600;">⬅ 前置依赖</span>';
                info.prerequisites.forEach(r => {
                    html += `<span style="display:inline-block;padding:2px 8px;margin:2px;background:#eef2ff;border-radius:4px;color:#4338ca;font-size:12px;">${r.nodeIcon || '📌'} ${escapeHtml(r.nodeName)}</span>`;
                });
                html += '</div>';
            }
            // 后续节点
            if (info.dependents && info.dependents.length > 0) {
                totalRel += info.dependents.length;
                html += '<div style="margin-bottom:8px;"><span style="color:#d97706;font-weight:600;">➡ 后续知识</span>';
                info.dependents.forEach(r => {
                    html += `<span style="display:inline-block;padding:2px 8px;margin:2px;background:#fffbeb;border-radius:4px;color:#92400e;font-size:12px;">${r.nodeIcon || '📌'} ${escapeHtml(r.nodeName)}</span>`;
                });
                html += '</div>';
            }
            // 父子
            if (info.parents && info.parents.length > 0) {
                totalRel += info.parents.length;
                html += '<div style="margin-bottom:8px;"><span style="color:#d97706;font-weight:600;">📂 所属分类</span>';
                info.parents.forEach(r => {
                    html += `<span style="display:inline-block;padding:2px 8px;margin:2px;background:#fffbeb;border-radius:4px;color:#92400e;font-size:12px;">${r.nodeIcon || '📌'} ${escapeHtml(r.nodeName)}</span>`;
                });
                html += '</div>';
            }
            if (info.children && info.children.length > 0) {
                totalRel += info.children.length;
                html += '<div style="margin-bottom:8px;"><span style="color:#d97706;font-weight:600;">📂 子知识点</span>';
                info.children.forEach(r => {
                    html += `<span style="display:inline-block;padding:2px 8px;margin:2px;background:#fffbeb;border-radius:4px;color:#92400e;font-size:12px;">${r.nodeIcon || '📌'} ${escapeHtml(r.nodeName)}</span>`;
                });
                html += '</div>';
            }
            // 关联
            if (info.related && info.related.length > 0) {
                totalRel += info.related.length;
                html += '<div style="margin-bottom:8px;"><span style="color:#059669;font-weight:600;">🔄 关联知识</span>';
                info.related.forEach(r => {
                    html += `<span style="display:inline-block;padding:2px 8px;margin:2px;background:#ecfdf5;border-radius:4px;color:#065f46;font-size:12px;">${r.nodeIcon || '📌'} ${escapeHtml(r.nodeName)}</span>`;
                });
                html += '</div>';
            }

            if (relCountEl) relCountEl.textContent = '关联 ' + totalRel + ' 个节点';
            container.innerHTML = html || '<span style="color:#94a3b8;">暂无关联节点</span>';
        } else {
            container.innerHTML = '<span style="color:#94a3b8;">加载失败</span>';
        }
    } catch (err) {
        container.innerHTML = '<span style="color:#94a3b8;">加载失败</span>';
    }
}

function showAddRelationFromNode(nodeId) {
    const node = graphDataCache ? graphDataCache.nodes.find(n => n.id === nodeId) : null;
    if (!node) return;
    const targetId = prompt('为「' + node.name + '」添加关系\n\n请输入目标知识点ID:');
    if (!targetId) return;
    const tid = parseInt(targetId);
    if (isNaN(tid)) { showToast('❌ 无效的ID', 'error'); return; }
    const targetNode = graphDataCache ? graphDataCache.nodes.find(n => n.id === tid) : null;
    if (!targetNode) { showToast('❌ 目标节点不存在', 'error'); return; }
    showCreateRelationDialog(node, targetNode);
}

function findPathInGraph() {
    // Reset modal state
    document.getElementById('fp-source-input').value = '';
    document.getElementById('fp-source-id').value = '';
    document.getElementById('fp-source-display').textContent = '';
    document.getElementById('fp-source-results').style.display = 'none';
    document.getElementById('fp-target-input').value = '';
    document.getElementById('fp-target-id').value = '';
    document.getElementById('fp-target-display').textContent = '';
    document.getElementById('fp-target-results').style.display = 'none';
    document.getElementById('fp-result').style.display = 'none';
    document.getElementById('fp-error').style.display = 'none';
    document.getElementById('find-path-modal').classList.remove('hidden');
}

function closeFindPathModal() {
    document.getElementById('find-path-modal').classList.add('hidden');
}

function findPathSearch(query, resultListId, hiddenId, displayId) {
    const resultsEl = document.getElementById(resultListId);
    const renderItems = (items) => {
        if (!items || items.length === 0) {
            resultsEl.innerHTML = '<div style="padding:10px;color:#94a3b8;font-size:12px;text-align:center;">未找到匹配节点</div>';
            resultsEl.style.display = 'block';
            return;
        }
        resultsEl.innerHTML = items.map(n =>
            '<div class="ac-item" onclick="selectPathNode(' + n.id + ',\'' + escapeHtml(n.name) + '\',\'' + hiddenId + '\',\'' + displayId + '\',\'' + resultListId + '\')">' +
                '<span class="ac-icon">' + (n.icon || '📌') + '</span>' +
                '<span class="ac-name">' + escapeHtml(n.name) + '</span>' +
                '<span class="ac-category">' + (KG_CATEGORY_NAMES[n.category] || n.category || '') + '</span>' +
            '</div>'
        ).join('');
        resultsEl.style.display = 'block';
    };

    if (!query || query.trim().length === 0) {
        if (graphDataCache && Array.isArray(graphDataCache.nodes) && graphDataCache.nodes.length > 0) {
            renderItems(graphDataCache.nodes.slice(0, 10));
        } else {
            resultsEl.style.display = 'none';
        }
        return;
    }
    resultsEl.innerHTML = '<div style="padding:8px;color:#94a3b8;font-size:12px;text-align:center;">搜索中...</div>';
    resultsEl.style.display = 'block';

    fetch(API + '/api/knowledge/node/search?q=' + encodeURIComponent(query.trim()), {
        headers: authHeaders()
    })
    .then(r => r.json())
    .then(data => renderItems(data.code === 200 ? data.data : []))
    .catch(() => {
        resultsEl.innerHTML = '<div style="padding:8px;color:#f87171;font-size:12px;text-align:center;">搜索失败</div>';
        resultsEl.style.display = 'block';
    });
}

function selectPathNode(nodeId, nodeName, hiddenId, displayId, resultListId) {
    document.getElementById(hiddenId).value = nodeId;
    const inputId = hiddenId === 'fp-source-id' ? 'fp-source-input' : 'fp-target-input';
    const inputEl = document.getElementById(inputId);
    if (inputEl) inputEl.value = nodeName;
    document.getElementById(displayId).textContent = '✅ 已选择: ' + nodeName;
    document.getElementById(resultListId).style.display = 'none';
    document.getElementById('fp-error').style.display = 'none';
}

function swapFindPathNodes() {
    const sIn = document.getElementById('fp-source-input');
    const tIn = document.getElementById('fp-target-input');
    const sId = document.getElementById('fp-source-id');
    const tId = document.getElementById('fp-target-id');
    const sDisp = document.getElementById('fp-source-display');
    const tDisp = document.getElementById('fp-target-display');
    [sIn.value, tIn.value] = [tIn.value, sIn.value];
    [sId.value, tId.value] = [tId.value, sId.value];
    [sDisp.textContent, tDisp.textContent] = [tDisp.textContent, sDisp.textContent];
}

function submitFindPath() {
    const sourceId = parseInt(document.getElementById('fp-source-id').value);
    const targetId = parseInt(document.getElementById('fp-target-id').value);
    const errorEl = document.getElementById('fp-error');

    if (!sourceId || !targetId) {
        errorEl.textContent = '❌ 请选择起点和终点节点';
        errorEl.style.display = 'block';
        return;
    }
    if (sourceId === targetId) {
        errorEl.textContent = '❌ 起点和终点不能相同';
        errorEl.style.display = 'block';
        return;
    }

    errorEl.style.display = 'none';
    document.getElementById('fp-result').style.display = 'block';
    document.getElementById('fp-result').innerHTML = '<span style="color:#64748b;">⏳ 查找路径中...</span>';

    fetch(API + '/api/knowledge/path?source=' + sourceId + '&target=' + targetId, {
        headers: authHeaders()
    })
    .then(r => r.json())
    .then(data => {
        if (data.code === 200 && data.data && data.data.length > 0) {
            const pathNames = data.data.map(n => (n.icon || '') + ' ' + escapeHtml(n.name || '#' + n.id)).join(' → ');
            document.getElementById('fp-result').innerHTML =
                '<div style="color:#16a34a;font-weight:600;margin-bottom:8px;">✅ 找到最短路径（共 ' + data.data.length + ' 个节点）</div>' +
                '<div style="font-size:14px;line-height:1.8;word-break:break-word;color:#0f172a;">' + pathNames + '</div>';
            showToast('✅ 最短路径已找到', 'success');
            highlightGraphPath(data.data);
        } else {
            document.getElementById('fp-result').innerHTML =
                '<div style="color:#f87171;font-weight:600;">❌ 未找到路径</div>' +
                '<div style="font-size:13px;color:#64748b;margin-top:4px;">两个节点之间不存在可达路径</div>';
        }
    })
    .catch(err => {
        document.getElementById('fp-result').innerHTML = '<div style="color:#f87171;">❌ 查找失败: ' + escapeHtml(err.message) + '</div>';
    });
}

// ====== 路径高亮 ======
function highlightGraphPath(pathNodes) {
    if (!graphSvg || !pathNodes || pathNodes.length === 0) return;

    const pathNodeIds = new Set(pathNodes.map(n => Number(n.id)));
    const pathNodeIdsArr = pathNodes.map(n => Number(n.id));

    // Clear previous highlight first
    clearGraphPathHighlight();

    // Highlight nodes (force view & hierarchical capsule view)
    graphSvg.selectAll('.graph-node-circle')
        .filter(d => pathNodeIds.has(d.id))
        .attr('stroke', '#f59e0b')
        .attr('stroke-width', 6);

    graphSvg.selectAll('.graph-node-group')
        .attr('opacity', d => (d && pathNodeIds.has(d.id)) ? 1 : 0.28);
    graphSvg.selectAll('.kg-capsule-bg')
        .filter(d => d && pathNodeIds.has(d.id))
        .attr('stroke', '#f59e0b')
        .attr('stroke-width', 2.8);

    const isConsecutivePathEdge = (d) => {
        if (!d) return false;
        const srcId = Number(d.sourceId ?? (typeof d.source === 'object' ? d.source.id : d.source));
        const tgtId = Number(d.targetId ?? (typeof d.target === 'object' ? d.target.id : d.target));
        for (let i = 0; i < pathNodeIdsArr.length - 1; i++) {
            const a = pathNodeIdsArr[i];
            const b = pathNodeIdsArr[i + 1];
            if ((srcId === a && tgtId === b) || (srcId === b && tgtId === a)) {
                return true;
            }
        }
        return false;
    };

    // Highlight edges between consecutive path nodes (both line and hierarchical path)
    graphSvg.selectAll('line').filter(isConsecutivePathEdge)
        .attr('stroke', '#f59e0b')
        .attr('stroke-width', 4)
        .attr('opacity', 1);

    graphSvg.selectAll('path').filter(isConsecutivePathEdge)
        .attr('stroke', '#f59e0b')
        .attr('stroke-width', 3)
        .attr('opacity', 1);
}

function clearGraphPathHighlight() {
    if (!graphSvg) return;
    const relationColors = { 'PREREQUISITE': '#6366f1', 'PARENT': '#f59e0b', 'RELATED': '#10b981' };
    const relationDash = { 'PREREQUISITE': '8,4', 'PARENT': '', 'RELATED': '4,4' };
    const relationLabels = { 'PREREQUISITE': '前置依赖', 'PARENT': '包含', 'RELATED': '关联' };

    // Reset node styling
    graphSvg.selectAll('.graph-node-circle')
        .attr('stroke', function(d) {
            if (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) return '#facc15';
            return '#fff';
        })
        .attr('stroke-width', function(d) {
            if (searchKeyword && d.name.toLowerCase().includes(searchKeyword)) return 3;
            return 2;
        });

    // Reset edge styling
    graphSvg.selectAll('line')
        .attr('stroke', d => d && d.relationType ? (relationColors[d.relationType] || '#555') : '#555')
        .attr('stroke-width', d => d && d.relationType === 'PREREQUISITE' ? 2 : 1.5)
        .attr('stroke-dasharray', d => d && d.relationType ? (relationDash[d.relationType] || '') : '')
        .attr('opacity', 0.6);
}

// ==================== Knowledge Graph Management (CRUD) ====================

let manageNodeCache = [];

function showManagePanel() {
    document.getElementById('manage-panel-modal').classList.remove('hidden');
    switchManageTab('nodes');
    loadManageNodes();
    loadManageRelations();
}

function closeManagePanel() {
    document.getElementById('manage-panel-modal').classList.add('hidden');
}

function switchManageTab(tab) {
    document.getElementById('manage-nodes-tab').classList.toggle('active', tab === 'nodes');
    document.getElementById('manage-relations-tab').classList.toggle('active', tab === 'relations');
    document.getElementById('manage-nodes-panel').style.display = tab === 'nodes' ? 'block' : 'none';
    document.getElementById('manage-relations-panel').style.display = tab === 'relations' ? 'block' : 'none';
}

// ====== Node Management ======

async function loadManageNodes() {
    const container = document.getElementById('manage-node-list');
    container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:40px;">加载中...</div>';
    try {
        const res = await fetch(API + '/api/knowledge/node/list', { headers: authHeaders() });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const nodes = data.data;
            manageNodeCache = nodes;
            document.getElementById('manage-node-count').textContent = nodes.length;
            if (nodes.length === 0) {
                container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:40px;">暂无节点</div>';
                return;
            }
            const catNames = {
                'basic': '编程基础', 'structure': '数据结构', 'algorithm': '算法基础',
                'sort': '排序算法', 'search': '搜索算法', 'advanced': '高级算法',
                'string': '字符串', 'oop': '面向对象'
            };
            container.innerHTML = nodes.map(n => {
                const catColor = {
                    'basic': '#6366f1', 'structure': '#f59e0b', 'algorithm': '#10b981',
                    'sort': '#ef4444', 'search': '#8b5cf6', 'advanced': '#ec4899',
                    'string': '#14b8a6', 'oop': '#f97316'
                };
                return '<div class="manage-node-item">' +
                    '<div class="manage-item-info">' +
                        '<div class="manage-item-name">' + (n.icon || '📌') + ' ' + escapeHtml(n.name) + '</div>' +
                        '<div class="manage-item-meta">' +
                            '<span style="color:' + (catColor[n.category] || '#6b7280') + ';">●</span> ' + (catNames[n.category] || n.category) +
                            ' · ⭐' + (n.difficulty || 1) +
                            '<span style="margin-left:12px;color:#94a3b8;">排序: ' + (n.sortOrder || '-') + '</span>' +
                        '</div>' +
                    '</div>' +
                    '<div class="manage-item-actions">' +
                        '<button class="btn btn-sm btn-outline" onclick="editNode(' + n.id + ')" style="padding:4px 10px;font-size:12px;">✏️ 编辑</button>' +
                        '<button class="btn btn-sm btn-danger" onclick="deleteNode(' + n.id + ')" style="padding:4px 10px;font-size:12px;">🗑️</button>' +
                    '</div>' +
                '</div>';
            }).join('');
        } else {
            container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">❌ 加载失败</div>';
        }
    } catch (err) {
        container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">❌ ' + escapeHtml(err.message) + '</div>';
    }
}

function showAddNodeModal() {
    closeManagePanel();
    document.getElementById('node-modal-title').textContent = '📌 添加知识点节点';
    document.getElementById('node-form-id').value = '';
    document.getElementById('node-form-name').value = '';
    document.getElementById('node-form-desc').value = '';
    document.getElementById('node-form-category').value = 'basic';
    document.getElementById('node-form-difficulty').value = '3';
    document.getElementById('node-form-icon').value = '📌';
    document.getElementById('node-form-sort').value = '';
    document.getElementById('node-form-error').style.display = 'none';
    document.getElementById('node-modal').classList.remove('hidden');
}

function editNode(nodeId) {
    const node = manageNodeCache.find(n => n.id === nodeId);
    if (!node) { showToast('未找到节点', 'error'); return; }
    document.getElementById('node-modal-title').textContent = '✏️ 编辑知识点 - ' + node.name;
    document.getElementById('node-form-id').value = node.id;
    document.getElementById('node-form-name').value = node.name || '';
    document.getElementById('node-form-desc').value = node.description || '';
    document.getElementById('node-form-category').value = node.category || 'basic';
    document.getElementById('node-form-difficulty').value = node.difficulty || '3';
    document.getElementById('node-form-icon').value = node.icon || '📌';
    document.getElementById('node-form-sort').value = node.sortOrder || '';
    document.getElementById('node-form-error').style.display = 'none';
    document.getElementById('node-modal').classList.remove('hidden');
}

function closeNodeModal() {
    document.getElementById('node-modal').classList.add('hidden');
}

async function submitNodeForm() {
    const id = document.getElementById('node-form-id').value;
    const name = document.getElementById('node-form-name').value.trim();
    const desc = document.getElementById('node-form-desc').value.trim();
    const category = document.getElementById('node-form-category').value;
    const difficulty = parseInt(document.getElementById('node-form-difficulty').value);
    const icon = document.getElementById('node-form-icon').value.trim() || '📌';
    const sortOrder = parseInt(document.getElementById('node-form-sort').value) || 0;
    
    if (!name) {
        document.getElementById('node-form-error').textContent = '❌ 节点名称不能为空';
        document.getElementById('node-form-error').style.display = 'block';
        return;
    }
    
    const body = { name, description: desc, category, difficulty, icon, sortOrder };
    if (id) body.id = parseInt(id);
    
    try {
        const method = id ? 'PUT' : 'POST';
        const res = await fetch(API + '/api/knowledge/node', {
            method: method,
            headers: authHeaders(),
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast(id ? '✅ 节点已更新' : '✅ 节点已创建', 'success');
            closeNodeModal();
            loadKnowledgeGraph();
            loadManageNodes();
        } else {
            document.getElementById('node-form-error').textContent = '❌ ' + (data.msg || '操作失败');
            document.getElementById('node-form-error').style.display = 'block';
        }
    } catch (err) {
        document.getElementById('node-form-error').textContent = '❌ 网络错误: ' + err.message;
        document.getElementById('node-form-error').style.display = 'block';
    }
}

async function deleteNode(nodeId) {
    const node = manageNodeCache.find(n => n.id === nodeId);
    if (!confirm('确定要删除知识点「' + (node ? node.name : '#' + nodeId) + '」吗？\n相关的关系和掌握度记录也会被删除。')) return;
    try {
        const res = await fetch(API + '/api/knowledge/node/' + nodeId, {
            method: 'DELETE',
            headers: authHeaders()
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('✅ 节点已删除', 'success');
            loadKnowledgeGraph();
            loadManageNodes();
            loadManageRelations();
        } else {
            showToast('❌ ' + (data.msg || '删除失败'), 'error');
        }
    } catch (err) {
        showToast('❌ 网络错误: ' + err.message, 'error');
    }
}

// ====== Relation Management ======

let manageRelationCache = [];

async function loadManageRelations() {
    const container = document.getElementById('manage-relation-list');
    container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:40px;">加载中...</div>';
    try {
        const res = await fetch(API + '/api/knowledge/relation/list', { headers: authHeaders() });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const relations = data.data;
            manageRelationCache = relations;
            document.getElementById('manage-relation-count').textContent = relations.length;
            if (relations.length === 0) {
                container.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:40px;">暂无关系</div>';
                return;
            }
            // 也需要加载节点名映射
            if (manageNodeCache.length === 0) {
                await loadManageNodes();
            }
            container.innerHTML = relations.map(r => {
                const sourceNode = manageNodeCache.find(n => n.id === r.sourceId);
                const targetNode = manageNodeCache.find(n => n.id === r.targetId);
                const typeLabels = { 'PREREQUISITE': '前置依赖', 'PARENT': '包含', 'RELATED': '关联' };
                const typeBadge = {
                    'PREREQUISITE': 'manage-badge type-prerequisite',
                    'PARENT': 'manage-badge type-parent',
                    'RELATED': 'manage-badge type-related'
                };
                return '<div class="manage-relation-item">' +
                    '<div class="manage-item-info">' +
                        '<div class="manage-item-name">' +
                            '<span class="' + (typeBadge[r.relationType] || '') + '">' + (typeLabels[r.relationType] || r.relationType) + '</span>' +
                        '</div>' +
                        '<div class="manage-item-meta">' +
                            (sourceNode ? escapeHtml(sourceNode.name) : '#' + r.sourceId) +
                            ' <span style="color:#94a3b8;">→</span> ' +
                            (targetNode ? escapeHtml(targetNode.name) : '#' + r.targetId) +
                            (r.description ? ' <span style="color:#94a3b8;">| ' + escapeHtml(r.description) + '</span>' : '') +
                        '</div>' +
                    '</div>' +
                    '<div class="manage-item-actions">' +
                        '<button class="btn btn-sm btn-outline" onclick="editRelation(' + r.id + ')" style="padding:4px 10px;font-size:12px;">✏️</button>' +
                        '<button class="btn btn-sm btn-danger" onclick="deleteRelation(' + r.id + ')" style="padding:4px 10px;font-size:12px;">🗑️</button>' +
                    '</div>' +
                '</div>';
            }).join('');
        } else {
            container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">❌ 加载失败</div>';
        }
    } catch (err) {
        container.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">❌ ' + escapeHtml(err.message) + '</div>';
    }
}

function populateRelationSelects() {
    const sourceSelect = document.getElementById('relation-form-source');
    const targetSelect = document.getElementById('relation-form-target');
    sourceSelect.innerHTML = '';
    targetSelect.innerHTML = '';
    if (manageNodeCache.length === 0) return;
    manageNodeCache.forEach(n => {
        const option = '<option value="' + n.id + '">' + (n.icon || '📌') + ' ' + escapeHtml(n.name) + '</option>';
        sourceSelect.innerHTML += option;
        targetSelect.innerHTML += option;
    });
    // 默认不同
    if (targetSelect.options.length > 1) targetSelect.selectedIndex = 1;
}

function showAddRelationModal() {
    closeManagePanel();
    document.getElementById('relation-modal-title').textContent = '🔗 添加知识点关系';
    document.getElementById('relation-form-id').value = '';
    document.getElementById('relation-form-type').value = 'PREREQUISITE';
    document.getElementById('relation-form-desc').value = '';
    document.getElementById('relation-form-error').style.display = 'none';
    populateRelationSelects();
    document.getElementById('relation-modal').classList.remove('hidden');
}

function editRelation(relationId) {
    const rel = manageRelationCache.find(r => r.id === relationId);
    if (!rel) { showToast('未找到关系', 'error'); return; }
    document.getElementById('relation-modal-title').textContent = '✏️ 编辑关系 #' + relationId;
    document.getElementById('relation-form-id').value = rel.id;
    document.getElementById('relation-form-type').value = rel.relationType;
    document.getElementById('relation-form-desc').value = rel.description || '';
    document.getElementById('relation-form-error').style.display = 'none';
    populateRelationSelects();
    document.getElementById('relation-form-source').value = rel.sourceId;
    document.getElementById('relation-form-target').value = rel.targetId;
    document.getElementById('relation-modal').classList.remove('hidden');
}

function closeRelationModal() {
    document.getElementById('relation-modal').classList.add('hidden');
}

async function submitRelationForm() {
    const id = document.getElementById('relation-form-id').value;
    const sourceId = parseInt(document.getElementById('relation-form-source').value);
    const targetId = parseInt(document.getElementById('relation-form-target').value);
    const relationType = document.getElementById('relation-form-type').value;
    const description = document.getElementById('relation-form-desc').value.trim();
    
    if (sourceId === targetId) {
        document.getElementById('relation-form-error').textContent = '❌ 源节点和目标节点不能相同';
        document.getElementById('relation-form-error').style.display = 'block';
        return;
    }
    
    const body = { sourceId, targetId, relationType, description };
    if (id) body.id = parseInt(id);
    
    try {
        const method = id ? 'PUT' : 'POST';
        const res = await fetch(API + '/api/knowledge/relation', {
            method: method,
            headers: authHeaders(),
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast(id ? '✅ 关系已更新' : '✅ 关系已创建', 'success');
            closeRelationModal();
            loadKnowledgeGraph();
            loadManageRelations();
        } else {
            document.getElementById('relation-form-error').textContent = '❌ ' + (data.msg || '操作失败');
            document.getElementById('relation-form-error').style.display = 'block';
        }
    } catch (err) {
        document.getElementById('relation-form-error').textContent = '❌ 网络错误: ' + err.message;
        document.getElementById('relation-form-error').style.display = 'block';
    }
}

async function deleteRelation(relationId) {
    if (!confirm('确定要删除此关系吗？')) return;
    try {
        const res = await fetch(API + '/api/knowledge/relation/' + relationId, {
            method: 'DELETE',
            headers: authHeaders()
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('✅ 关系已删除', 'success');
            loadKnowledgeGraph();
            loadManageRelations();
        } else {
            showToast('❌ ' + (data.msg || '删除失败'), 'error');
        }
    } catch (err) {
        showToast('❌ 网络错误: ' + err.message, 'error');
    }
}

// ==================== Weakness Analysis ====================
async function loadWeaknessAnalysis() {
    const panel = document.getElementById('weakness-panel');
    panel.innerHTML = '<div style="text-align:center;color:#94a3b8;padding:40px;"><div style="font-size:36px;margin-bottom:12px;">📊</div><p>加载分析数据...</p></div>';

    try {
        const res = await fetch(API + '/api/knowledge/weakness', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            renderWeaknessAnalysis(data.data);
        } else {
            panel.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">❌ ' + (data.msg || '加载失败') + '</div>';
        }
    } catch (err) {
        panel.innerHTML = '<div style="text-align:center;color:var(--danger);padding:40px;">❌ 网络错误: ' + err.message + '</div>';
    }
}

function renderWeaknessAnalysis(analysis) {
    const panel = document.getElementById('weakness-panel');
    
    let html = `
        <div class="weakness-overall" style="margin-bottom:16px;">
            <div style="display:flex;justify-content:space-between;align-items:center;padding:12px 16px;background:#f8fafc;border-radius:10px;">
                <span style="color:#334155;font-size:14px;">📊 综合掌握度</span>
                <span style="font-size:20px;font-weight:700;color:${analysis.overallMastery >= 60 ? '#4ade80' : analysis.overallMastery >= 30 ? '#facc15' : '#f87171'};">${Math.round(analysis.overallMastery)}%</span>
            </div>
        </div>
    `;

    // 薄弱点列表
    if (analysis.weaknesses && analysis.weaknesses.length > 0) {
        html += '<div style="margin-bottom:12px;"><span style="color:#f87171;font-size:13px;font-weight:600;">⚠️ 薄弱知识点 (' + analysis.weaknesses.length + '个)</span></div>';
        html += '<div style="max-height:250px;overflow-y:auto;overflow-x:hidden;">';
        analysis.weaknesses.slice(0, 8).forEach(w => {
            const pct = Math.round(w.masteryLevel);
            const score = Math.round(w.weaknessScore);
            html += `
                <div style="padding:10px 12px;margin-bottom:8px;background:#f8fafc;border-radius:8px;border-left:3px solid ${score > 70 ? '#f87171' : '#fb923c'};">
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                        <span style="color:#1e293b;font-size:13px;font-weight:500;">${escapeHtml(w.knowledgeName)}</span>
                        <span style="color:${pct >= 40 ? '#facc15' : '#f87171'};font-size:12px;font-weight:600;">${pct}%</span>
                    </div>
                    <div style="height:4px;background:#e2e8f0;border-radius:2px;margin-bottom:4px;">
                        <div style="height:100%;width:${pct}%;background:${pct >= 60 ? '#4ade80' : pct >= 30 ? '#facc15' : '#f87171'};border-radius:2px;transition:width 0.5s;"></div>
                    </div>
                    <div style="font-size:11px;color:#94a3b8;margin-bottom:4px;">${escapeHtml(w.suggestion || '')}</div>
                    ${w.questionIds && w.questionIds.length > 0
                        ? `<div style="margin-top:4px;">${w.questionIds.slice(0, 3).map(qId =>
                            `<span style="display:inline-block;padding:2px 8px;margin:2px 4px 2px 0;background:rgba(99,102,241,.2);border-radius:10px;font-size:11px;color:#a5b4fc;cursor:pointer;transition:all .2s;"
                                   onmouseover="this.style.background='rgba(99,102,241,.4)'"
                                   onmouseout="this.style.background='rgba(99,102,241,.2)'"
                                   onclick="practiceQuestion(${qId});event.stopPropagation();">
                                🔗 练习 #${qId}
                            </span>`
                        ).join('')}${w.questionIds.length > 3 ? `<span style="font-size:10px;color:#94a3b8;">+${w.questionIds.length - 3}</span>` : ''}</div>`
                        : ''}
                </div>
            `;
        });
        html += '</div>';
    } else if (analysis.blindSpots && analysis.blindSpots.length > 0) {
        html += '<div style="text-align:center;padding:16px;color:#64748b;font-size:13px;">📌 暂无已暴露的薄弱点，建议从下方未学习知识点开始练习</div>';
    } else {
        html += '<div style="text-align:center;padding:20px;color:#4ade80;">🎉 知识掌握均衡，暂无明显薄弱点或盲区！</div>';
    }

    // 知识盲区
    if (analysis.blindSpots && analysis.blindSpots.length > 0) {
        html += `<div style="margin-top:12px;"><span style="color:#64748b;font-size:13px;">🔍 知识盲区 (${analysis.blindSpots.length}个未学习知识点)</span></div>`;
        html += '<div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:8px;">';
        analysis.blindSpots.slice(0, 6).forEach(name => {
            html += `<span style="padding:4px 10px;background:#f1f5f9;border-radius:12px;font-size:12px;color:#64748b;">${escapeHtml(name)}</span>`;
        });
        if (analysis.blindSpots.length > 6) {
            html += `<span style="padding:4px 10px;background:#f1f5f9;border-radius:12px;font-size:12px;color:#94a3b8;">+${analysis.blindSpots.length - 6}</span>`;
        }
        html += '</div>';
    }

    panel.innerHTML = html;
}

// ==================== Learning Path ====================

async function loadLearningPath() {
    const stepsEl = document.getElementById('learning-path-steps');
    stepsEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#94a3b8;">加载学习路径中...</div>';
    try {
        const res = await fetch(API + '/api/learning-path/recommend', { headers: { 'Authorization': 'Bearer ' + token } });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            renderLearningPath(data.data);
        } else {
            stepsEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#ef4444;">加载失败: ' + (data.msg || '未知错误') + '</div>';
        }
    } catch (err) {
        stepsEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#ef4444;">网络错误: ' + err.message + '</div>';
    }
}

function renderLearningPath(data) {
    // Update overview
    const mastery = data.overallMastery || 0;
    document.getElementById('lp-mastery-pct').textContent = mastery.toFixed(1) + '%';
    document.getElementById('lp-progress-bar').style.width = mastery + '%';
    const stageTotalNodes = (data.pathSteps || []).reduce((sum, stage) => sum + ((stage.nodes && stage.nodes.length) || stage.totalCount || 0), 0);
    const displayTotalNodes = stageTotalNodes > 0 ? stageTotalNodes : (data.totalNodes || 0);
    document.getElementById('lp-node-count').textContent = '已完成 ' + (data.masteredNodes || 0) + ' / ' + displayTotalNodes + ' 个知识点';
    document.getElementById('lp-stage-count').textContent = '已完成 ' + (data.completedStages || 0) + ' / ' + (data.totalStages || 0) + ' 阶段';

    // Update AI suggestion
    const aiEl = document.getElementById('lp-ai-suggestion');
    const currentStageObj = (data.pathSteps || []).find(s => s.currentStage) || (data.pathSteps || [])[0];
    const fallbackSuggestion = currentStageObj
        ? '建议优先完成「' + (currentStageObj.stageName || '当前阶段') + '」，点击下方蓝色知识点即可直达对应题库练习。'
        : '继续按照学习路径前进吧！';
    const rawSuggestion = (data.aiSuggestion || '').trim();
    aiEl.textContent = (!rawSuggestion || rawSuggestion.includes('暂无AI建议')) ? fallbackSuggestion : rawSuggestion;

    // Render timeline
    const stepsEl = document.getElementById('learning-path-steps');
    if (!data.pathSteps || data.pathSteps.length === 0) {
        stepsEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#94a3b8;">暂无学习路径数据</div>';
        return;
    }

    let html = '<div style="position:relative;padding-left:28px;">';
    html += '<div style="position:absolute;left:12px;top:14px;bottom:18px;width:2px;background:#e2e8f0;"></div>';

    data.pathSteps.forEach((stage, idx) => {
        const isCompleted = stage.completedCount === stage.totalCount && stage.totalCount > 0;
        const isCurrent = !!stage.currentStage;
        const defaultExpanded = isCurrent || idx < 2;
        const dotColor = isCompleted ? '#22c55e' : isCurrent ? '#6366f1' : '#cbd5e1';
        const dotShadow = isCurrent ? '0 0 0 4px rgba(99,102,241,.2)' : 'none';
        const borderColor = isCurrent ? '#6366f1' : '#e2e8f0';
        const bgColor = isCurrent ? '#f8fafc' : '#ffffff';

        html += '<div class="lp-stage-card" style="position:relative;margin-bottom:14px;padding:16px 20px;background:' + bgColor + ';border:1px solid ' + borderColor + ';border-radius:12px;transition:all .2s;">';
        html += '<div style="position:absolute;left:-23px;top:22px;width:12px;height:12px;border-radius:50%;background:' + dotColor + ';border:2.5px solid #fff;box-shadow:' + dotShadow + ';z-index:1;"></div>';

        html += '<div style="display:flex;justify-content:space-between;align-items:center;cursor:pointer;gap:12px;" onclick="toggleLpStageBody(' + idx + ')">';
        html += '<div style="display:flex;align-items:center;gap:10px;min-width:0;">';
        html += '<span style="font-size:15px;font-weight:600;color:#0f172a;">阶段 ' + (idx + 1) + ' · ' + escapeHtml(stage.stageName || '') + '</span>';
        if (isCurrent) {
            html += '<span style="font-size:11px;padding:2px 8px;border-radius:999px;background:#eef2ff;color:#4f46e5;font-weight:600;">当前阶段</span>';
        }
        html += '</div>';
        html += '<div style="display:flex;align-items:center;gap:10px;flex-shrink:0;">';
        html += '<span style="font-size:12px;color:#64748b;background:#f1f5f9;padding:3px 10px;border-radius:999px;">' + (stage.completedCount || 0) + '/' + (stage.totalCount || 0) + '</span>';
        html += '<span id="lp-arrow-' + idx + '" style="font-size:12px;color:#94a3b8;">' + (defaultExpanded ? '▾' : '▸') + '</span>';
        html += '</div></div>';

        html += '<div id="lp-stage-body-' + idx + '" style="display:' + (defaultExpanded ? 'block' : 'none') + ';margin-top:10px;">';
        if (stage.description) {
            html += '<div style="font-size:13px;color:#64748b;margin-bottom:10px;line-height:1.5;">' + escapeHtml(stage.description) + '</div>';
        }

        const pct = stage.totalCount > 0 ? Math.round((stage.completedCount || 0) / stage.totalCount * 100) : 0;
        html += '<div style="height:5px;background:#f1f5f9;border-radius:999px;overflow:hidden;margin-bottom:12px;">';
        html += '<div style="height:100%;width:' + pct + '%;background:' + (isCompleted ? '#22c55e' : 'linear-gradient(90deg,#6366f1,#8b5cf6)') + ';border-radius:999px;transition:width .5s;"></div>';
        html += '</div>';

        if (stage.nodes && stage.nodes.length > 0) {
            html += '<div style="display:flex;flex-wrap:wrap;gap:8px;">';
            stage.nodes.forEach(node => {
                const nodeStatus = node.status || 'LOCKED';
                let nodeBg, nodeColor, nodeBorder, statusDot, cursorStyle, clickAttr;
                switch (nodeStatus) {
                    case 'COMPLETED': nodeBg = '#f0fdf4'; nodeColor = '#15803d'; nodeBorder = '#bbf7d0'; statusDot = '#22c55e'; cursorStyle = 'pointer'; break;
                    case 'IN_PROGRESS': nodeBg = '#eef2ff'; nodeColor = '#4f46e5'; nodeBorder = '#c7d2fe'; statusDot = '#6366f1'; cursorStyle = 'pointer'; break;
                    case 'AVAILABLE': nodeBg = '#eff6ff'; nodeColor = '#1d4ed8'; nodeBorder = '#bfdbfe'; statusDot = '#3b82f6'; cursorStyle = 'pointer'; break;
                    default: nodeBg = '#f8fafc'; nodeColor = '#94a3b8'; nodeBorder = '#e2e8f0'; statusDot = '#cbd5e1'; cursorStyle = 'not-allowed';
                }
                clickAttr = nodeStatus !== 'LOCKED'
                    ? 'onclick="startLearningFromPath(\'' + escapeHtml(node.knowledgeName || '') + '\',' + (node.difficulty || 1) + ')"'
                    : 'title="请先完成前置知识点后再来学习"';
                html += '<span style="display:inline-flex;align-items:center;gap:6px;padding:6px 12px;background:' + nodeBg + ';color:' + nodeColor + ';border:1px solid ' + nodeBorder + ';border-radius:999px;font-size:12.5px;font-weight:500;cursor:' + cursorStyle + ';transition:all .15s;" ' + clickAttr + '>';
                html += '<span style="width:7px;height:7px;border-radius:50%;background:' + statusDot + ';flex-shrink:0;"></span>';
                html += escapeHtml(node.knowledgeName || '');
                html += '</span>';
            });
            html += '</div>';
        }
        html += '</div></div>';
    });
    html += '</div>';
    stepsEl.innerHTML = html;
}

function toggleLpStageBody(idx) {
    const body = document.getElementById('lp-stage-body-' + idx);
    const arrow = document.getElementById('lp-arrow-' + idx);
    if (!body) return;
    const isHidden = body.style.display === 'none';
    body.style.display = isHidden ? 'block' : 'none';
    if (arrow) arrow.textContent = isHidden ? '▾' : '▸';
}

function toggleAllLpStages() {
    const btn = document.getElementById('lp-toggle-all-btn');
    const bodies = document.querySelectorAll('[id^="lp-stage-body-"]');
    const anyCollapsed = Array.from(bodies).some(b => b.style.display === 'none');
    bodies.forEach((b, idx) => {
        b.style.display = anyCollapsed ? 'block' : 'none';
        const arrow = document.getElementById('lp-arrow-' + idx);
        if (arrow) arrow.textContent = anyCollapsed ? '▾' : '▸';
    });
    if (btn) btn.textContent = anyCollapsed ? '收起全部阶段' : '展开全部阶段';
}

/**
 * 从学习路径跳转到对应知识点的题库练习
 */
function startLearningFromPath(knowledgeName, difficulty) {
    // 设置搜索关键词为知识点名称
    const searchInput = document.getElementById('question-search');
    if (searchInput) {
        searchInput.value = knowledgeName;
    }
    // 重置难度筛选
    const diffSelect = document.getElementById('question-difficulty');
    if (diffSelect) {
        diffSelect.value = '';
    }
    // 重置分类筛选
    const catSelect = document.getElementById('question-category');
    if (catSelect) {
        catSelect.value = '';
    }
    // 切换到题库标签（会自动触发搜索）
    switchTab('question-tab');
    showToast('🎯 正在查找「' + knowledgeName + '」相关题目', 'info');
}

// ==================== Community ====================

let communityCurrentTag = '';
let commCurrentPage = 1;
let commTotalPages = 1;

function getAvatarUrl(username) {
    return 'https://api.dicebear.com/7.x/pixel-art-neutral/svg?seed=' + encodeURIComponent(username || 'default');
}

function getTimeAgo(timeStr) {
    if (!timeStr) return '';
    const now = new Date();
    const date = new Date(timeStr);
    const diff = Math.floor((now - date) / 1000);
    if (diff < 60) return 'just now';
    if (diff < 3600) return Math.floor(diff / 60) + 'm ago';
    if (diff < 86400) return Math.floor(diff / 3600) + 'h ago';
    if (diff < 2592000) return Math.floor(diff / 86400) + 'd ago';
    return date.toLocaleDateString();
}

function searchCommunityPosts() { commCurrentPage = 1; loadCommunityPosts(); }

function parsePostTags(rawTags) {
    return (rawTags || '')
        .split(/[,，\s]+/)
        .map(t => t.replace(/^#+/, '').trim())
        .filter(Boolean);
}

async function loadCommunityPosts(page) {
    if (page) commCurrentPage = page;
    const keyword = document.getElementById('comm-search') ? document.getElementById('comm-search').value.trim() : '';
    const tag = communityCurrentTag;
    const listEl = document.getElementById('community-post-list');
    listEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#94a3b8;">加载中...</div>';
    try {
        const params = new URLSearchParams({ page: commCurrentPage, size: 15 });
        if (keyword) params.set('keyword', keyword);
        if (tag) params.set('tag', tag);
        const res = await fetch(API + '/api/community/posts?' + params, { headers: { 'Authorization': 'Bearer ' + token } });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            renderCommunityPosts(data.data);
            updateCommunityStats(data.data);
        } else listEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#ef4444;">加载失败</div>';
    } catch (err) { listEl.innerHTML = '<div style="text-align:center;padding:60px 20px;color:#ef4444;">加载出错</div>'; }
}

function renderCommunityPosts(data) {
    const listEl = document.getElementById('community-post-list');
    const posts = data.posts || [];
    if (posts.length === 0) {
        listEl.innerHTML = '<div style="text-align:center;padding:60px 20px;"><div style="font-size:48px;margin-bottom:16px;">📭</div><div style="font-size:16px;color:#94a3b8;margin-bottom:8px;">暂无帖子</div></div>';
        return;
    }
    let html = '';
    posts.forEach(post => {
        const tc = ['#6366f1','#10b981','#f59e0b','#ef4444','#8b5cf6','#06b6d4'];
        const tags = parsePostTags(post.tags).slice(0, 3);
        const rawContent = (post.content || '').replace(/\s+/g, ' ').trim();
        const snippet = rawContent.length > 95 ? rawContent.slice(0, 95) + '…' : rawContent;
        const timeStr = post.createTime ? String(post.createTime).replace('T', ' ').slice(0, 16) : '';
        html += '<div class="comm-post-card" style="margin-bottom:0;" onclick="openPostDetail(' + post.id + ')"><div class="comm-post-body"><div class="comm-post-title-row">';
        if (post.isPinned) html += '<span class="comm-pin-badge">📌 置顶</span>';
        html += '<div class="comm-post-title">' + escapeHtml(post.title || '') + '</div></div>';
        if (snippet) {
            html += '<div style="font-size:13px;color:#64748b;line-height:1.55;margin:6px 0 8px;">' + escapeHtml(snippet) + '</div>';
        }
        if (tags.length) {
            html += '<div class="comm-post-tags">';
            tags.forEach((t, i) => {
                html += '<span class="comm-tag" style="background:' + tc[i % tc.length] + '15;color:' + tc[i % tc.length] + ';" onclick="event.stopPropagation();filterCommunityByTag(\'' + escapeHtml(t) + '\')">#' + escapeHtml(t) + '</span>';
            });
            html += '</div>';
        }
        html += '<div class="comm-post-meta"><span>👤 ' + escapeHtml(post.username || '匿名用户') + '</span>';
        if (timeStr) html += '<span>🕒 ' + escapeHtml(timeStr) + '</span>';
        html += '<span>💬 ' + (post.replyCount || 0) + '</span><span>👁️ ' + (post.viewCount || 0) + '</span>';
        html += '<span>' + (post.liked ? '💜' : '🤍') + ' ' + (post.likeCount || 0) + '</span></div></div></div>';
    });
    listEl.innerHTML = html;

    const pagEl = document.getElementById('comm-pagination');
    const total = data.total || 0, size = data.size || 15, cp = data.page || 1;
    if (!total || total <= size) { pagEl.style.display = 'none'; return; }
    pagEl.style.display = 'flex';
    const tp = Math.ceil(total / size); commTotalPages = tp;
    let ph = '<button class="btn btn-sm btn-outline" onclick="loadCommunityPosts(1)" ' + (cp <= 1 ? 'disabled' : '') + '>«</button>';
    ph += '<button class="btn btn-sm btn-outline" onclick="loadCommunityPosts(' + (cp-1) + ')" ' + (cp <= 1 ? 'disabled' : '') + '>‹</button>';
    for (let i = Math.max(1, cp-2); i <= Math.min(tp, cp+2); i++) {
        ph += '<button class="btn btn-sm ' + (i === cp ? 'btn-primary' : 'btn-outline') + '" onclick="loadCommunityPosts(' + i + ')">' + i + '</button>';
    }
    ph += '<button class="btn btn-sm btn-outline" onclick="loadCommunityPosts(' + (cp+1) + ')" ' + (cp >= tp ? 'disabled' : '') + '>›</button>';
    ph += '<button class="btn btn-sm btn-outline" onclick="loadCommunityPosts(' + tp + ')" ' + (cp >= tp ? 'disabled' : '') + '>»</button>';
    pagEl.innerHTML = ph;
}

function updateCommunityStats(data) {
    const tp = data.total || 0;
    const se = document.getElementById('comm-stat-posts');
    const re = document.getElementById('comm-stat-replies');
    const ab = document.getElementById('comm-activity-bar');
    if (se) se.textContent = tp;
    let tr = 0;
    if (data.posts) { data.posts.forEach(p => { tr += (p.replyCount || 0); }); }
    if (re) re.textContent = tr;
    if (ab) ab.style.width = (tp > 0 ? Math.min(Math.max(tp * 10 + tr * 6, 18), 100) : 0) + '%';
}

async function loadCommunityTags() {
    try {
        const res = await fetch(API + '/api/community/tags', { headers: { 'Authorization': 'Bearer ' + token } });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            const rawList = Array.isArray(data.data) ? data.data : [];
            const tags = [...new Set(rawList.flatMap(t => parsePostTags(t)))];
            const tge = document.getElementById('comm-tags');
            if (tge) {
                const tc = ['#6366f1','#f59e0b','#10b981','#ec4899','#3b82f6','#8b5cf6','#f97316','#14b8a6'];
                let th = '<span class="comm-tag-pill active" onclick="filterCommunityByTag(\'\')" style="cursor:pointer;">全部</span>';
                tags.forEach((tag, i) => {
                    const c = tc[i % tc.length];
                    th += '<span class="comm-tag-pill" onclick="filterCommunityByTag(\'' + escapeHtml(tag) + '\')" style="cursor:pointer;background:' + c + '14;color:' + c + ';border-color:' + c + '33;">#' + escapeHtml(tag) + '</span>';
                });
                tge.innerHTML = th;
            }
        }
    } catch (err) { console.error(err); }
}

function filterCommunityByTag(tag) {
    communityCurrentTag = tag;
    document.querySelectorAll('#comm-tags .comm-tag-pill').forEach(el => {
        el.classList.toggle('active', el.textContent === (tag ? '#' + tag : '全部'));
    });
    const filterBar = document.getElementById('comm-active-filter');
    if (filterBar) {
        if (tag) {
            filterBar.style.display = 'block';
            filterBar.innerHTML = '当前筛选标签：<strong>#' + escapeHtml(tag) + '</strong> <button type="button" onclick="filterCommunityByTag(\'\')" style="margin-left:8px;border:none;background:#eef2ff;color:#4f46e5;padding:2px 8px;border-radius:999px;cursor:pointer;font-size:12px;">清除筛选 ✕</button>';
        } else {
            filterBar.style.display = 'none';
            filterBar.innerHTML = '';
        }
    }
    commCurrentPage = 1;
    loadCommunityPosts();
}
function openPostDetail(postId) {
    document.getElementById('post-detail-modal').classList.remove('hidden');
    const container = document.getElementById('post-detail-content');
    container.innerHTML = '<div style="text-align:center;padding:40px;color:#94a3b8;"><p>加载中...</p></div>';
    loadPostDetailContent(postId);
}

function closePostDetail() {
    document.getElementById('post-detail-modal').classList.add('hidden');
}

async function loadPostDetailContent(postId) {
    try {
        const res = await fetch(API + '/api/community/post/' + postId, { headers: authHeaders() });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            renderPostDetail(data.data);
        } else {
            document.getElementById('post-detail-content').innerHTML = '<div style="text-align:center;padding:40px;color:#94a3b8;">' + escapeHtml(data.msg || '获取详情失败') + '</div>';
        }
    } catch (err) {
        console.error('Load post detail error:', err);
        document.getElementById('post-detail-content').innerHTML = '<div style="text-align:center;padding:40px;color:#f87171;">网络错误: ' + escapeHtml(err.message) + '</div>';
    }
}

function renderPostDetail(detail) {
    const container = document.getElementById('post-detail-content');
    const time = detail.createTime ? new Date(detail.createTime).toLocaleString('zh-CN') : '';
    const tags = detail.tags ? detail.tags.split(',').filter(t => t.trim()) : [];
    const isOwner = userInfo && (userInfo.id === detail.userId || userInfo.userId === detail.userId);
    const avatarUrl = getAvatarUrl(detail.username);
    const tagColors = ['#6366f1','#f59e0b','#10b981','#ec4899','#3b82f6','#8b5cf6','#f97316','#14b8a6'];

    // 控制回复输入框：未登录则禁用并提示登录
    const replyInputDisabled = !token || !userInfo;
    const replyPlaceholder = replyInputDisabled ? '请先登录后再回复' : '写下你的回复...';

    let html = `
        <!-- 帖子头部 -->
        <div class="post-detail-header">
            <div class="post-detail-author">
                <img src="${avatarUrl}" alt="avatar" width="48" height="48" style="border-radius:50%;background:#f1f5f9;">
                <div>
                    <div class="post-detail-author-name">${escapeHtml(detail.username || '匿名')}</div>
                    <div style="font-size:12px;color:#94a3b8;margin-top:2px;">${time}</div>
                </div>
            </div>
            ${isOwner ? `<button class="btn btn-sm btn-outline" onclick="deletePost(${detail.id})" style="color:#f87171;border-color:rgba(248,113,113,.3);padding:4px 12px;font-size:12px;">🗑️ 删除</button>` : ''}
        </div>
        <!-- 帖子标题和标签 -->
        <h2 class="post-detail-title">${escapeHtml(detail.title)}</h2>
        <div style="display:flex;gap:6px;flex-wrap:wrap;margin-bottom:16px;">
            ${tags.map((t, i) => `<span class="comm-tag" style="background:${tagColors[i % tagColors.length]}22;color:${tagColors[i % tagColors.length]};">${escapeHtml(t.trim())}</span>`).join('')}
        </div>
        <!-- 帖子内容 -->
        <div class="post-detail-content-text">${escapeHtml(detail.content)}</div>
        <!-- 统计信息 -->
        <div class="post-detail-stats">
            <span>👁️ ${detail.viewCount || 0} 次浏览</span>
            <span>💬 ${detail.replyCount || 0} 条回复</span>
        </div>
        <!-- 回复区域 -->
        <div class="post-reply-section">
            <h4 class="post-reply-heading">💬 回复 (${detail.replies ? detail.replies.length : 0})</h4>
            <!-- 回复输入框 -->
            <div class="reply-input-box">
                <img src="${getAvatarUrl(userInfo?.username)}" alt="" width="34" height="34" style="border-radius:50%;background:#f1f5f9;">
                <div class="reply-composer-inner">
                    <textarea id="reply-input-${detail.id}" placeholder="${replyPlaceholder}" rows="2" ${replyInputDisabled ? 'disabled' : ''}></textarea>
                    <div class="reply-composer-actions">
                        ${replyInputDisabled ? '<button class="btn btn-outline btn-sm" onclick="showLoginPrompt()" style="padding:6px 14px;border-radius:8px;">请先登录</button>' : `<button class="btn btn-primary btn-sm" onclick="submitReply(${detail.id}, null)" style="padding:6px 16px;font-size:12.5px;border-radius:8px;">发送回复</button>`}
                    </div>
                </div>
            </div>
            <!-- 回复列表 -->
            <div id="replies-${detail.id}" class="reply-list">`;

    if (detail.replies && detail.replies.length > 0) {
        html += renderReplies(detail.replies, detail.id);
    } else {
        html += '<div style="text-align:center;padding:24px;color:#94a3b8;font-size:14px;">暂无回复，来抢沙发吧</div>';
    }

    html += '</div></div>';
    container.innerHTML = html;
}

function renderReplies(replies, postId, depth) {
    // ...existing code...
    if (depth === undefined) depth = 0;
    if (!replies || replies.length === 0) return '';
    let html = '';
    replies.forEach(reply => {
        const timeAgo = getTimeAgo(reply.createTime);
        const avatarUrl = getAvatarUrl(reply.username);
        const isOwner = userInfo && (userInfo.id === reply.userId || userInfo.userId === reply.userId);
        const replyUser = reply.username || '匿名';
        html += `
            <div class="reply-item ${depth > 0 ? 'is-nested' : ''}" id="reply-item-${reply.id}" style="${depth > 0 ? 'margin-left:' + Math.min(depth * 28, 56) + 'px;' : ''}">
                <img src="${avatarUrl}" alt="" width="26" height="26" style="border-radius:50%;background:#f1f5f9;">
                <div class="reply-body">
                    <div class="reply-header">
                        <span class="reply-username">${escapeHtml(replyUser)}</span>
                        <span class="reply-meta-right">
                            <span class="reply-time">${timeAgo}${isOwner ? ' <span class="reply-delete-btn" onclick="deleteReply(' + reply.id + ')">🗑️</span>' : ''}</span>
                            <button type="button" class="reply-action" data-reply-user="${escapeHtml(replyUser)}" onclick="showReplyInput(${reply.id}, ${postId}, this.dataset.replyUser)">回复</button>
                        </span>
                    </div>
                    <div class="reply-text">${escapeHtml(reply.content)}</div>
                </div>
            </div>`;
        if (reply.children && reply.children.length > 0) {
            html += renderReplies(reply.children, postId, depth + 1);
        }
    });
    return html;
}

function showReplyInput(parentId, postId, username) {
    // 登录检查
    if (!token || !userInfo) { showToast('请先登录再回复', 'error'); return; }

    const container = document.getElementById('replies-' + postId);
    if (!container) return;
    const existing = document.getElementById('inline-reply-' + parentId);
    if (existing) { existing.remove(); return; }
    const div = document.createElement('div');
    div.id = 'inline-reply-' + parentId;
    div.className = 'inline-reply-box';
    div.innerHTML = `
        <img src="${getAvatarUrl(userInfo?.username)}" alt="" width="28" height="28" style="border-radius:50%;background:#f1f5f9;">
        <div class="reply-composer-inner">
            <textarea id="inline-reply-text-${parentId}" placeholder="回复 @${escapeHtml(username)}..." rows="2"></textarea>
            <div class="reply-composer-actions" style="gap:8px;">
                <button type="button" class="btn btn-outline btn-sm" onclick="this.closest('.inline-reply-box').remove()" style="padding:5px 12px;font-size:12px;border-radius:8px;">取消</button>
                <button type="button" class="btn btn-primary btn-sm" onclick="submitReply(${postId}, ${parentId})" style="padding:5px 14px;font-size:12px;border-radius:8px;">发送回复</button>
            </div>
        </div>
    `;
    // 将回复框插入到被回复的那条回复元素后面
    const targetReply = document.getElementById('reply-item-' + parentId);
    if (targetReply) {
        targetReply.parentNode.insertBefore(div, targetReply.nextSibling);
    } else {
        container.appendChild(div);
    }
    const ta = document.getElementById('inline-reply-text-' + parentId);
    if (ta) ta.focus();
}

async function submitReply(postId, parentId) {
    // 登录检查
    if (!token || !userInfo) { showToast('请先登录再回复', 'error'); return; }

    let content = '';
    if (parentId) {
        const el = document.getElementById('inline-reply-text-' + parentId);
        if (!el) { showToast('回复框不存在或已关闭', 'error'); return; }
        content = el.value.trim();
    } else {
        const el = document.getElementById('reply-input-' + postId);
        if (!el) { showToast('回复框不存在', 'error'); return; }
        content = el.value.trim();
    }
    if (!content) { showToast('回复内容不能为空', 'error'); return; }
    try {
        const res = await fetch(API + '/api/community/reply', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ postId, content, parentId: parentId || null })
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('回复成功', 'success');
            loadPostDetailContent(postId);
        } else if (res.status === 401) {
            showToast('请先登录', 'error');
            logout();
        } else {
            showToast(data.msg || '回复失败', 'error');
        }
    } catch (err) {
        showToast('网络错误: ' + err.message, 'error');
    }
}

function showCreatePost() {
    document.getElementById('create-post-modal').classList.remove('hidden');
    document.getElementById('post-error').style.display = 'none';
}

function closeCreatePost() {
    document.getElementById('create-post-modal').classList.add('hidden');
}

async function submitPost() {
    const title = document.getElementById('post-title').value.trim();
    const content = document.getElementById('post-content').value.trim();
    const tags = document.getElementById('post-tags').value.trim();

    // 验证输入
    if (!title) { 
        document.getElementById('post-error').textContent = '❌ 标题不能为空'; 
        document.getElementById('post-error').style.display = 'block'; 
        return; 
    }
    if (title.length < 5) {
        document.getElementById('post-error').textContent = '❌ 标题至少需要5个字符';
        document.getElementById('post-error').style.display = 'block';
        return;
    }
    if (!content) { 
        document.getElementById('post-error').textContent = '❌ 内容不能为空'; 
        document.getElementById('post-error').style.display = 'block'; 
        return; 
    }
    if (content.length < 10) {
        document.getElementById('post-error').textContent = '❌ 内容至少需要10个字符';
        document.getElementById('post-error').style.display = 'block';
        return;
    }

    // 检查登录状态
    if (!token) {
        showToast('请先登录后再发帖', 'error');
        closeCreatePost();
        return;
    }

    try {
        const res = await fetch(API + '/api/community/post', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({ title, content, tags })
        });
        const data = await res.json();

        if (data.code === 200) {
            showToast('🎉 帖子发布成功！', 'success');
            closeCreatePost();
            document.getElementById('post-title').value = '';
            document.getElementById('post-content').value = '';
            document.getElementById('post-tags').value = '';
            document.getElementById('post-error').style.display = 'none';
            loadCommunityPosts();
            loadCommunityTags();
        } else if (res.status === 401) {
            showToast('登录已过期，请重新登录', 'error');
            logout();
        } else {
            document.getElementById('post-error').textContent = '❌ ' + (data.msg || '发布失败，请稍后重试');
            document.getElementById('post-error').style.display = 'block';
        }
    } catch (err) {
        console.error('发帖错误:', err);
        document.getElementById('post-error').textContent = '❌ 网络错误，请检查网络连接后重试';
        document.getElementById('post-error').style.display = 'block';
    }
}

async function deletePost(postId) {
    if (!confirm('确定要删除此帖子吗？')) return;
    try {
        const res = await fetch(API + '/api/community/post/' + postId, { method: 'DELETE', headers: authHeaders() });
        const data = await res.json();
        if (data.code === 200) {
            showToast('删除成功', 'success');
            closePostDetail();
            loadCommunityPosts();
        } else {
            showToast(data.msg || '删除失败', 'error');
        }
    } catch (err) {
        showToast('网络错误: ' + err.message, 'error');
    }
}

async function deleteReply(replyId) {
    if (!confirm('确定要删除此回复吗？')) return;
    try {
        const res = await fetch(API + '/api/community/reply/' + replyId, { method: 'DELETE', headers: authHeaders() });
        const data = await res.json();
        if (data.code === 200) {
            showToast('删除成功', 'success');
        } else {
            showToast(data.msg || '删除失败', 'error');
        }
    } catch (err) {
        showToast('网络错误: ' + err.message, 'error');
    }
}

// ==================== Admin Question Management ====================

async function loadAdminQuestions() {
    const tbody = document.getElementById('admin-question-tbody');
    tbody.innerHTML = '<tr><td colspan="8" style="text-align:center;color:#94a3b8;">加载中...</td></tr>';
    try {
        const res = await fetch(API + '/api/question/list?page=1&size=200', {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data && data.data.records) {
            const records = data.data.records;
            if (records.length === 0) {
                tbody.innerHTML = '<tr><td colspan="8" style="text-align:center;color:#94a3b8;">暂无题目</td></tr>';
                return;
            }
            var tbody2 = tbody;
            tbody2.innerHTML = records.map(function(q) {
                var diffCls = 'easy';
                var diffLabel = '简单';
                if (q.difficulty === 'MEDIUM') { diffLabel = '中等'; diffCls = 'medium'; }
                else if (q.difficulty === 'HARD') { diffLabel = '困难'; diffCls = 'hard'; }
                var typeLabel = '补全代码';
                if (q.problemType === 'OUTPUT_PREDICTION') typeLabel = '输出预测';
                else if (q.problemType === 'DEBUG') typeLabel = '调试找错';
                else if (q.problemType === 'FILL_BLANK') typeLabel = '填空题';
                var passRate = '-';
                if (q.submitCount > 0) {
                    passRate = (q.acceptCount / q.submitCount * 100).toFixed(1) + '%';
                }
                return '<tr>' +
                    '<td>' + q.id + '</td>' +
                    '<td style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">' + escapeHtml(q.title) + '</td>' +
                    '<td><span class="diff-badge ' + diffCls + '">' + diffLabel + '</span></td>' +
                    '<td>' + (q.category || '-') + '</td>' +
                    '<td>' + typeLabel + '</td>' +
                    '<td>' + (q.language || '-') + '</td>' +
                    '<td>' + passRate + '</td>' +
                    '<td style="white-space:nowrap;">' +
                        '<button class="btn btn-sm btn-outline" onclick="editAdminQuestion(' + q.id + ')" style="padding:4px 8px;font-size:11px;margin-right:4px;">✏️</button>' +
                        '<button class="btn btn-sm btn-danger" onclick="deleteAdminQuestion(' + q.id + ')" style="padding:4px 8px;font-size:11px;">🗑️</button>' +
                    '</td>' +
                '</tr>';
            });
        }
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="8" style="text-align:center;color:var(--danger);">加载失败: ' + err.message + '</td></tr>';
    }
}

function showAddQuestionForm() {
    document.getElementById('admin-question-modal-title').textContent = '➕ 添加新题目';
    document.getElementById('aq-form-id').value = '';
    document.getElementById('aq-form-title').value = '';
    document.getElementById('aq-form-description').value = '';
    document.getElementById('aq-form-difficulty').value = 'EASY';
    document.getElementById('aq-form-difficulty-cn').value = '简单';
    document.getElementById('aq-form-category').value = '';
    document.getElementById('aq-form-tags').value = '';
    document.getElementById('aq-form-language').value = 'java';
    document.getElementById('aq-form-problem-type').value = 'CODE_COMPLETION';
    document.getElementById('aq-form-knowledge-ids').value = '';
    document.getElementById('aq-form-template-code').value = '';
    document.getElementById('aq-form-answer-code').value = '';
    document.getElementById('aq-form-test-cases').value = '';
    document.getElementById('aq-form-hints').value = '';
    document.getElementById('aq-form-explanation').value = '';
    document.getElementById('aq-form-error').style.display = 'none';
    document.getElementById('admin-question-modal').classList.remove('hidden');
}

async function editAdminQuestion(questionId) {
    try {
        const res = await fetch(API + '/api/question/' + questionId, {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await res.json();
        if (data.code === 200 && data.data) {
            var q = data.data;
            document.getElementById('admin-question-modal-title').textContent = '✏️ 编辑题目 #' + q.id + ' - ' + q.title;
            document.getElementById('aq-form-id').value = q.id;
            document.getElementById('aq-form-title').value = q.title || '';
            document.getElementById('aq-form-description').value = q.description || '';
            document.getElementById('aq-form-difficulty').value = q.difficulty || 'EASY';
            document.getElementById('aq-form-difficulty-cn').value = q.difficultyCn || '简单';
            document.getElementById('aq-form-category').value = q.category || '';
            document.getElementById('aq-form-tags').value = q.tags || '';
            document.getElementById('aq-form-language').value = q.language || 'java';
            document.getElementById('aq-form-problem-type').value = q.problemType || 'CODE_COMPLETION';
            document.getElementById('aq-form-knowledge-ids').value = q.knowledgeIds || '';
            document.getElementById('aq-form-template-code').value = q.templateCode || '';
            document.getElementById('aq-form-answer-code').value = q.answerCode || '';
            document.getElementById('aq-form-test-cases').value = q.testCases || '';
            document.getElementById('aq-form-hints').value = q.hints || '';
            document.getElementById('aq-form-explanation').value = q.explanation || '';
            document.getElementById('aq-form-error').style.display = 'none';
            document.getElementById('admin-question-modal').classList.remove('hidden');
        } else {
            showToast('获取题目详情失败', 'error');
        }
    } catch (err) {
        showToast('网络错误: ' + err.message, 'error');
    }
}

function closeAdminQuestionForm() {
    document.getElementById('admin-question-modal').classList.add('hidden');
}

async function submitAdminQuestionForm() {
    var id = document.getElementById('aq-form-id').value;
    var title = document.getElementById('aq-form-title').value.trim();
    if (!title) {
        document.getElementById('aq-form-error').textContent = '❌ 题目标题不能为空';
        document.getElementById('aq-form-error').style.display = 'block';
        return;
    }

    var body = {
        title: title,
        description: document.getElementById('aq-form-description').value.trim(),
        difficulty: document.getElementById('aq-form-difficulty').value,
        difficultyCn: document.getElementById('aq-form-difficulty-cn').value,
        category: document.getElementById('aq-form-category').value.trim(),
        tags: document.getElementById('aq-form-tags').value.trim(),
        language: document.getElementById('aq-form-language').value,
        problemType: document.getElementById('aq-form-problem-type').value,
        knowledgeIds: document.getElementById('aq-form-knowledge-ids').value.trim(),
        templateCode: document.getElementById('aq-form-template-code').value,
        answerCode: document.getElementById('aq-form-answer-code').value,
        testCases: document.getElementById('aq-form-test-cases').value.trim(),
        hints: document.getElementById('aq-form-hints').value.trim(),
        explanation: document.getElementById('aq-form-explanation').value.trim()
    };

    try {
        var method = id ? 'PUT' : 'POST';
        var url = id ? (API + '/api/question/admin/update') : (API + '/api/question/admin/add');

        const res = await fetch(url, {
            method: method,
            headers: authHeaders(),
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast(id ? '✅ 题目已更新' : '✅ 题目已添加', 'success');
            closeAdminQuestionForm();
            loadAdminQuestions();
        } else {
            document.getElementById('aq-form-error').textContent = '❌ ' + (data.msg || '操作失败');
            document.getElementById('aq-form-error').style.display = 'block';
        }
    } catch (err) {
        document.getElementById('aq-form-error').textContent = '❌ 网络错误: ' + err.message;
        document.getElementById('aq-form-error').style.display = 'block';
    }
}

async function deleteAdminQuestion(questionId) {
    if (!confirm('确定要删除题目 #' + questionId + ' 吗？')) return;
    try {
        const res = await fetch(API + '/api/question/admin/delete/' + questionId, {
            method: 'DELETE',
            headers: authHeaders()
        });
        const data = await res.json();
        if (data.code === 200) {
            showToast('✅ 题目已删除', 'success');
            loadAdminQuestions();
        } else {
            showToast('❌ ' + (data.msg || '删除失败'), 'error');
        }
    } catch (err) {
        showToast('❌ 网络错误: ' + err.message, 'error');
    }
}

// ==================== Learning Progress ====================


// ==================== Zhima Floating Agent (Trae-style) ====================
let zhimaAgentInitialized = false;
let zhimaAgentSessionId = 'agent_' + Date.now() + '_' + Math.random().toString(36).slice(2, 6);

function makeElementDraggable(handleEl, targetEl, storageKey, onClick) {
    if (!handleEl || !targetEl) return;
    let startX = 0, startY = 0, origLeft = 0, origTop = 0, dragging = false, moved = false;

    const restorePos = () => {
        try {
            const raw = localStorage.getItem(storageKey);
            if (!raw) return;
            const pos = JSON.parse(raw);
            if (isFinite(pos.left) && isFinite(pos.top)) {
                const maxL = Math.max(8, window.innerWidth - targetEl.offsetWidth - 8);
                const maxT = Math.max(8, window.innerHeight - targetEl.offsetHeight - 8);
                targetEl.style.left = Math.min(Math.max(8, pos.left), maxL) + 'px';
                targetEl.style.top = Math.min(Math.max(8, pos.top), maxT) + 'px';
                targetEl.style.right = 'auto';
                targetEl.style.bottom = 'auto';
            }
        } catch (e) {}
    };
    restorePos();

    handleEl.addEventListener('pointerdown', (e) => {
        if (e.target.closest('button')) return;
        dragging = true;
        moved = false;
        const rect = targetEl.getBoundingClientRect();
        startX = e.clientX;
        startY = e.clientY;
        origLeft = rect.left;
        origTop = rect.top;
        targetEl.style.left = origLeft + 'px';
        targetEl.style.top = origTop + 'px';
        targetEl.style.right = 'auto';
        targetEl.style.bottom = 'auto';
        if (handleEl.setPointerCapture) handleEl.setPointerCapture(e.pointerId);
    });

    handleEl.addEventListener('pointermove', (e) => {
        if (!dragging) return;
        const dx = e.clientX - startX;
        const dy = e.clientY - startY;
        if (Math.hypot(dx, dy) >= 5) moved = true;
        if (!moved) return;
        const maxL = Math.max(8, window.innerWidth - targetEl.offsetWidth - 8);
        const maxT = Math.max(8, window.innerHeight - targetEl.offsetHeight - 8);
        const nextLeft = Math.min(Math.max(8, origLeft + dx), maxL);
        const nextTop = Math.min(Math.max(8, origTop + dy), maxT);
        targetEl.style.left = nextLeft + 'px';
        targetEl.style.top = nextTop + 'px';
    });

    const endDrag = () => {
        if (!dragging) return;
        dragging = false;
        if (moved) {
            try {
                localStorage.setItem(storageKey, JSON.stringify({
                    left: parseFloat(targetEl.style.left),
                    top: parseFloat(targetEl.style.top)
                }));
            } catch (e) {}
        } else if (typeof onClick === 'function') {
            onClick();
        }
    };
    handleEl.addEventListener('pointerup', endDrag);
    handleEl.addEventListener('pointercancel', endDrag);
}

function initZhimaAgent() {
    if (zhimaAgentInitialized) {
        updateZhimaAgentContext();
        return;
    }
    zhimaAgentInitialized = true;
    const fab = document.getElementById('zhima-agent-fab');
    const panel = document.getElementById('zhima-agent-panel');
    const header = document.getElementById('zhima-agent-header');

    makeElementDraggable(fab, fab, 'zhima_agent_fab_pos', () => toggleZhimaAgent());
    makeElementDraggable(header, panel, 'zhima_agent_panel_pos');

    clearZhimaAgentMessages();
    updateZhimaAgentContext();
}

function toggleZhimaAgent(forceState) {
    const panel = document.getElementById('zhima-agent-panel');
    if (!panel) return;
    const shouldOpen = typeof forceState === 'boolean' ? forceState : panel.classList.contains('hidden');
    panel.classList.toggle('hidden', !shouldOpen);
    if (shouldOpen) {
        updateZhimaAgentContext();
        const input = document.getElementById('zhima-agent-input');
        if (input) setTimeout(() => input.focus(), 50);
    }
}

function resetZhimaAgentPosition() {
    localStorage.removeItem('zhima_agent_fab_pos');
    localStorage.removeItem('zhima_agent_panel_pos');
    const fab = document.getElementById('zhima-agent-fab');
    const panel = document.getElementById('zhima-agent-panel');
    if (fab) {
        fab.style.left = ''; fab.style.top = '';
        fab.style.right = '28px'; fab.style.bottom = '28px';
    }
    if (panel) {
        panel.style.left = ''; panel.style.top = '';
        panel.style.right = '28px'; panel.style.bottom = '84px';
    }
    showToast('📌 已复位智码 Agent 位置', 'success');
}

function getZhimaActiveContext() {
    const activeTab = document.querySelector('.tab-content.active')?.id || 'chat-tab';
    const tabLabels = {
        'chat-tab': 'AI 对话',
        'sandbox-tab': '代码沙箱',
        'history-tab': '会话记录',
        'question-tab': '编程题库',
        'submission-tab': '提交记录',
        'favorite-tab': '错题本/收藏',
        'progress-tab': '学习进度',
        'knowledge-tab': '知识图谱',
        'learning-path-tab': '学习路径',
        'community-tab': '交流社区',
        'admin-question-tab': '题库管理'
    };
    const modalOpen = !document.getElementById('question-detail-modal')?.classList.contains('hidden');
    if (modalOpen) {
        const qTitle = document.getElementById('detail-title')?.textContent || '做题中';
        const qLang = document.getElementById('detail-language')?.value || 'java';
        return { label: '做题 · ' + qTitle + ' (' + qLang + ')', code: getDetailEditorValue(), lang: qLang };
    }
    if (activeTab === 'sandbox-tab') {
        const lang = document.getElementById('code-language')?.value || 'python';
        return { label: '代码沙箱 · ' + lang, code: codeEditor ? codeEditor.getValue() : '', lang };
    }
    return { label: tabLabels[activeTab] || '工作台', code: '', lang: '' };
}

function updateZhimaAgentContext() {
    const el = document.getElementById('zhima-agent-context');
    if (!el) return;
    const ctx = getZhimaActiveContext();
    el.textContent = '📍 ' + ctx.label;
}

function clearZhimaAgentMessages() {
    const box = document.getElementById('zhima-agent-messages');
    if (!box) return;
    zhimaAgentSessionId = 'agent_' + Date.now() + '_' + Math.random().toString(36).slice(2, 6);
    box.innerHTML =
        '<div class="zhima-msg assistant">你好！我是你的随行 **智码 Agent** ✨\n' +
        '• 按住右下角悬浮球或顶部标题栏即可自由拖动\n' +
        '• 我能感知你当前所在的页面/代码上下文，随时点上方快捷指令或直接提问～</div>';
}

function appendZhimaMessage(role, text) {
    const box = document.getElementById('zhima-agent-messages');
    if (!box) return null;
    const div = document.createElement('div');
    div.className = 'zhima-msg ' + role;
    if (role === 'assistant') {
        div.innerHTML = renderChatMarkdown(text);
    } else {
        div.textContent = text;
    }
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
    return div;
}

function zhimaQuickAction(type) {
    const ctx = getZhimaActiveContext();
    if (type === 'shortcuts') {
        appendZhimaMessage('user', '查看编辑器快捷补全说明');
        appendZhimaMessage('assistant',
            '⌨️ 代码编辑器快捷补全（输入关键字后按 Tab 展开）：\n' +
            '• Java：sout → System.out.println() | psvm → main 方法 | fori → for 循环 | ifn → 判空 | list / map\n' +
            '• Python：pr / sout → print() | fori → for range | def → 函数 | main\n' +
            '• JS/TS：clg / sout → console.log() | fori | fn\n' +
            '• C/C++/Go/Rust：pf / cout / fp / pl 或统一输入 sout + Tab'
        );
        return;
    }
    if (type === 'explain') {
        if (!ctx.code || !ctx.code.trim()) {
            appendZhimaMessage('assistant', '📌 当前页面没有检测到代码编辑器内容，请先切换到「代码沙箱」或打开一道「编程题库」题目后再试～');
            return;
        }
        sendZhimaAgentMessage('请帮我逐行解释这段 ' + ctx.lang + ' 代码的逻辑：\n```' + ctx.lang + '\n' + ctx.code.slice(0, 1500) + '\n```', '✨ 解释当前代码（' + ctx.label + '）');
        return;
    }
    if (type === 'debug') {
        if (ctx.code && ctx.code.trim()) {
            sendZhimaAgentMessage('请帮我检查这段 ' + ctx.lang + ' 代码可能存在的边界条件或错误：\n```' + ctx.lang + '\n' + ctx.code.slice(0, 1500) + '\n```', '🐛 帮我排查当前代码');
        } else {
            sendZhimaAgentMessage('我在学习编程过程中遇到报错，如何系统性地定位和排查？', '🐛 排查思路');
        }
        return;
    }
    if (type === 'next') {
        sendZhimaAgentMessage('结合我当前的学习阶段（' + ctx.label + '），推荐接下来应该重点练习哪些知识点？', '🗺️ 推荐下一步学习');
    }
}

async function sendZhimaAgentMessage(overridePrompt, displayLabel) {
    const input = document.getElementById('zhima-agent-input');
    const sendBtn = document.getElementById('zhima-agent-send');
    const promptText = overridePrompt || (input ? input.value.trim() : '');
    if (!promptText) return;

    if (!overridePrompt && input) input.value = '';
    appendZhimaMessage('user', displayLabel || promptText);

    const assistantDiv = appendZhimaMessage('assistant', '思考中...');
    if (sendBtn) sendBtn.disabled = true;

    try {
        const res = await fetch(API + '/api/chat/send/stream', {
            method: 'POST',
            headers: authHeaders(),
            body: JSON.stringify({
                userId: userInfo ? String(userInfo.userId) : '1',
                sessionId: zhimaAgentSessionId,
                message: promptText
            })
        });
        if (!res.ok) throw new Error('HTTP ' + res.status);

        const fullText = await readChatSseStream(res, (rawMarkdown) => {
            assistantDiv.innerHTML = renderChatMarkdown(rawMarkdown);
            const box = document.getElementById('zhima-agent-messages');
            if (box) box.scrollTop = box.scrollHeight;
        });
        if (!fullText) {
            assistantDiv.innerHTML = renderChatMarkdown('⚠️ AI 服务暂时不可用，请检查后端服务与 API 配置。你仍可使用上方「⌨️ 快捷补全」或直接拖动本窗口随行辅助。');
        }
    } catch (err) {
        assistantDiv.textContent = '⚠️ 暂无法连接 AI 服务（' + err.message + '），其余平台功能不受影响。';
    } finally {
        if (sendBtn) sendBtn.disabled = false;
    }
}


// ==================== Personal Center (个人中心) ====================
const ROLE_LABELS_CN = { 'STUDENT': '学生', 'TEACHER': '教师', 'ADMIN': '管理员' };

async function openProfileModal() {
    const modal = document.getElementById('profile-modal');
    if (!modal) return;
    const errEl = document.getElementById('profile-error');
    if (errEl) { errEl.style.display = 'none'; errEl.textContent = ''; }

    const renderProfileInfo = (info) => {
        const uname = info?.username || 'user';
        document.getElementById('profile-avatar-initial').textContent = uname.charAt(0).toUpperCase();
        document.getElementById('profile-username').textContent = uname;
        document.getElementById('profile-role-badge').textContent = ROLE_LABELS_CN[info?.role] || info?.role || '用户';
        document.getElementById('profile-email-display').textContent = info?.email ? ('📧 ' + info.email) : '未设置邮箱';
        document.getElementById('profile-email-input').value = info?.email || '';
    };
    renderProfileInfo(userInfo);
    modal.classList.remove('hidden');

    try {
        const [meRes, statsRes] = await Promise.all([
            fetch(API + '/api/user/me', { headers: { 'Authorization': 'Bearer ' + token } }),
            fetch(API + '/api/progress/stats', { headers: { 'Authorization': 'Bearer ' + token } })
        ]);
        if (meRes.ok) {
            const meData = await meRes.json();
            if (meData.code === 200 && meData.data) {
                userInfo = { ...userInfo, ...meData.data };
                localStorage.setItem('userInfo', JSON.stringify(userInfo));
                renderProfileInfo(userInfo);
            }
        }
        if (statsRes.ok) {
            const stData = await statsRes.json();
            if (stData.code === 200 && stData.data) {
                document.getElementById('profile-stat-total').textContent = stData.data.totalQuestions || 0;
                document.getElementById('profile-stat-pass').textContent = stData.data.totalCorrect || 0;
                document.getElementById('profile-stat-mastery').textContent = (stData.data.overallMastery || 0) + '%';
            }
        }
    } catch (e) {
        // 回退使用本地 userInfo
    }
}

function closeProfileModal() {
    document.getElementById('profile-modal')?.classList.add('hidden');
}

async function submitProfileUpdate() {
    const email = document.getElementById('profile-email-input').value.trim();
    const errEl = document.getElementById('profile-error');
    const saveBtn = document.getElementById('profile-save-btn');

    errEl.style.display = 'none';
    if (saveBtn) saveBtn.disabled = true;
    try {
        const res = await fetch(API + '/api/user/me', {
            method: 'PUT',
            headers: authHeaders(),
            body: JSON.stringify({ email })
        });
        const data = await res.json();
        if (res.ok && data.code === 200 && data.data) {
            userInfo = { ...userInfo, ...data.data };
            localStorage.setItem('userInfo', JSON.stringify(userInfo));
            document.getElementById('profile-email-display').textContent = data.data.email ? ('📧 ' + data.data.email) : '未设置邮箱';
            showToast('✅ 个人资料已更新', 'success');
        } else {
            errEl.textContent = data.msg || '更新失败';
            errEl.style.display = 'block';
        }
    } catch (err) {
        errEl.textContent = '网络错误: ' + err.message;
        errEl.style.display = 'block';
    } finally {
        if (saveBtn) saveBtn.disabled = false;
    }
}


// ==================== Theme Toggle (Light / Dark) ====================
function applyTheme(theme) {
    const isDark = theme === 'dark';
    document.body.classList.toggle('dark-theme', isDark);
    const moon = document.getElementById('theme-icon-moon');
    const sun = document.getElementById('theme-icon-sun');
    if (moon) moon.classList.toggle('hidden', isDark);
    if (sun) sun.classList.toggle('hidden', !isDark);
}

function toggleTheme() {
    const root = document.documentElement;
    root.classList.add('theme-switching');
    const nextTheme = document.body.classList.contains('dark-theme') ? 'light' : 'dark';
    applyTheme(nextTheme);
    try { localStorage.setItem('zhima_theme', nextTheme); } catch (e) {}
    void document.body.offsetHeight;
    requestAnimationFrame(() => root.classList.remove('theme-switching'));
}

(function initTheme() {
    try {
        const saved = localStorage.getItem('zhima_theme');
        if (saved === 'dark') applyTheme('dark');
    } catch (e) {}
})();
