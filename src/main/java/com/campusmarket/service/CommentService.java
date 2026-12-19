package com.campusmarket.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campusmarket.common.ResultCode;
import com.campusmarket.common.exception.BusinessException;
import com.campusmarket.dto.CommentDTO;
import com.campusmarket.entity.Comment;
import com.campusmarket.entity.Goods;
import com.campusmarket.entity.User;
import com.campusmarket.mapper.CommentMapper;
import com.campusmarket.mapper.GoodsMapper;
import com.campusmarket.mapper.UserMapper;
import com.campusmarket.security.UserContext;
import com.campusmarket.vo.CommentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;

    /**
     * 发表评论
     */
    public CommentVO add(CommentDTO dto) {
        Long userId = UserContext.getUserId();
        Goods goods = goodsMapper.selectById(dto.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        Comment comment = new Comment();
        comment.setGoodsId(dto.getGoodsId());
        comment.setUserId(userId);
        comment.setContent(dto.getContent());
        commentMapper.insert(comment);
        Comment saved = commentMapper.selectById(comment.getId());
        return toVOList(Collections.singletonList(saved)).stream().findFirst().orElse(null);
    }

    /**
     * 商品评论列表
     */
    public List<CommentVO> listByGoods(Long goodsId) {
        List<Comment> comments = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getGoodsId, goodsId)
                .orderByDesc(Comment::getCreateTime));
        return toVOList(comments);
    }

    private List<CommentVO> toVOList(List<Comment> comments) {
        if (CollectionUtils.isEmpty(comments)) {
            return Collections.emptyList();
        }
        List<Comment> valid = comments.stream().filter(Objects::nonNull).collect(Collectors.toList());
        Set<Long> userIds = valid.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId,
                        u -> u.getNickname() != null ? u.getNickname() : u.getUsername()));
        return valid.stream().map(c -> {
            CommentVO vo = new CommentVO();
            vo.setId(c.getId());
            vo.setGoodsId(c.getGoodsId());
            vo.setUserId(c.getUserId());
            vo.setUserNickname(userMap.get(c.getUserId()));
            vo.setContent(c.getContent());
            vo.setCreateTime(c.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }
}
