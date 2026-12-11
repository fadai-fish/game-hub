/*
 * 首页脚本：游戏列表加载、筛选、排序、分页与登录状态区
 */
(function () {
    'use strict';

    const state = { page: 1, size: 12, totalPages: 1, total: 0 };
    const gamesEl = document.getElementById('games');
    const statusEl = document.getElementById('status');
    const pageInfoEl = document.getElementById('page-info');

    function showStatus(message) {
        statusEl.textContent = message;
        statusEl.hidden = !message;
    }

    async function loadTags() {
        try {
            const tags = await api('/api/tags');
            const select = document.getElementById('tag');
            tags.forEach(function (tag) {
                select.appendChild(el('option', { value: String(tag.id), text: tag.name }));
            });
        } catch (e) {
            showStatus('标签加载失败：' + e.message);
        }
    }

    function queryString() {
        const params = new URLSearchParams();
        const q = document.getElementById('q').value.trim();
        const tagId = document.getElementById('tag').value;
        const platform = document.getElementById('platform').value;
        const minPrice = document.getElementById('minPrice').value;
        const maxPrice = document.getElementById('maxPrice').value;
        const sort = document.getElementById('sort').value;
        if (q) {
            params.set('q', q);
        }
        if (tagId) {
            params.set('tagId', tagId);
        }
        if (platform) {
            params.set('platform', platform);
        }
        if (minPrice !== '') {
            params.set('minPrice', minPrice);
        }
        if (maxPrice !== '') {
            params.set('maxPrice', maxPrice);
        }
        if (sort) {
            params.set('sort', sort);
        }
        params.set('page', String(state.page));
        params.set('size', String(state.size));
        return params.toString();
    }

    function renderCard(game) {
        const tags = el('div', { className: 'tags' }, game.tags.map(function (tag) {
            return el('span', { className: 'tag', text: tag.name });
        }));
        return el('a', {
            className: 'card',
            href: 'detail.html?id=' + encodeURIComponent(game.id)
        }, [
            el('h3', { text: game.name }),
            el('div', { className: 'meta' }, [
                el('span', { text: game.platform }),
                el('span', { text: '★ ' + game.rating + '（' + game.ratingCount + ' 人评分）' })
            ]),
            el('div', { className: 'meta' }, [
                el('span', { text: game.price > 0 ? '¥' + Number(game.price).toFixed(2) : '免费' }),
                el('span', { text: '收藏 ' + game.favoriteCount })
            ]),
            tags
        ]);
    }

    async function loadGames() {
        showStatus('');
        try {
            const data = await api('/api/games?' + queryString());
            gamesEl.replaceChildren();
            if (data.items.length === 0) {
                showStatus('没有符合条件的游戏');
            }
            data.items.forEach(function (game) {
                gamesEl.appendChild(renderCard(game));
            });
            state.totalPages = data.totalPages;
            state.total = data.total;
            pageInfoEl.textContent = '第 ' + data.page + ' / ' + Math.max(data.totalPages, 1)
                + ' 页，共 ' + data.total + ' 款游戏';
            document.getElementById('prev').disabled = data.page <= 1;
            document.getElementById('next').disabled = data.page >= data.totalPages;
        } catch (e) {
            showStatus(e.message);
        }
    }

    document.getElementById('apply').addEventListener('click', function () {
        state.page = 1;
        loadGames();
    });
    document.getElementById('q').addEventListener('keydown', function (event) {
        if (event.key === 'Enter') {
            state.page = 1;
            loadGames();
        }
    });
    document.getElementById('prev').addEventListener('click', function () {
        if (state.page > 1) {
            state.page -= 1;
            loadGames();
        }
    });
    document.getElementById('next').addEventListener('click', function () {
        if (state.page < state.totalPages) {
            state.page += 1;
            loadGames();
        }
    });

    renderAuthArea();
    loadTags();
    loadGames();
})();
