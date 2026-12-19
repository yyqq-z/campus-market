package com.campusmarket.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class GoodsVO {
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String images;
    private Long categoryId;
    private String categoryName;
    private Long sellerId;
    private String sellerNickname;
    private Integer status;
    private Integer viewCount;
    private LocalDateTime createTime;
}
