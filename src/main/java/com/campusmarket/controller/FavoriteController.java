package com.campusmarket.controller;

import com.campusmarket.common.Result;
import com.campusmarket.service.FavoriteService;
import com.campusmarket.vo.GoodsVO;
import com.campusmarket.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
@Tag(name = "收藏模块", description = "收藏/取消收藏/我的收藏")
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping("/{goodsId}")
    @Operation(summary = "收藏商品")
    public Result<Void> add(@PathVariable Long goodsId) {
        favoriteService.add(goodsId);
        return Result.success();
    }

    @DeleteMapping("/{goodsId}")
    @Operation(summary = "取消收藏")
    public Result<Void> remove(@PathVariable Long goodsId) {
        favoriteService.remove(goodsId);
        return Result.success();
    }

    @GetMapping
    @Operation(summary = "我的收藏分页列表")
    public Result<PageVO<GoodsVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                       @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(favoriteService.page(pageNum, pageSize));
    }
}
