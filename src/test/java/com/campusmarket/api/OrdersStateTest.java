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

@DisplayName("订单模块接口测试-权限与非法状态流转")
class OrdersStateTest extends BaseApiTest {

    private Object createOrder(String buyerToken, long goodsId) {
        return given().contentType(ContentType.JSON).header("Authorization", "Bearer " + buyerToken)
                .body(Collections.singletonMap("goodsId", goodsId))
                .when().post("/api/orders")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .extract().path("data.id");
    }

    @Test
    @DisplayName("非买家不能付款 -> 403")
    void nonBuyerCannotPay() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "权限测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");
        Object orderId = createOrder(buyerToken, goodsId);

        // 卖家尝试付款
        given().header("Authorization", "Bearer " + sellerToken)
                .when().post("/api/orders/" + orderId + "/pay")
                .then().statusCode(200)
                .body("code", equalTo(403));
    }

    @Test
    @DisplayName("未付款直接确认完成 -> 非法状态流转")
    void cannotCompleteBeforePay() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "状态测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");
        Object orderId = createOrder(buyerToken, goodsId);

        given().header("Authorization", "Bearer " + buyerToken)
                .when().post("/api/orders/" + orderId + "/complete")
                .then().statusCode(200)
                .body("code", not(equalTo(200)))
                .body("message", containsString("不允许"));
    }

    @Test
    @DisplayName("已售商品不能直接改回在售(BUG-004 回归)")
    void soldGoodsCannotBeRelistedDirectly() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "回滚状态测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");
        createOrder(buyerToken, goodsId);

        given().contentType(ContentType.JSON).header("Authorization", "Bearer " + sellerToken)
                .body(Collections.singletonMap("status", 1))
                .when().put("/api/goods/" + goodsId + "/status")
                .then().statusCode(200)
                .body("code", not(equalTo(200)))
                .body("message", containsString("不能直接改回在售"));
    }

    @Test
    @DisplayName("他人不能查看订单详情 -> 403")
    void otherUserCannotViewOrder() {
        String sellerToken = registerAndLogin(uniqueName("s"), "123456");
        long goodsId = publishGoods(sellerToken, "越权测试-" + System.currentTimeMillis());
        String buyerToken = registerAndLogin(uniqueName("b"), "123456");
        String otherToken = registerAndLogin(uniqueName("o"), "123456");
        Object orderId = createOrder(buyerToken, goodsId);

        given().header("Authorization", "Bearer " + otherToken)
                .when().get("/api/orders/" + orderId)
                .then().statusCode(200)
                .body("code", equalTo(403));
    }
}
