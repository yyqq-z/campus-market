package com.campusmarket.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderVO {
    private Long id;
    private String orderNo;
    private Long goodsId;
    private String goodsTitle;
    private String goodsImages;
    private Long buyerId;
    private String buyerNickname;
    private Long sellerId;
    private String sellerNickname;
    private BigDecimal price;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
