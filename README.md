# 科研申报与评审平台（research-grant-platform）

独立设计与实现的 Java 后端项目，面向高校科研项目与成果的申报、审核与留痕场景。

## 技术栈

Java 17 · Spring Boot 3.4.5 · MyBatis-Plus 3.5.18 · MySQL 8 · Redis 7 · JJWT · Springdoc OpenAPI · EasyExcel

## 模块结构

| 模块 | 说明 |
|---|---|
| `grant-common` | 公共底座：实体、Mapper、Service、JWT、拦截器、AOP、统一返回与异常 |
| `grant-app`（8080） | 教师端：登录、个人中心、项目/论文/专利申报 |
| `grant-admin`（8081） | 管理端：审核工作台、账号、组织、字典、统计、操作日志 |

## 核心设计

- **JWT 只放 uid，权限与会话放 Redis**：支持角色即时切换、即时失效
- **通用申报审核引擎**：状态机白名单 + `@Version` 乐观锁 + 幂等提交 + 行级数据权限 + 只读审核记录
- **精确权限校验**：`Set.contains` 精确匹配，避免子串匹配越权
- **操作日志 AOP**：`@Order(0)` 最外层、脱敏、异步落库、失败不影响业务
- **附件与人员解耦**：独立关联表 + PDF 魔数校验；合一人员子表支持顺序调整

## 快速开始

```bash
# 1. 建库：在 IDEA Database 窗口执行 sql/01_init.sql
# 2. 配置：复制 .env.example 为 .env 并填入本机 DB / Redis / JWT 密钥
# 3. 编译与启动
mvn clean package -DskipTests
mvn spring-boot:run -pl grant-app
mvn spring-boot:run -pl grant-admin
```

Swagger：`http://127.0.0.1:8080/GrantApp/swagger-ui/index.html`

## 范围说明

实现纵向项目、论文、专利三类代表性申报业务，验证通用审核底座；需求中的其余成果类型、财务接口对接、统一身份认证等不在本项目范围内。

> 本项目为独立学习实现，未使用任何第三方私有仓库源码。
