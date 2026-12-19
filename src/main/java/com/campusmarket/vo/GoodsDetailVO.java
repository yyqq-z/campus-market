package com.campusmarket.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品详情 (在列表字段基础上增加: 是否已收藏 / 评论数)
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GoodsDetailVO extends GoodsVO {
    private Boolean favorited;
    private Long commentCount;
}
