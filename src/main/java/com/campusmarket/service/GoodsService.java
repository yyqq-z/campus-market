package com.campusmarket.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusmarket.common.ResultCode;
import com.campusmarket.common.exception.BusinessException;
import com.campusmarket.dto.GoodsDTO;
import com.campusmarket.dto.GoodsQueryDTO;
import com.campusmarket.entity.Comment;
import com.campusmarket.entity.Favorite;
import com.campusmarket.entity.Goods;
import com.campusmarket.mapper.CategoryMapper;
import com.campusmarket.mapper.CommentMapper;
import com.campusmarket.mapper.FavoriteMapper;
import com.campusmarket.mapper.GoodsMapper;
import com.campusmarket.security.UserContext;
import com.campusmarket.vo.GoodsDetailVO;
import com.campusmarket.vo.GoodsVO;
import com.campusmarket.vo.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsService {

    private final GoodsMapper goodsMapper;
    private final CategoryMapper categoryMapper;
    private final FavoriteMapper favoriteMapper;
    private final CommentMapper commentMapper;
    private final GoodsAssembler goodsAssembler;
    private final RedisService redisService;

    private static final String CACHE_PREFIX = "goods:detail:";
    private static final String NULL_PLACEHOLDER = "__NULL__";
    private static final long CACHE_TTL = 3600L;

    /**
     * 发布商品
     */
    public GoodsVO publish(GoodsDTO dto) {
        Long userId = UserContext.getUserId();
        validateCategory(dto.getCategoryId());
        Goods goods = new Goods();
        BeanUtils.copyProperties(dto, goods);
        goods.setSellerId(userId);
        goods.setStatus(1);
        goods.setViewCount(0);
        goodsMapper.insert(goods);
        return goodsAssembler.toVO(goodsMapper.selectById(goods.getId()));
    }

    /**
     * 商品分页列表 (公开, 默认只看在售)
     */
    public PageVO<GoodsVO> page(GoodsQueryDTO query) {
        return doPage(query, true);
    }

    /**
     * 我发布的商品 (看全部状态)
     */
    public PageVO<GoodsVO> pageMine(GoodsQueryDTO query) {
        query.setSellerId(UserContext.getUserId());
        return doPage(query, false);
    }

    private PageVO<GoodsVO> doPage(GoodsQueryDTO query, boolean forceOnSale) {
        Page<Goods> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(query.getCategoryId() != null, Goods::getCategoryId, query.getCategoryId());
        wrapper.like(StringUtils.hasText(query.getKeyword()), Goods::getTitle, query.getKeyword());
        wrapper.ge(query.getMinPrice() != null, Goods::getPrice, query.getMinPrice());
        wrapper.le(query.getMaxPrice() != null, Goods::getPrice, query.getMaxPrice());
        wrapper.eq(query.getSellerId() != null, Goods::getSellerId, query.getSellerId());
        if (query.getStatus() != null) {
            wrapper.eq(Goods::getStatus, query.getStatus());
        } else if (forceOnSale) {
            wrapper.eq(Goods::getStatus, 1);
        }
        applySort(wrapper, query.getSort());
        Page<Goods> result = goodsMapper.selectPage(page, wrapper);
        return PageVO.of(result, goodsAssembler.toVOList(result.getRecords()));
    }

    private void applySort(LambdaQueryWrapper<Goods> wrapper, String sort) {
        if ("priceAsc".equalsIgnoreCase(sort)) {
            wrapper.orderByAsc(Goods::getPrice);
        } else if ("priceDesc".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Goods::getPrice);
        } else if ("hot".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Goods::getViewCount);
        } else {
            wrapper.orderByDesc(Goods::getCreateTime);
        }
    }

    /**
     * 商品详情 (走 Redis 缓存)
     */
    public GoodsDetailVO detail(Long id) {
        String cacheKey = CACHE_PREFIX + id;

        // 1. 先查缓存
        String cached = redisService.getRaw(cacheKey);
        if (NULL_PLACEHOLDER.equals(cached)) {
            // 缓存了空对象, 防止缓存穿透
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        GoodsDetailVO vo = null;
        if (StringUtils.hasText(cached)) {
            vo = redisService.parse(cached, GoodsDetailVO.class);
        }

        // 2. 缓存未命中 -> 加锁回源 (防缓存击穿) + 双重检查
        if (vo == null) {
            synchronized (this) {
                cached = redisService.getRaw(cacheKey);
                if (NULL_PLACEHOLDER.equals(cached)) {
                    throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
                }
                if (StringUtils.hasText(cached)) {
                    vo = redisService.parse(cached, GoodsDetailVO.class);
                }
                if (vo == null) {
                    Goods goods = goodsMapper.selectById(id);
                    if (goods == null) {
                        // 缓存空值, 短 TTL, 防止缓存穿透
                        redisService.setRaw(cacheKey, NULL_PLACEHOLDER, 60);
                        throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
                    }
                    GoodsVO base = goodsAssembler.toVO(goods);
                    vo = new GoodsDetailVO();
                    BeanUtils.copyProperties(base, vo);
                    // TTL 加随机值, 防止缓存雪崩
                    long ttl = CACHE_TTL + ThreadLocalRandom.current().nextInt(300);
                    String json = redisService.toJson(vo);
                    if (json != null) {
                        redisService.setRaw(cacheKey, json, ttl);
                    }
                }
            }
        }

        // 3. 浏览量 +1 (数据库原子自增)
        goodsMapper.update(null, new LambdaUpdateWrapper<Goods>()
                .eq(Goods::getId, id)
                .setSql("view_count = view_count + 1"));
        Goods countOnly = goodsMapper.selectOne(new LambdaQueryWrapper<Goods>()
                .select(Goods::getViewCount)
                .eq(Goods::getId, id));
        if (countOnly != null) {
            vo.setViewCount(countOnly.getViewCount());
        }

        // 4. 当前用户是否已收藏 (未登录则 false)
        Long userId = UserContext.getUserId();
        if (userId != null) {
            Long favCount = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                    .eq(Favorite::getUserId, userId)
                    .eq(Favorite::getGoodsId, id));
            vo.setFavorited(favCount != null && favCount > 0);
        } else {
            vo.setFavorited(false);
        }

        // 5. 评论数
        Long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getGoodsId, id));
        vo.setCommentCount(commentCount == null ? 0L : commentCount);

        return vo;
    }

    /**
     * 修改商品 (仅卖家本人)
     */
    public GoodsVO update(Long id, GoodsDTO dto) {
        Long userId = UserContext.getUserId();
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (!goods.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只能修改自己发布的商品");
        }
        validateCategory(dto.getCategoryId());
        BeanUtils.copyProperties(dto, goods);
        goods.setId(id);
        goodsMapper.updateById(goods);
        evictCache(id);
        return goodsAssembler.toVO(goodsMapper.selectById(id));
    }

    /**
     * 删除商品 (逻辑删除, 仅卖家本人)
     */
    public void delete(Long id) {
        Long userId = UserContext.getUserId();
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (!goods.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只能删除自己发布的商品");
        }
        goodsMapper.deleteById(id);
        evictCache(id);
    }

    /**
     * 修改商品状态 (1-在售, 2-已售, 3-已下架)
     */
    public GoodsVO updateStatus(Long id, Integer status) {
        Long userId = UserContext.getUserId();
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (!goods.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只能操作自己发布的商品");
        }
        if (status == null || status < 1 || status > 3) {
            throw new BusinessException("商品状态不合法");
        }
        // BUG-004 修复: 已售(2)的商品不允许直接改回在售(1), 必须通过取消订单恢复, 防止重复售卖
        if (Integer.valueOf(2).equals(goods.getStatus()) && Integer.valueOf(1).equals(status)) {
            throw new BusinessException("已售商品不能直接改回在售, 请通过取消订单恢复");
        }
        goods.setStatus(status);
        goodsMapper.updateById(goods);
        evictCache(id);
        return goodsAssembler.toVO(goodsMapper.selectById(id));
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null || categoryMapper.selectById(categoryId) == null) {
            throw new BusinessException("分类不存在");
        }
    }

    private void evictCache(Long id) {
        redisService.delete(CACHE_PREFIX + id);
    }
}
