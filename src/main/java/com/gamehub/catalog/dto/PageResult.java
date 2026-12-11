/*
 * 分页结果 PageResult<T>
 * 职责：统一的分页响应结构（数据项、总数、当前页、每页数量、总页数）。
 */
package com.gamehub.catalog.dto;

import java.util.List;

public record PageResult<T>(
        List<T> items,
        long total,
        int page,
        int size,
        int totalPages) {
}
