/*
 * 目录服务 CatalogService
 * 职责：游戏列表（名称搜索、标签/平台/价格筛选、排序白名单、分页）、
 * 游戏详情与标签列表；用两次批量查询补齐标签，避免按游戏逐条查询。
 */
package com.gamehub.catalog.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gamehub.catalog.dto.GameCardVO;
import com.gamehub.catalog.dto.GameDetailVO;
import com.gamehub.catalog.dto.PageResult;
import com.gamehub.catalog.dto.TagVO;
import com.gamehub.catalog.entity.Game;
import com.gamehub.catalog.entity.GameTag;
import com.gamehub.catalog.entity.Tag;
import com.gamehub.catalog.mapper.GameMapper;
import com.gamehub.catalog.mapper.GameTagMapper;
import com.gamehub.catalog.mapper.TagMapper;
import com.gamehub.common.exception.BusinessException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {

    private final GameMapper gameMapper;
    private final TagMapper tagMapper;
    private final GameTagMapper gameTagMapper;

    public CatalogService(GameMapper gameMapper, TagMapper tagMapper, GameTagMapper gameTagMapper) {
        this.gameMapper = gameMapper;
        this.tagMapper = tagMapper;
        this.gameTagMapper = gameTagMapper;
    }

    public PageResult<GameCardVO> search(String keyword, Long tagId, String platform,
                                         BigDecimal minPrice, BigDecimal maxPrice,
                                         String sort, int page, int size) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BusinessException(40003, "最低价格不能高于最高价格", HttpStatus.BAD_REQUEST);
        }

        QueryWrapper<Game> wrapper = buildFilter(keyword, tagId, platform, minPrice, maxPrice);
        SortOption.from(sort).apply(wrapper);

        Page<Game> paged = gameMapper.selectPage(Page.of(page, size), wrapper);
        Map<Long, List<TagVO>> tags = loadTags(paged.getRecords().stream().map(Game::getId).toList());

        List<GameCardVO> items = paged.getRecords().stream()
                .map(game -> new GameCardVO(
                        game.getId(), game.getName(), game.getPlatform(), game.getPrice(),
                        averageRating(game), game.getRatingCount(), game.getFavoriteCount(),
                        tags.getOrDefault(game.getId(), List.of())))
                .toList();

        int totalPages = (int) ((paged.getTotal() + size - 1) / size);
        return new PageResult<>(items, paged.getTotal(), page, size, totalPages);
    }

    public GameDetailVO detail(long id) {
        Game game = gameMapper.selectById(id);
        if (game == null) {
            throw new BusinessException(40401, "游戏不存在", HttpStatus.NOT_FOUND);
        }
        List<TagVO> tags = loadTags(List.of(id)).getOrDefault(id, List.of());
        return new GameDetailVO(
                game.getId(), game.getName(), game.getDescription(), game.getPlatform(), game.getPrice(),
                averageRating(game), game.getRatingCount(), game.getFavoriteCount(), tags);
    }

    public List<TagVO> tags() {
        return tagMapper.selectList(Wrappers.<Tag>lambdaQuery().orderByAsc(Tag::getId)).stream()
                .map(tag -> new TagVO(tag.getId(), tag.getName()))
                .toList();
    }

    private QueryWrapper<Game> buildFilter(String keyword, Long tagId, String platform,
                                           BigDecimal minPrice, BigDecimal maxPrice) {
        QueryWrapper<Game> wrapper = Wrappers.query();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword.trim());
        }
        if (platform != null && !platform.isBlank()) {
            wrapper.eq("platform", platform.trim());
        }
        if (tagId != null) {
            // tagId 已是 Long 类型，拼接进子查询不存在注入风险
            wrapper.inSql("id", "SELECT game_id FROM game_tags WHERE tag_id = " + tagId);
        }
        if (minPrice != null) {
            wrapper.ge("price", minPrice);
        }
        if (maxPrice != null) {
            wrapper.le("price", maxPrice);
        }
        return wrapper;
    }

    /**
     * 一次查询补齐整页游戏的标签：先取关联再取标签名，查询次数与页大小无关。
     */
    private Map<Long, List<TagVO>> loadTags(Collection<Long> gameIds) {
        if (gameIds.isEmpty()) {
            return Map.of();
        }
        List<GameTag> links = gameTagMapper.selectList(
                Wrappers.<GameTag>lambdaQuery().in(GameTag::getGameId, gameIds));
        if (links.isEmpty()) {
            return Map.of();
        }
        Set<Long> tagIds = links.stream().map(GameTag::getTagId).collect(Collectors.toSet());
        Map<Long, String> names = tagMapper.selectByIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName));
        Map<Long, List<TagVO>> result = links.stream().collect(Collectors.groupingBy(
                GameTag::getGameId,
                Collectors.mapping(link -> new TagVO(link.getTagId(), names.get(link.getTagId())),
                        Collectors.toList())));
        result.values().forEach(list -> list.sort(Comparator.comparing(TagVO::id)));
        return result;
    }

    private static BigDecimal averageRating(Game game) {
        Integer count = game.getRatingCount();
        if (count == null || count == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(game.getRatingSum())
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    /**
     * 排序白名单：外部只传键名，绝不把用户输入拼进 ORDER BY 子句。
     */
    private enum SortOption {
        RATING("rating"),
        FAVORITE("favorite"),
        PRICE_ASC("price_asc"),
        PRICE_DESC("price_desc"),
        NEWEST("newest");

        private final String key;

        SortOption(String key) {
            this.key = key;
        }

        static SortOption from(String value) {
            for (SortOption option : values()) {
                if (option.key.equals(value)) {
                    return option;
                }
            }
            throw new BusinessException(40002, "不支持的排序方式", HttpStatus.BAD_REQUEST);
        }

        void apply(QueryWrapper<Game> wrapper) {
            switch (this) {
                case RATING -> wrapper.orderByDesc("rating_sum / GREATEST(rating_count, 1)", "id");
                case FAVORITE -> wrapper.orderByDesc("favorite_count", "id");
                case PRICE_ASC -> wrapper.orderByAsc("price", "id");
                case PRICE_DESC -> wrapper.orderByDesc("price", "id");
                case NEWEST -> wrapper.orderByDesc("id");
            }
        }
    }
}
