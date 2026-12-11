/*
 * 游戏目录接口 GameController
 * 职责：公开的游戏列表（搜索/筛选/排序/分页）与详情接口；参数校验失败统一返回 40001。
 */
package com.gamehub.catalog.controller;

import com.gamehub.catalog.dto.GameCardVO;
import com.gamehub.catalog.dto.GameDetailVO;
import com.gamehub.catalog.dto.PageResult;
import com.gamehub.catalog.service.CatalogService;
import com.gamehub.common.api.R;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final CatalogService catalogService;

    public GameController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public R<PageResult<GameCardVO>> list(
            @RequestParam(required = false)
            @Size(max = 50, message = "搜索关键词不能超过 50 个字符") String q,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false)
            @Size(max = 32, message = "平台名称不能超过 32 个字符") String platform,
            @RequestParam(required = false)
            @DecimalMin(value = "0", message = "最低价格不能为负数") BigDecimal minPrice,
            @RequestParam(required = false)
            @DecimalMin(value = "0", message = "最高价格不能为负数") BigDecimal maxPrice,
            @RequestParam(defaultValue = "rating") String sort,
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "页码不能小于 1") int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "每页数量不能小于 1")
            @Max(value = 50, message = "每页数量不能超过 50") int size) {
        return R.ok(catalogService.search(q, tagId, platform, minPrice, maxPrice, sort, page, size));
    }

    @GetMapping("/{id}")
    public R<GameDetailVO> detail(@PathVariable long id) {
        return R.ok(catalogService.detail(id));
    }
}
