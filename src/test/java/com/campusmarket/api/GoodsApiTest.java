package com.campusmarket.api;

import com.campusmarket.support.BaseApiTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("商品模块接口测试")
class GoodsApiTest extends BaseApiTest {

    @Test
    @DisplayName("发布商品成功")
    void publishSuccess() {
        String token = registerAndLogin(uniqueName("seller"), "123456");
        String title = "测试商品-" + uniqueName("t");
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("description", "desc");
        body.put("price", 50.0);
        body.put("originalPrice", 100.0);
        body.put("categoryId", 1);
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token).body(body)
                .when().post("/api/goods")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.id", notNullValue())
                .body("data.title", equalTo(title))
                .body("data.status", equalTo(1));
    }

    @Test
    @DisplayName("发布商品-未登录 -> 401")
    void publishWithoutToken() {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "x");
        body.put("price", 10);
        body.put("categoryId", 1);
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/goods")
                .then().statusCode(200)
                .body("code", equalTo(401));
    }

    @Test
    @DisplayName("发布商品-价格为0(边界值, 需>0) -> 400")
    void publishInvalidPrice() {
        String token = registerAndLogin(uniqueName("s"), "123456");
        Map<String, Object> body = new HashMap<>();
        body.put("title", "bad price");
        body.put("price", 0);
        body.put("categoryId", 1);
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token).body(body)
                .when().post("/api/goods")
                .then().statusCode(200)
                .body("code", equalTo(400));
    }

    @Test
    @DisplayName("发布商品-分类不存在")
    void publishInvalidCategory() {
        String token = registerAndLogin(uniqueName("s"), "123456");
        Map<String, Object> body = new HashMap<>();
        body.put("title", "no category");
        body.put("price", 10);
        body.put("categoryId", 99999);
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token).body(body)
                .when().post("/api/goods")
                .then().statusCode(200)
                .body("code", not(equalTo(200)))
                .body("message", containsString("分类不存在"));
    }

    @Test
    @DisplayName("商品分页列表(公开接口)")
    void listGoods() {
        given().queryParam("pageNum", 1).queryParam("pageSize", 5)
                .when().get("/api/goods")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.records", notNullValue());
    }

    @Test
    @DisplayName("商品详情 + 浏览量自增")
    void detailAndViewCountIncrement() {
        String token = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(token, "详情测试-" + System.currentTimeMillis());
        Integer v1 = given().when().get("/api/goods/" + goodsId)
                .then().statusCode(200).body("code", equalTo(200))
                .extract().path("data.viewCount");
        Integer v2 = given().when().get("/api/goods/" + goodsId)
                .then().statusCode(200)
                .extract().path("data.viewCount");
        assertEquals(v1 + 1, v2);
    }

    @Test
    @DisplayName("商品详情-不存在 -> 404 业务码")
    void detailNotFound() {
        given().when().get("/api/goods/99999999")
                .then().statusCode(200)
                .body("code", equalTo(404));
    }

    @Test
    @DisplayName("修改他人商品 -> 403")
    void updateOthersGoods() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "归属测试-" + System.currentTimeMillis());
        String otherToken = registerAndLogin(uniqueName("o"), "123456");
        Map<String, Object> body = new HashMap<>();
        body.put("title", "hack");
        body.put("price", 1);
        body.put("categoryId", 1);
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + otherToken).body(body)
                .when().put("/api/goods/" + goodsId)
                .then().statusCode(200)
                .body("code", equalTo(403));
    }

    @Test
    @DisplayName("删除他人商品 -> 403")
    void deleteOthersGoods() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "删除测试-" + System.currentTimeMillis());
        String otherToken = registerAndLogin(uniqueName("o"), "123456");
        given().header("Authorization", "Bearer " + otherToken)
                .when().delete("/api/goods/" + goodsId)
                .then().statusCode(200)
                .body("code", equalTo(403));
    }
}
