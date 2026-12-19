package com.campusmarket.api;

import com.campusmarket.support.BaseApiTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@DisplayName("评论模块接口测试")
class CommentApiTest extends BaseApiTest {

    @Test
    @DisplayName("发表评论 + 查询商品评论列表(公开接口)")
    void addAndListComment() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "评论测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");

        Map<String, Object> body = new HashMap<>();
        body.put("goodsId", goodsId);
        body.put("content", "好东西, 推荐");
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + buyerToken).body(body)
                .when().post("/api/comment")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.content", equalTo("好东西, 推荐"));

        given().when().get("/api/comment/goods/" + goodsId)
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.content", hasItem("好东西, 推荐"));
    }

    @Test
    @DisplayName("评论内容为空 -> 400 参数校验失败")
    void addEmptyComment() {
        String token = registerAndLogin(uniqueName("e"), "123456");
        Map<String, Object> body = new HashMap<>();
        body.put("goodsId", 1);
        body.put("content", "");
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token).body(body)
                .when().post("/api/comment")
                .then().statusCode(200)
                .body("code", equalTo(400));
    }
}
