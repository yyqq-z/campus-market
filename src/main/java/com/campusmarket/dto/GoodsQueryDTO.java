package com.campusmarket.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.math.BigDecimal;

@Data
@Schema(description = "商品分页查询参数")
public class GoodsQueryDTO {

    @Min(value = 1, message = "页码最小为1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数最小为1")
    @Max(value = 100, message = "每页条数最大为100")
    private Integer pageSize = 10;

    private Long categoryId;

    private String keyword;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    private Long sellerId;

    /**
     * 商品状态过滤 (1-在售, 2-已售, 3-已下架), 不传默认查在售
     */
    private Integer status;

    /**
     * 排序: latest(默认,按发布时间倒序) / priceAsc / priceDesc / hot(按浏览量倒序)
     */
    private String sort = "latest";
}
