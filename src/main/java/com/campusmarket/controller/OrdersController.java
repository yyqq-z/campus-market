package com.campusmarket.controller;

import com.campusmarket.common.Result;
import com.campusmarket.dto.OrderCreateDTO;
import com.campusmarket.service.OrdersService;
import com.campusmarket.vo.OrderVO;
import com.campusmarket.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "订单模块", description = "下单/付款/完成/取消")
public class OrdersController {

    private final OrdersService ordersService;

    @PostMapping
    @Operation(summary = "下单")
    public Result<OrderVO> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.success(ordersService.create(dto));
    }

    @GetMapping
    @Operation(summary = "我的订单分页(role=buyer/seller, 不传则全部)")
    public Result<PageVO<OrderVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                       @RequestParam(defaultValue = "10") Integer pageSize,
                                       @RequestParam(required = false) String role) {
        return Result.success(ordersService.page(pageNum, pageSize, role));
    }

    @GetMapping("/{id}")
    @Operation(summary = "订单详情")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.success(ordersService.detail(id));
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "付款 (0待付款 -> 1待交易)")
    public Result<OrderVO> pay(@PathVariable Long id) {
        return Result.success(ordersService.pay(id));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "确认完成 (1待交易 -> 2已完成)")
    public Result<OrderVO> complete(@PathVariable Long id) {
        return Result.success(ordersService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "取消订单 (0/1 -> 3已取消, 商品恢复在售)")
    public Result<OrderVO> cancel(@PathVariable Long id) {
        return Result.success(ordersService.cancel(id));
    }
}
