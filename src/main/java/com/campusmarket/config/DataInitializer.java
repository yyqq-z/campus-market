package com.campusmarket.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campusmarket.entity.Goods;
import com.campusmarket.entity.User;
import com.campusmarket.mapper.GoodsMapper;
import com.campusmarket.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * 启动时初始化演示数据 (用户 + 示例商品)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        User seller = createUserIfAbsent("seller", "123456", "卖家小张");
        createUserIfAbsent("demo", "123456", "演示用户");
        createUserIfAbsent("buyer", "123456", "买家小李");

        Long goodsCount = goodsMapper.selectCount(null);
        if ((goodsCount == null || goodsCount == 0) && seller != null) {
            insertSampleGoods(seller.getId());
            log.info("已初始化示例商品数据");
        }
    }

    private User createUserIfAbsent(String username, String rawPassword, String nickname) {
        User existing = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (existing != null) {
            return existing;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(nickname);
        userMapper.insert(user);
        log.info("已创建演示用户: {} / {}", username, rawPassword);
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    private void insertSampleGoods(Long sellerId) {
        List<Goods> list = Arrays.asList(
                buildGoods(sellerId, "iPad Air 4 64G 二手", "95新, 功能正常, 带原装保护壳", new BigDecimal("1800.00"), new BigDecimal("4399.00"), 1L),
                buildGoods(sellerId, "《计算机网络》谢希仁 第8版", "教材, 内有少量笔记", new BigDecimal("25.50"), new BigDecimal("59.00"), 2L),
                buildGoods(sellerId, "小米台灯 护眼款", "宿舍用台灯, 九成新", new BigDecimal("45.00"), new BigDecimal("129.00"), 3L),
                buildGoods(sellerId, "耐克运动鞋 42码", "穿过两次, 几乎全新", new BigDecimal("260.00"), new BigDecimal("399.00"), 4L),
                buildGoods(sellerId, "羽毛球拍 尤尼克斯", "入门款, 送两筒球", new BigDecimal("120.00"), new BigDecimal("199.00"), 5L)
        );
        for (Goods g : list) {
            goodsMapper.insert(g);
        }
    }

    private Goods buildGoods(Long sellerId, String title, String desc,
                             BigDecimal price, BigDecimal originalPrice, Long categoryId) {
        Goods g = new Goods();
        g.setTitle(title);
        g.setDescription(desc);
        g.setPrice(price);
        g.setOriginalPrice(originalPrice);
        g.setCategoryId(categoryId);
        g.setSellerId(sellerId);
        g.setStatus(1);
        g.setViewCount(0);
        return g;
    }
}
