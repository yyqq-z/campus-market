package com.campusmarket.service;

import com.campusmarket.entity.Category;
import com.campusmarket.entity.Goods;
import com.campusmarket.entity.User;
import com.campusmarket.mapper.CategoryMapper;
import com.campusmarket.mapper.UserMapper;
import com.campusmarket.vo.GoodsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品实体 -> VO 装配器 (批量查分类名/卖家昵称, 避免 N+1 查询)
 */
@Component
@RequiredArgsConstructor
public class GoodsAssembler {

    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;

    public GoodsVO toVO(Goods goods) {
        if (goods == null) {
            return null;
        }
        List<GoodsVO> list = toVOList(Collections.singletonList(goods));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<GoodsVO> toVOList(List<Goods> goodsList) {
        if (CollectionUtils.isEmpty(goodsList)) {
            return Collections.emptyList();
        }
        Set<Long> categoryIds = goodsList.stream()
                .map(Goods::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> sellerIds = goodsList.stream()
                .map(Goods::getSellerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> categoryMap = categoryIds.isEmpty() ? Collections.emptyMap()
                : categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        Map<Long, String> userMap = sellerIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(sellerIds).stream()
                .collect(Collectors.toMap(User::getId,
                        u -> u.getNickname() != null ? u.getNickname() : u.getUsername()));

        return goodsList.stream().map(g -> {
            GoodsVO vo = new GoodsVO();
            BeanUtils.copyProperties(g, vo);
            vo.setCategoryName(categoryMap.get(g.getCategoryId()));
            vo.setSellerNickname(userMap.get(g.getSellerId()));
            return vo;
        }).collect(Collectors.toList());
    }
}
