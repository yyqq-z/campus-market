package com.campusmarket.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusmarket.common.ResultCode;
import com.campusmarket.common.exception.BusinessException;
import com.campusmarket.entity.Favorite;
import com.campusmarket.entity.Goods;
import com.campusmarket.mapper.FavoriteMapper;
import com.campusmarket.mapper.GoodsMapper;
import com.campusmarket.security.UserContext;
import com.campusmarket.vo.GoodsVO;
import com.campusmarket.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsAssembler goodsAssembler;

    /**
     * 收藏商品 (幂等)
     */
    public void add(Long goodsId) {
        Long userId = UserContext.getUserId();
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        Long exists = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getGoodsId, goodsId));
        if (exists != null && exists > 0) {
            return;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setGoodsId(goodsId);
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException e) {
            // 并发下由唯一索引 uk_user_goods 兜底
        }
    }

    /**
     * 取消收藏
     */
    public void remove(Long goodsId) {
        Long userId = UserContext.getUserId();
        favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getGoodsId, goodsId));
    }

    /**
     * 我的收藏分页列表
     */
    public PageVO<GoodsVO> page(Integer pageNum, Integer pageSize) {
        Long userId = UserContext.getUserId();
        Page<Favorite> page = favoriteMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .orderByDesc(Favorite::getCreateTime));
        List<Favorite> favorites = page.getRecords();
        if (favorites == null || favorites.isEmpty()) {
            return PageVO.of(page, Collections.emptyList());
        }
        List<Long> goodsIds = favorites.stream().map(Favorite::getGoodsId).collect(Collectors.toList());
        Map<Long, Goods> goodsMap = goodsMapper.selectBatchIds(goodsIds).stream()
                .collect(Collectors.toMap(Goods::getId, g -> g));
        // 按收藏时间顺序输出
        List<Goods> ordered = goodsIds.stream()
                .map(goodsMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        return PageVO.of(page, goodsAssembler.toVOList(ordered));
    }
}
