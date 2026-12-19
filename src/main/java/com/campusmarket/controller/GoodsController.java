package com.campusmarket.controller;

import com.campusmarket.common.Result;
import com.campusmarket.dto.GoodsDTO;
import com.campusmarket.dto.GoodsQueryDTO;
import com.campusmarket.dto.GoodsStatusDTO;
import com.campusmarket.security.PublicApi;
import com.campusmarket.service.GoodsService;
import com.campusmarket.vo.GoodsDetailVO;
import com.campusmarket.vo.GoodsVO;
import com.campusmarket.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/goods")
@RequiredArgsConstructor
@Tag(name = "商品模块", description = "发布/列表/详情/修改/删除")
public class GoodsController {

    private final GoodsService goodsService;

    @PublicApi
    @GetMapping
    @Operation(summary = "商品分页列表(公开)")
    public Result<PageVO<GoodsVO>> page(@Valid GoodsQueryDTO query) {
        return Result.success(goodsService.page(query));
    }

    @PublicApi
    @GetMapping("/{id}")
    @Operation(summary = "商品详情(公开, 走 Redis 缓存)")
    public Result<GoodsDetailVO> detail(@PathVariable Long id) {
        return Result.success(goodsService.detail(id));
    }

    @GetMapping("/mine")
    @Operation(summary = "我发布的商品")
    public Result<PageVO<GoodsVO>> mine(@Valid GoodsQueryDTO query) {
        return Result.success(goodsService.pageMine(query));
    }

    @PostMapping
    @Operation(summary = "发布商品")
    public Result<GoodsVO> publish(@Valid @RequestBody GoodsDTO dto) {
        return Result.success(goodsService.publish(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改商品(仅卖家)")
    public Result<GoodsVO> update(@PathVariable Long id, @Valid @RequestBody GoodsDTO dto) {
        return Result.success(goodsService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品(逻辑删除, 仅卖家)")
    public Result<Void> delete(@PathVariable Long id) {
        goodsService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "修改商品状态 1在售/2已售/3下架")
    public Result<GoodsVO> updateStatus(@PathVariable Long id, @Valid @RequestBody GoodsStatusDTO dto) {
        return Result.success(goodsService.updateStatus(id, dto.getStatus()));
    }
}
