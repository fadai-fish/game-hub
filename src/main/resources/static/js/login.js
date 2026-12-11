/*
 * 登录页脚本：登录 / 注册切换与提交；成功后保存令牌并跳转首页
 */
(function () {
    'use strict';

    const form = document.getElementById('auth-form');
    const title = document.getElementById('title');
    const submit = document.getElementById('submit');
    const tabLogin = document.getElementById('tab-login');
    const tabRegister = document.getElementById('tab-register');
    const statusEl = document.getElementById('status');
    const passwordEl = document.getElementById('password');
    let mode = 'login';

    function showStatus(message) {
        statusEl.textContent = message;
        statusEl.hidden = !message;
    }

    function setMode(next) {
        mode = next;
        const isLogin = mode === 'login';
        title.textContent = isLogin ? '登录' : '注册';
        submit.textContent = isLogin ? '登录' : '注册';
        tabLogin.classList.toggle('active', isLogin);
        tabRegister.classList.toggle('active', !isLogin);
        passwordEl.autocomplete = isLogin ? 'current-password' : 'new-password';
        showStatus('');
    }

    tabLogin.addEventListener('click', function () {
        setMode('login');
    });
    tabRegister.addEventListener('click', function () {
        setMode('register');
    });

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        const username = document.getElementById('username').value.trim();
        const password = passwordEl.value;
        if (mode === 'register' && (password.length < 8 || password.length > 64)) {
            showStatus('密码长度需为 8-64 个字符');
            return;
        }
        submit.disabled = true;
        try {
            const path = mode === 'login' ? '/api/auth/login' : '/api/auth/register';
            const data = await api(path, {
                method: 'POST',
                body: JSON.stringify({ username: username, password: password })
            });
            Auth.save(data);
            window.location.href = 'index.html';
        } catch (e) {
            showStatus(e.message);
        } finally {
            submit.disabled = false;
        }
    });

    if (Auth.getToken() && Auth.getUser()) {
        showStatus('已登录为 ' + Auth.getUser().username + '，返回首页即可继续浏览');
    }
})();
