package com.campusmarket.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {
    private Long id;
    private Long goodsId;
    private Long userId;
    private String userNickname;
    private String content;
    private LocalDateTime createTime;
}
