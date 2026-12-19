package com.campusmarket.controller;

import com.campusmarket.common.Result;
import com.campusmarket.entity.Category;
import com.campusmarket.security.PublicApi;
import com.campusmarket.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
@Tag(name = "分类模块", description = "商品分类")
public class CategoryController {

    private final CategoryService categoryService;

    @PublicApi
    @GetMapping
    @Operation(summary = "分类列表")
    public Result<List<Category>> list() {
        return Result.success(categoryService.list());
    }
}
