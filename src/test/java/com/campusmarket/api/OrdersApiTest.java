package com.campusmarket.api;

import com.campusmarket.support.BaseApiTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

@DisplayName("订单模块接口测试-主流程")
class OrdersApiTest extends BaseApiTest {

    private Object createOrder(String buyerToken, long goodsId) {
        return given().contentType(ContentType.JSON).header("Authorization", "Bearer " + buyerToken)
                .body(Collections.singletonMap("goodsId", goodsId))
                .when().post("/api/orders")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .extract().path("data.id");
    }

    @Test
    @DisplayName("下单 -> 付款 -> 完成 (正向状态流转 0->1->2)")
    void orderHappyPath() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "订单测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");

        Object orderId = given().contentType(ContentType.JSON).header("Authorization", "Bearer " + buyerToken)
                .body(Collections.singletonMap("goodsId", goodsId))
                .when().post("/api/orders")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.status", equalTo(0))
                .extract().path("data.id");

        given().header("Authorization", "Bearer " + buyerToken)
                .when().post("/api/orders/" + orderId + "/pay")
                .then().statusCode(200).body("code", equalTo(200)).body("data.status", equalTo(1));

        given().header("Authorization", "Bearer " + buyerToken)
                .when().post("/api/orders/" + orderId + "/complete")
                .then().statusCode(200).body("code", equalTo(200)).body("data.status", equalTo(2));
    }

    @Test
    @DisplayName("不能购买自己发布的商品")
    void cannotBuyOwnGoods() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "自买测试-" + System.currentTimeMillis());
        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + sellerToken)
                .body(Collections.singletonMap("goodsId", goodsId))
                .when().post("/api/orders")
                .then().statusCode(200)
                .body("code", not(equalTo(200)))
                .body("message", containsString("不能购买自己"));
    }

    @Test
    @DisplayName("已售商品不能被重复下单(防超卖)")
    void cannotOrderSoldGoods() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "售罄测试-" + System.currentTimeMillis());
        String buyer1 = registerAndLogin(uniqueName("b"), "123456");
        String buyer2 = registerAndLogin(uniqueName("b"), "123456");

        createOrder(buyer1, goodsId);

        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + buyer2)
                .body(Collections.singletonMap("goodsId", goodsId))
                .when().post("/api/orders")
                .then().statusCode(200)
                .body("code", not(equalTo(200)));
    }

    @Test
    @DisplayName("取消订单后商品恢复在售")
    void cancelOrderRestoresGoods() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "取消测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");
        Object orderId = createOrder(buyerToken, goodsId);

        // 下单后商品状态变为 2(已售)
        given().when().get("/api/goods/" + goodsId)
                .then().statusCode(200).body("data.status", equalTo(2));

        // 取消订单
        given().header("Authorization", "Bearer " + buyerToken)
                .when().post("/api/orders/" + orderId + "/cancel")
                .then().statusCode(200).body("code", equalTo(200)).body("data.status", equalTo(3));

        // 商品恢复在售
        given().when().get("/api/goods/" + goodsId)
                .then().statusCode(200).body("data.status", equalTo(1));
    }
}
