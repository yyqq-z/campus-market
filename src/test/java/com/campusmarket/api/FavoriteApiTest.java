package com.campusmarket.api;

import com.campusmarket.support.BaseApiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

@DisplayName("收藏模块接口测试")
class FavoriteApiTest extends BaseApiTest {

    @Test
    @DisplayName("收藏(幂等) -> 详情已收藏 -> 我的收藏列表 -> 取消收藏 -> 详情未收藏")
    void favoriteLifecycle() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "收藏测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");

        // 收藏两次(第二次幂等, 都应成功)
        for (int i = 0; i < 2; i++) {
            given().header("Authorization", "Bearer " + buyerToken)
                    .when().post("/api/favorite/" + goodsId)
                    .then().statusCode(200).body("code", equalTo(200));
        }

        // 详情显示已收藏
        given().header("Authorization", "Bearer " + buyerToken)
                .when().get("/api/goods/" + goodsId)
                .then().statusCode(200)
                .body("data.favorited", equalTo(true));

        // 我的收藏列表
        given().header("Authorization", "Bearer " + buyerToken)
                .queryParam("pageNum", 1).queryParam("pageSize", 10)
                .when().get("/api/favorite")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.total", greaterThanOrEqualTo(1));

        // 取消收藏
        given().header("Authorization", "Bearer " + buyerToken)
                .when().delete("/api/favorite/" + goodsId)
                .then().statusCode(200).body("code", equalTo(200));

        // 详情显示未收藏
        given().header("Authorization", "Bearer " + buyerToken)
                .when().get("/api/goods/" + goodsId)
                .then().statusCode(200)
                .body("data.favorited", equalTo(false));
    }

    @Test
    @DisplayName("收藏不存在的商品 -> 404")
    void favoriteNonExistentGoods() {
        String token = registerAndLogin(uniqueName("b"), "123456");
        given().header("Authorization", "Bearer " + token)
                .when().post("/api/favorite/99999999")
                .then().statusCode(200)
                .body("code", equalTo(404));
    }
}
