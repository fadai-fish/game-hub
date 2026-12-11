/*
 * 游戏目录接口验收测试 CatalogApiTests
 * 职责：覆盖公开访问（无令牌）下的游戏列表、名称搜索、标签/平台/价格筛选、
 * 排序白名单、分页上限、详情与标签接口，以及非法参数的错误码。
 */
package com.gamehub;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogApiTests {

    record ApiResponse<T>(int code, String message, T data) {
    }

    record TagItem(Long id, String name) {
    }

    record GameItem(Long id, String name, String platform, BigDecimal price, BigDecimal rating,
                    int ratingCount, int favoriteCount, List<TagItem> tags) {
    }

    record GameDetailItem(Long id, String name, String description, String platform, BigDecimal price,
                          BigDecimal rating, int ratingCount, int favoriteCount, List<TagItem> tags) {
    }

    record PageData(List<GameItem> items, long total, int page, int size, int totalPages) {
    }

    @Autowired
    private TestRestTemplate rest;

    private ResponseEntity<ApiResponse<PageData>> list(String query) {
        return rest.exchange("/api/games" + query, HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {
                });
    }

    private ResponseEntity<ApiResponse<GameDetailItem>> detail(String path) {
        return rest.exchange(path, HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {
                });
    }

    @Test
    void listsAllGamesWithTagsByDefault() {
        ResponseEntity<ApiResponse<PageData>> response = list("");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        PageData data = response.getBody().data();
        assertThat(data.total()).isEqualTo(12);
        assertThat(data.page()).isEqualTo(1);
        assertThat(data.size()).isEqualTo(20);
        assertThat(data.totalPages()).isEqualTo(1);
        assertThat(data.items()).hasSize(12);

        GameItem first = data.items().stream().filter(g -> g.id() == 1L).findFirst().orElseThrow();
        assertThat(first.name()).isEqualTo("星海远征");
        assertThat(first.platform()).isEqualTo("PC");
        assertThat(first.price()).isEqualByComparingTo("199.00");
        assertThat(first.rating()).isEqualByComparingTo("8.60");
        assertThat(first.ratingCount()).isEqualTo(1200);
        assertThat(first.favoriteCount()).isEqualTo(860);
        assertThat(first.tags()).extracting(TagItem::name)
                .containsExactlyInAnyOrder("开放世界", "角色扮演", "剧情");
    }

    @Test
    void paginatesWithSizeAndPage() {
        PageData third = list("?size=5&page=3").getBody().data();
        assertThat(third.items()).hasSize(2);
        assertThat(third.total()).isEqualTo(12);
        assertThat(third.page()).isEqualTo(3);
        assertThat(third.size()).isEqualTo(5);
        assertThat(third.totalPages()).isEqualTo(3);

        PageData firstPage = list("?size=5&page=1").getBody().data();
        assertThat(firstPage.items()).hasSize(5);
    }

    @Test
    void rejectsPageSizeAboveCap() {
        ResponseEntity<ApiResponse<PageData>> response = list("?size=51");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }

    @Test
    void rejectsNonPositivePage() {
        ResponseEntity<ApiResponse<PageData>> response = list("?page=0");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }

    @Test
    void searchesByNameKeyword() {
        PageData data = rest.exchange("/api/games?q={q}", HttpMethod.GET, null,
                new ParameterizedTypeReference<ApiResponse<PageData>>() {
                }, "农场").getBody().data();

        assertThat(data.total()).isEqualTo(1);
        assertThat(data.items().get(0).name()).isEqualTo("像素农场日记");
    }

    @Test
    void filtersByPlatform() {
        PageData data = list("?platform=Switch").getBody().data();

        assertThat(data.total()).isEqualTo(2);
        assertThat(data.items()).extracting(GameItem::name)
                .containsExactlyInAnyOrder("像素农场日记", "幽谷旅人");
    }

    @Test
    void filtersByTag() {
        PageData data = list("?tagId=3").getBody().data();

        assertThat(data.total()).isEqualTo(3);
        assertThat(data.items()).extracting(GameItem::name)
                .containsExactlyInAnyOrder("钢铁前线 2140", "王座与权杖", "符文竞技场");
    }

    @Test
    void combinesPlatformAndTagFilters() {
        PageData data = list("?platform=PC&tagId=3").getBody().data();

        assertThat(data.total()).isEqualTo(2);
        assertThat(data.items()).extracting(GameItem::name)
                .containsExactlyInAnyOrder("钢铁前线 2140", "王座与权杖");
    }

    @Test
    void filtersByMaxPrice() {
        PageData data = list("?maxPrice=100").getBody().data();

        assertThat(data.total()).isEqualTo(5);
        assertThat(data.items()).allSatisfy(g ->
                assertThat(g.price()).isLessThanOrEqualTo(new BigDecimal("100")));
    }

    @Test
    void unknownTagReturnsEmptyPage() {
        PageData data = list("?tagId=999").getBody().data();

        assertThat(data.total()).isZero();
        assertThat(data.items()).isEmpty();
    }

    @Test
    void sortsByPriceAscending() {
        List<GameItem> items = list("?sort=price_asc").getBody().data().items();

        assertThat(items).hasSize(12);
        assertThat(items.get(0).price()).isEqualByComparingTo("0.00");
        for (int i = 1; i < items.size(); i++) {
            assertThat(items.get(i).price()).isGreaterThanOrEqualTo(items.get(i - 1).price());
        }
    }

    @Test
    void sortsByPriceDescending() {
        List<GameItem> items = list("?sort=price_desc").getBody().data().items();

        assertThat(items.get(0).price()).isEqualByComparingTo("298.00");
        for (int i = 1; i < items.size(); i++) {
            assertThat(items.get(i).price()).isLessThanOrEqualTo(items.get(i - 1).price());
        }
    }

    @Test
    void sortsByAverageRatingDescendingByDefault() {
        List<GameItem> items = list("?sort=rating").getBody().data().items();

        assertThat(items).hasSize(12);
        for (int i = 1; i < items.size(); i++) {
            assertThat(items.get(i).rating()).isLessThanOrEqualTo(items.get(i - 1).rating());
        }
    }

    @Test
    void sortsByFavoriteCount() {
        List<GameItem> items = list("?sort=favorite").getBody().data().items();

        assertThat(items.get(0).name()).isEqualTo("像素农场日记");
        for (int i = 1; i < items.size(); i++) {
            assertThat(items.get(i).favoriteCount()).isLessThanOrEqualTo(items.get(i - 1).favoriteCount());
        }
    }

    @Test
    void sortsByNewest() {
        List<GameItem> items = list("?sort=newest").getBody().data().items();

        assertThat(items.get(0).id()).isEqualTo(12L);
        for (int i = 1; i < items.size(); i++) {
            assertThat(items.get(i).id()).isLessThan(items.get(i - 1).id());
        }
    }

    @Test
    void rejectsNegativePriceFilter() {
        ResponseEntity<ApiResponse<PageData>> response = list("?minPrice=-1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }

    @Test
    void rejectsOverlongKeyword() {
        ResponseEntity<ApiResponse<PageData>> response = rest.exchange("/api/games?q={q}", HttpMethod.GET, null,
                new ParameterizedTypeReference<ApiResponse<PageData>>() {
                }, "游".repeat(51));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }

    @Test
    void rejectsSortOutsideWhitelist() {
        // 传真实列名也必须被拒绝：排序只认白名单，不把用户输入拼进 ORDER BY
        ResponseEntity<ApiResponse<PageData>> response = list("?sort=rating_sum");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40002);
    }

    @Test
    void rejectsInvertedPriceRange() {
        ResponseEntity<ApiResponse<PageData>> response = list("?minPrice=200&maxPrice=100");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40003);
    }

    @Test
    void returnsGameDetailWithTags() {
        ResponseEntity<ApiResponse<GameDetailItem>> response = detail("/api/games/1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        GameDetailItem game = response.getBody().data();
        assertThat(game.name()).isEqualTo("星海远征");
        assertThat(game.description()).isNotBlank();
        assertThat(game.platform()).isEqualTo("PC");
        assertThat(game.price()).isEqualByComparingTo("199.00");
        assertThat(game.rating()).isEqualByComparingTo("8.60");
        assertThat(game.tags()).extracting(TagItem::name).contains("开放世界");
        assertThat(game.tags()).hasSize(3);
    }

    @Test
    void unknownGameReturns404() {
        ResponseEntity<ApiResponse<GameDetailItem>> response = detail("/api/games/9999");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo(40401);
    }

    @Test
    void nonNumericGameIdReturns400() {
        ResponseEntity<ApiResponse<GameDetailItem>> response = detail("/api/games/abc");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }

    @Test
    void listsAllTags() {
        ResponseEntity<ApiResponse<List<TagItem>>> response = rest.exchange("/api/tags", HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {
                });

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<TagItem> tags = response.getBody().data();
        assertThat(tags).hasSize(16);
        assertThat(tags).extracting(TagItem::name).contains("开放世界", "卡牌");
    }
}
