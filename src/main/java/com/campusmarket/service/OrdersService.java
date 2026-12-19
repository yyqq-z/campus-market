package com.campusmarket.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusmarket.common.ResultCode;
import com.campusmarket.common.exception.BusinessException;
import com.campusmarket.dto.OrderCreateDTO;
import com.campusmarket.entity.Goods;
import com.campusmarket.entity.Orders;
import com.campusmarket.entity.User;
import com.campusmarket.mapper.GoodsMapper;
import com.campusmarket.mapper.OrdersMapper;
import com.campusmarket.mapper.UserMapper;
import com.campusmarket.security.UserContext;
import com.campusmarket.vo.OrderVO;
import com.campusmarket.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 订单服务
 * 状态机: 0-待付款 -> 1-待交易 -> 2-已完成
 *         0/1 -> 3-已取消
 */
@Service
@RequiredArgsConstructor
public class OrdersService {

    private final OrdersMapper ordersMapper;
    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;
    private final RedisService redisService;

    private static final int STATUS_PENDING_PAY = 0;
    private static final int STATUS_PAID = 1;
    private static final int STATUS_COMPLETED = 2;
    private static final int STATUS_CANCELLED = 3;

    /**
     * 下单: 乐观条件更新商品状态, 防止并发超卖
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO create(OrderCreateDTO dto) {
        Long buyerId = UserContext.getUserId();
        Goods goods = goodsMapper.selectById(dto.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (goods.getSellerId().equals(buyerId)) {
            throw new BusinessException("不能购买自己发布的商品");
        }
        if (goods.getStatus() == null || goods.getStatus() != 1) {
            throw new BusinessException("商品已售出或已下架");
        }
        // 只有商品仍在售(1)时才改为已售(2), 受影响行数为 0 说明被抢了
        int rows = goodsMapper.update(null, new LambdaUpdateWrapper<Goods>()
                .eq(Goods::getId, goods.getId())
                .eq(Goods::getStatus, 1)
                .set(Goods::getStatus, 2));
        if (rows == 0) {
            throw new BusinessException("手慢了, 商品已被他人购买");
        }
        Orders order = new Orders();
        order.setOrderNo(generateOrderNo());
        order.setGoodsId(goods.getId());
        order.setBuyerId(buyerId);
        order.setSellerId(goods.getSellerId());
        order.setPrice(goods.getPrice());
        order.setStatus(STATUS_PENDING_PAY);
        order.setRemark(dto.getRemark());
        ordersMapper.insert(order);
        // 商品状态变了, 清除详情缓存
        redisService.delete("goods:detail:" + goods.getId());
        return toVO(ordersMapper.selectById(order.getId()));
    }

    private String generateOrderNo() {
        return System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    /**
     * 付款 (仅买家, 0 -> 1)
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO pay(Long orderId) {
        Long userId = UserContext.getUserId();
        Orders order = getOrder(orderId);
        if (!order.getBuyerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有买家可以付款");
        }
        if (order.getStatus() == null || order.getStatus() != STATUS_PENDING_PAY) {
            throw new BusinessException("当前订单状态不允许付款");
        }
        order.setStatus(STATUS_PAID);
        ordersMapper.updateById(order);
        return toVO(order);
    }

    /**
     * 确认完成 (仅买家, 1 -> 2)
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO complete(Long orderId) {
        Long userId = UserContext.getUserId();
        Orders order = getOrder(orderId);
        if (!order.getBuyerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有买家可以确认完成");
        }
        if (order.getStatus() == null || order.getStatus() != STATUS_PAID) {
            throw new BusinessException("当前订单状态不允许确认完成");
        }
        order.setStatus(STATUS_COMPLETED);
        ordersMapper.updateById(order);
        return toVO(order);
    }

    /**
     * 取消订单 (买家或卖家, 0/1 -> 3), 并把商品恢复为在售
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancel(Long orderId) {
        Long userId = UserContext.getUserId();
        Orders order = getOrder(orderId);
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作该订单");
        }
        if (order.getStatus() != STATUS_PENDING_PAY && order.getStatus() != STATUS_PAID) {
            throw new BusinessException("当前订单状态不允许取消");
        }
        order.setStatus(STATUS_CANCELLED);
        ordersMapper.updateById(order);
        // 商品恢复在售
        goodsMapper.update(null, new LambdaUpdateWrapper<Goods>()
                .eq(Goods::getId, order.getGoodsId())
                .set(Goods::getStatus, 1));
        redisService.delete("goods:detail:" + order.getGoodsId());
        return toVO(order);
    }

    /**
     * 我的订单分页: role=buyer(我买的) / seller(我卖的) / 不传则全部
     */
    public PageVO<OrderVO> page(Integer pageNum, Integer pageSize, String role) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<>();
        if ("seller".equalsIgnoreCase(role)) {
            wrapper.eq(Orders::getSellerId, userId);
        } else if ("buyer".equalsIgnoreCase(role)) {
            wrapper.eq(Orders::getBuyerId, userId);
        } else {
            wrapper.and(w -> w.eq(Orders::getBuyerId, userId).or().eq(Orders::getSellerId, userId));
        }
        wrapper.orderByDesc(Orders::getCreateTime);
        Page<Orders> page = ordersMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageVO.of(page, toVOList(page.getRecords()));
    }

    /**
     * 订单详情 (仅买卖双方可见)
     */
    public OrderVO detail(Long orderId) {
        Long userId = UserContext.getUserId();
        Orders order = getOrder(orderId);
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权查看该订单");
        }
        return toVO(order);
    }

    private Orders getOrder(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        return order;
    }

    private OrderVO toVO(Orders order) {
        List<OrderVO> list = toVOList(Collections.singletonList(order));
        return list.isEmpty() ? null : list.get(0);
    }

    private List<OrderVO> toVOList(List<Orders> ordersList) {
        if (CollectionUtils.isEmpty(ordersList)) {
            return Collections.emptyList();
        }
        List<Orders> valid = ordersList.stream().filter(Objects::nonNull).collect(Collectors.toList());
        Set<Long> goodsIds = valid.stream().map(Orders::getGoodsId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = valid.stream().map(Orders::getBuyerId).filter(Objects::nonNull).collect(Collectors.toSet());
        valid.stream().map(Orders::getSellerId).filter(Objects::nonNull).forEach(userIds::add);
        Map<Long, Goods> goodsMap = goodsIds.isEmpty() ? Collections.emptyMap()
                : goodsMapper.selectBatchIds(goodsIds).stream().collect(Collectors.toMap(Goods::getId, g -> g));
        Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId,
                        u -> u.getNickname() != null ? u.getNickname() : u.getUsername()));
        return valid.stream().map(o -> {
            OrderVO vo = new OrderVO();
            vo.setId(o.getId());
            vo.setOrderNo(o.getOrderNo());
            vo.setGoodsId(o.getGoodsId());
            Goods g = goodsMap.get(o.getGoodsId());
            if (g != null) {
                vo.setGoodsTitle(g.getTitle());
                vo.setGoodsImages(g.getImages());
            }
            vo.setBuyerId(o.getBuyerId());
            vo.setBuyerNickname(userMap.get(o.getBuyerId()));
            vo.setSellerId(o.getSellerId());
            vo.setSellerNickname(userMap.get(o.getSellerId()));
            vo.setPrice(o.getPrice());
            vo.setStatus(o.getStatus());
            vo.setRemark(o.getRemark());
            vo.setCreateTime(o.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }
}
