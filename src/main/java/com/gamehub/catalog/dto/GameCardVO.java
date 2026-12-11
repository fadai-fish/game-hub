/*
 * 游戏列表项 GameCardVO
 * 职责：列表接口输出的单个游戏摘要（含平均评分与标签，不含完整描述）。
 */
package com.gamehub.catalog.dto;

import java.math.BigDecimal;
import java.util.List;

public record GameCardVO(
        Long id,
        String name,
        String platform,
        BigDecimal price,
        BigDecimal rating,
        Integer ratingCount,
        Integer favoriteCount,
        List<TagVO> tags) {
}
