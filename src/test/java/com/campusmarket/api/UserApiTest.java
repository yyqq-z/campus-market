package com.campusmarket.api;

import com.campusmarket.support.BaseApiTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@DisplayName("用户模块接口测试")
class UserApiTest extends BaseApiTest {

    @Test
    @DisplayName("注册成功")
    void registerSuccess() {
        String username = uniqueName("u");
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "123456");
        body.put("nickname", "测试用户");
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/register")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.username", equalTo(username))
                .body("data.id", notNullValue());
    }

    @Test
    @DisplayName("注册-用户名重复")
    void registerDuplicateUsername() {
        String username = uniqueName("dup");
        registerAndLogin(username, "123456");
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "123456");
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/register")
                .then().statusCode(200)
                .body("code", not(equalTo(200)))
                .body("message", containsString("用户名已存在"));
    }

    @Test
    @DisplayName("注册-用户名长度2(边界值, 合法范围3-20)")
    void registerUsernameTooShort() {
        Map<String, Object> body = new HashMap<>();
        body.put("username", "ab");
        body.put("password", "123456");
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/register")
                .then().statusCode(200)
                .body("code", equalTo(400));
    }

    @Test
    @DisplayName("注册-密码长度5(边界值, 合法范围6-20)")
    void registerPasswordTooShort() {
        Map<String, Object> body = new HashMap<>();
        body.put("username", uniqueName("pw"));
        body.put("password", "12345");
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/register")
                .then().statusCode(200)
                .body("code", equalTo(400));
    }

    @Test
    @DisplayName("登录成功返回 token")
    void loginSuccess() {
        String username = uniqueName("login");
        registerAndLogin(username, "123456");
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "123456");
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/login")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.token", not(emptyOrNullString()));
    }

    @Test
    @DisplayName("登录-密码错误")
    void loginWrongPassword() {
        Map<String, Object> body = new HashMap<>();
        body.put("username", "demo");
        body.put("password", "wrong-password");
        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/user/login")
                .then().statusCode(200)
                .body("code", not(equalTo(200)))
                .body("message", containsString("用户名或密码错误"));
    }

    @Test
    @DisplayName("未带 token 访问受保护接口 -> 401")
    void getMeWithoutToken() {
        given().when().get("/api/user/me")
                .then().statusCode(200)
                .body("code", equalTo(401));
    }

    @Test
    @DisplayName("带 token 获取当前用户信息")
    void getMeWithToken() {
        String username = uniqueName("me");
        String token = registerAndLogin(username, "123456");
        given().header("Authorization", "Bearer " + token)
                .when().get("/api/user/me")
                .then().statusCode(200)
                .body("code", equalTo(200))
                .body("data.username", equalTo(username));
    }
}
