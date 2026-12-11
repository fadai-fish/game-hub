/*
 * 前端公共脚本：令牌管理 + API 封装 + 通用 DOM 工具
 * - Access Token 存 sessionStorage（关闭标签页即清除），请求通过 Authorization 头携带，不放入 URL
 * - 401 时清除本地令牌并跳转登录页（登录/注册接口除外）
 * - 页面输出统一用 textContent，避免把服务端数据当 HTML 解析
 */
(function () {
    'use strict';

    const TOKEN_KEY = 'gamehub.token';
    const USER_KEY = 'gamehub.user';

    window.Auth = {
        getToken: function () {
            return sessionStorage.getItem(TOKEN_KEY);
        },
        getUser: function () {
            try {
                return JSON.parse(sessionStorage.getItem(USER_KEY));
            } catch (e) {
                return null;
            }
        },
        save: function (payload) {
            sessionStorage.setItem(TOKEN_KEY, payload.accessToken);
            sessionStorage.setItem(USER_KEY, JSON.stringify(payload.user));
        },
        clear: function () {
            sessionStorage.removeItem(TOKEN_KEY);
            sessionStorage.removeItem(USER_KEY);
        }
    };

    /**
     * 调用后端接口：自动附加令牌、解析统一响应 R，非 0 业务码时抛出带服务端消息的异常。
     */
    window.api = async function (path, options) {
        const opts = Object.assign({}, options || {});
        const headers = Object.assign({ Accept: 'application/json' }, opts.headers || {});
        if (opts.body) {
            headers['Content-Type'] = 'application/json';
        }
        const token = Auth.getToken();
        if (token) {
            headers['Authorization'] = 'Bearer ' + token;
        }
        const response = await fetch(path, Object.assign({}, opts, { headers: headers }));

        let payload = null;
        try {
            payload = await response.json();
        } catch (e) {
            payload = null;
        }

        if (response.status === 401 && token && path.indexOf('/api/auth/') !== 0) {
            Auth.clear();
            window.location.href = 'login.html';
            throw new Error('登录已过期，请重新登录');
        }
        if (!response.ok || !payload || payload.code !== 0) {
            throw new Error((payload && payload.message) || '请求失败，请稍后再试');
        }
        return payload.data;
    };

    /**
     * 创建元素：属性逐项设置，文本子节点自动转义。
     */
    window.el = function (tag, props, children) {
        const node = document.createElement(tag);
        Object.keys(props || {}).forEach(function (key) {
            if (key === 'text') {
                node.textContent = props[key];
            } else if (key === 'className') {
                node.className = props[key];
            } else {
                node.setAttribute(key, props[key]);
            }
        });
        (children || []).forEach(function (child) {
            node.appendChild(child);
        });
        return node;
    };
    /**
     * 顶部登录状态区：已登录显示用户名与退出按钮，否则显示登录入口。
     */
    window.renderAuthArea = function () {
        const area = document.getElementById('auth-area');
        if (!area) {
            return;
        }
        area.replaceChildren();
        const user = Auth.getToken() ? Auth.getUser() : null;
        if (user) {
            const name = el('span', { className: 'user-name', text: user.username });
            const logout = el('button', { text: '退出登录' });
            logout.addEventListener('click', async function () {
                try {
                    await api('/api/auth/logout', { method: 'POST' });
                } catch (e) {
                    /* 令牌已失效等情况直接清除本地状态即可 */
                }
                Auth.clear();
                renderAuthArea();
            });
            area.append(name, logout);
        } else {
            area.append(el('a', { href: 'login.html', text: '登录 / 注册' }));
        }
    };
})();
