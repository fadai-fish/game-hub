/*
 * 标签视图对象 TagVO
 * 职责：对外输出的标签结构（ID + 名称）。
 */
package com.gamehub.catalog.dto;

public record TagVO(Long id, String name) {
}
