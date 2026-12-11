/*
 * 标签接口 TagController
 * 职责：公开的标签列表接口，供前端筛选器使用。
 */
package com.gamehub.catalog.controller;

import com.gamehub.catalog.dto.TagVO;
import com.gamehub.catalog.service.CatalogService;
import com.gamehub.common.api.R;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final CatalogService catalogService;

    public TagController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public R<List<TagVO>> list() {
        return R.ok(catalogService.tags());
    }
}
