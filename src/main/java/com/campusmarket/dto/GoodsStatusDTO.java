package com.campusmarket.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
@Schema(description = "修改商品状态参数")
public class GoodsStatusDTO {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
