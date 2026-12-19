package com.campusmarket.controller;

import com.campusmarket.common.Result;
import com.campusmarket.dto.CommentDTO;
import com.campusmarket.security.PublicApi;
import com.campusmarket.service.CommentService;
import com.campusmarket.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
@Tag(name = "评论模块", description = "发表评论/商品评论列表")
public class CommentController {

    private final CommentService commentService;

    @PublicApi
    @GetMapping("/goods/{goodsId}")
    @Operation(summary = "商品评论列表(公开)")
    public Result<List<CommentVO>> listByGoods(@PathVariable Long goodsId) {
        return Result.success(commentService.listByGoods(goodsId));
    }

    @PostMapping
    @Operation(summary = "发表评论")
    public Result<CommentVO> add(@Valid @RequestBody CommentDTO dto) {
        return Result.success(commentService.add(dto));
    }
}
