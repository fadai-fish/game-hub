/*
 * 详情页脚本：按 URL 中的 id 加载游戏详情，非法 id 与 404 均展示提示
 */
(function () {
    'use strict';

    const statusEl = document.getElementById('status');
    const gameEl = document.getElementById('game');

    function showStatus(message) {
        statusEl.textContent = message;
        statusEl.hidden = !message;
    }

    function render(game) {
        gameEl.replaceChildren(
            el('h1', { text: game.name }),
            el('div', { className: 'meta' }, [
                el('span', { text: game.platform }),
                el('span', { text: '★ ' + game.rating + '（' + game.ratingCount + ' 人评分）' })
            ]),
            el('div', { className: 'tags' }, game.tags.map(function (tag) {
                return el('span', { className: 'tag', text: tag.name });
            })),
            el('div', {
                className: 'price',
                text: game.price > 0 ? '¥' + Number(game.price).toFixed(2) : '免费'
            }),
            el('p', { className: 'description', text: game.description }),
            el('a', { href: 'index.html', text: '← 返回游戏库' })
        );
        gameEl.hidden = false;
    }

    const id = new URLSearchParams(window.location.search).get('id');
    renderAuthArea();
    if (!id || !/^\d+$/.test(id)) {
        showStatus('缺少有效的游戏 ID');
        return;
    }
    api('/api/games/' + id)
        .then(render)
        .catch(function (e) {
            showStatus(e.message);
        });
})();
