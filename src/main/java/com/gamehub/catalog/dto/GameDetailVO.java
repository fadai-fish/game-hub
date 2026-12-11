/*
 * 游戏详情 GameDetailVO
 * 职责：详情接口输出（在列表项基础上增加完整描述）。
 */
package com.gamehub.catalog.dto;

import java.math.BigDecimal;
import java.util.List;

public record GameDetailVO(
        Long id,
        String name,
        String description,
        String platform,
        BigDecimal price,
        BigDecimal rating,
        Integer ratingCount,
        Integer favoriteCount,
        List<TagVO> tags) {
}
