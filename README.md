# 校园二手交易平台（campus-market）

基于 Spring Boot 的校园二手交易平台后端：学生可以发布/浏览二手商品、收藏、下单交易、评论；项目同时产出接口自动化测试、Postman 集合、JMeter 压测与测试文档。

## 技术栈

- **JDK 8** / Spring Boot 2.7.18 / Maven 3.9.16
- MyBatis-Plus 3.5.3.1（分页插件、逻辑删除、条件构造器）
- MySQL 8.0.41（6 张表，utf8mb4）
- Redis（StringRedisTemplate + JSON 缓存，带降级容错）
- JWT（jjwt 0.11.5）+ 自定义拦截器 `@PublicApi`
- BCrypt 密码加密（spring-security-crypto）
- springdoc-openapi（Swagger UI）、Lombok、JSR-303 参数校验
- 测试：JUnit 5 + RestAssured 4.5.1 + JMeter 5.6.3

## 功能模块

| 模块 | 主要能力 |
|---|---|
| 用户 | 注册（用户名唯一）、登录返回 JWT、查询当前用户、修改资料 |
| 分类 | 分类列表（公开接口） |
| 商品 | 发布、分页/分类/关键字/价格区间筛选与排序、详情（Redis 缓存 + 浏览量自增）、修改/删除/改状态（仅卖家） |
| 收藏 | 收藏（幂等）、取消收藏、我的收藏列表 |
| 订单 | 下单（乐观条件更新防超卖）、付款、确认完成、取消（恢复商品在售）、我的订单分页、详情 |
| 评论 | 发表评论、商品评论列表 |

**设计要点**：统一返回体 `Result` + 全局异常处理 + JSR-303 校验；商品详情缓存（缓存空值防穿透、双重检查+互斥锁防击穿、TTL 随机防雪崩）；订单 `@Transactional` + 状态机（0 待付款 → 1 待交易 → 2 已完成 / 3 已取消）；逻辑删除；复合索引 `idx_category_create(category_id, create_time)`。

## 目录结构

```
campus-market/
├── pom.xml
├── README.md
├── LICENSE
├── src/main/java/com/campusmarket/
│   ├── common/       Result / ResultCode / exception（全局异常）
│   ├── config/       WebMvc / MybatisPlus / Password / OpenApi / DataInitializer
│   ├── security/     JwtUtil / JwtInterceptor / UserContext / PublicApi
│   ├── entity/ mapper/ dto/ vo/ service/ controller/
│   └── CampusMarketApplication.java
├── src/main/resources/
│   ├── application.yml
│   └── db/schema.sql, data.sql
├── src/test/java/com/campusmarket/   （29 个接口自动化用例）
├── postman/                          （Postman 集合 + 环境）
├── jmeter/                           （JMeter 压测计划 + 结果）
└── docs/testing/                     （测试用例设计 / 缺陷记录 / 测试报告）
```

## 快速开始

1. 准备环境：JDK 8、Maven、MySQL 8、Redis（本地可用 `D:\redis\start-redis.bat` 启动）。
2. 建库建表（数据库密码按本机修改 `application.yml`）：
   ```bash
   mysql -uroot -p < src/main/resources/db/schema.sql
   mysql -uroot -p < src/main/resources/db/data.sql
   ```
3. 启动：
   ```bash
   mvn spring-boot:run
   # 或打包： mvn -DskipTests package && java -jar target/campus-market-1.0.0.jar
   ```
4. 打开 Swagger：http://localhost:8080/swagger-ui.html

> 应用启动时 `DataInitializer` 会自动创建演示账号 `demo` / `seller` / `buyer`（密码都是 `123456`）并初始化 5 条示例商品。

## 主要接口

| 方法 | 路径 | 说明 | 是否需登录 |
|---|---|---|---|
| POST | /api/user/register | 注册 | 否 |
| POST | /api/user/login | 登录（返回 token） | 否 |
| GET | /api/user/me | 当前用户 | 是 |
| PUT | /api/user/profile | 修改资料 | 是 |
| GET | /api/category | 分类列表 | 否 |
| GET | /api/goods | 商品分页列表（筛选/排序） | 否 |
| GET | /api/goods/{id} | 商品详情（命中 Redis 缓存） | 否 |
| GET | /api/goods/mine | 我发布的商品 | 是 |
| POST | /api/goods | 发布商品 | 是 |
| PUT | /api/goods/{id} | 修改商品 | 是 |
| DELETE | /api/goods/{id} | 删除商品（逻辑删除） | 是 |
| PUT | /api/goods/{id}/status | 改状态（1 在售 / 2 已售 / 3 下架） | 是 |
| POST | /api/favorite/{goodsId} | 收藏 | 是 |
| DELETE | /api/favorite/{goodsId} | 取消收藏 | 是 |
| GET | /api/favorite | 我的收藏 | 是 |
| POST | /api/orders | 下单 | 是 |
| GET | /api/orders | 我的订单（role=buyer/seller） | 是 |
| POST | /api/orders/{id}/pay | 付款 | 是 |
| POST | /api/orders/{id}/complete | 确认完成 | 是 |
| POST | /api/orders/{id}/cancel | 取消订单 | 是 |
| POST | /api/comment | 发表评论 | 是 |
| GET | /api/comment/goods/{goodsId} | 商品评论列表 | 否 |

登录后请求头带上：`Authorization: Bearer <token>`。

## 测试

- **接口自动化**：`mvn test`（使用独立测试库 `campus_market_test` + Redis db15；共 29 个用例）。
- **Postman**：导入 `postman/campus-market.postman_collection.json` 与 `postman/campus-market.postman_environment.json`，先执行「登录」接口会自动写入 `token`。
- **JMeter**：`jmeter -n -t jmeter/campus-market.jmx -l jmeter_result.jtl -e -o jmeter-report`。
- **测试文档**：`docs/testing/` 下有测试用例设计、缺陷记录、测试报告及 JMeter HTML 报告。

## 环境备注

- 本机 `JAVA_HOME` 指向过 JDK17 时，执行 `mvn` 前请先设为 JDK8；`D:\maven\conf\settings.xml` 中不要写死 `maven.compiler.source/target`，编译版本交由 `pom.xml` 的 `java.version` 控制。

## License

[MIT](LICENSE) © 2026 yyqq-z
