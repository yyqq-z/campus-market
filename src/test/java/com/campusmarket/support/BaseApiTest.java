package com.campusmarket.support;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static io.restassured.RestAssured.given;

/**
 * 接口自动化测试基类:
 * - RANDOM_PORT 启动真实容器, RestAssured 发真实 HTTP 请求
 * - test profile: 独立库 campus_market_test + Redis 15 号库
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class BaseApiTest {

    @LocalServerPort
    protected int port;

    @BeforeEach
    void setUpRestAssured() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    /**
     * 生成唯一用户名, 避免测试数据互相冲突。
     * 注意: 用户名校验规则为 3-20 位, 所以这里控制总长度不超过 20 (prefix<=6 + '_' + 8位时间 + 3位随机)
     */
    protected static String uniqueName(String prefix) {
        String p = prefix.length() > 6 ? prefix.substring(0, 6) : prefix;
        long ts = System.currentTimeMillis() % 100000000L;
        int rnd = ThreadLocalRandom.current().nextInt(100, 1000);
        return p + "_" + ts + rnd;
    }

    /** 注册新用户并返回 JWT */
    protected String registerAndLogin(String username, String password) {
        Map<String, Object> reg = new HashMap<>();
        reg.put("username", username);
        reg.put("password", password);
        reg.put("nickname", username);
        given().contentType(ContentType.JSON).body(reg)
                .when().post("/api/user/register")
                .then().statusCode(200);
        return login(username, password);
    }

    /** 登录返回 JWT */
    protected String login(String username, String password) {
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", password);
        return given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/login")
                .then().statusCode(200)
                .extract().path("data.token");
    }

    /** 发布一个在售商品, 返回商品 id */
    protected long publishGoods(String token, String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("description", "auto test");
        body.put("price", 99.9);
        body.put("originalPrice", 199.9);
        body.put("categoryId", 1);
        Number id = given().contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + token)
                .body(body)
                .when().post("/api/goods")
                .then().statusCode(200)
                .body("code", org.hamcrest.Matchers.equalTo(200))
                .extract().path("data.id");
        return id.longValue();
    }
}
