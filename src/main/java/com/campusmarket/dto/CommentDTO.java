package com.campusmarket.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
@Schema(description = "发表评论参数")
public class CommentDTO {

    @NotNull(message = "商品ID不能为空")
    private Long goodsId;

    @NotBlank(message = "评论内容不能为空")
    @Size(max = 500, message = "评论内容不能超过500")
    private String content;
}
