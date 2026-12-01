# chat

AI相关学习项目

```text
chat
├── chat-be     Spring Boot 后端
└── chat-fe     Vue 3 前端
```

## 版本

| 组件          | 版本     | 位置        |
| ----------- | ------ | --------- |
| Spring Boot | 4.1.0  | `chat-be` |
| Spring AI   | 2.0.0  | `chat-be` |
| MyBatis-Plus | 3.5.19 | `chat-be` |
| Java        | 21     | `chat-be` |
| Vue         | 3.5    | `chat-fe` |
| Vue Router  | 5      | `chat-fe` |
| Pinia       | 4      | `chat-fe` |
| Vite        | 8      | `chat-fe` |

## JDK 与 Maven

| 项          | 路径                                 |
| ---------- | ---------------------------------- |
| JDK        | Zulu21.30+15-CA                    |
| Maven 安装目录 | /Users/star2013/apache-maven-3.6.3 |
| 本地仓库       | /Users/star2013/repo               |

## 模型

默认接本机 LM Studio 的 OpenAI 兼容接口。当前已加载的模型是 `qwen3-8b`，服务地址 `http://127.0.0.1:1234`。

模型参数不放在配置文件里，而是存在数据库：`ai_model` 存模型的地址、密钥、模型名、温度和超时，`ai_model_config` 存可选的核采样、最大 token 和系统提示词；每次对话按请求选中的模型和配置即时构建客户端。

- 建表脚本：`chat-be/src/main/resources/db/ai_model.sql`
- 维护方式：`/api/admin/models` 和 `/api/admin/model-configs` 接口，或直接改表
- 地址末尾写不写 `/v1` 都可以，缺少时由后端自动补上

因此 `application*.yml` 中没有任何 `spring.ai.*` 配置，也不需要 `OPENAI_*` 环境变量。

## 启动

先起后端,默认端口 `8080`。

- 健康检查：`GET http://localhost:8080/actuator/health`
- 启用模型：`GET http://localhost:8080/api/models/enabled`
- 对话：`POST http://localhost:8080/api/chat`，请求体带上选中的模型和完整历史，例如 `{"modelId":1,"messages":[{"role":"user","content":"你好"}]}`
- 大模型管理：`GET /api/admin/models?current=1&size=10&name=&modelCode=&enabled=`，返回 `records`、`current`、`size`、`total`，并支持新增、修改、删除

再起前端，在 `chat-fe` 目录执行：

```bash
npm install
npm run dev
```

开发服务器端口 `5173`，`/api` 代理到 `http://localhost:8080`。后端已放行 `http://localhost:5173` 和 `http://127.0.0.1:5173`。

## 目录

```text
chat-be
├── pom.xml
└── src
    ├── main
    │   ├── java/com/chat
    │   │   ├── ChatBeApplication.java
    │   │   ├── common       统一错误响应、分页参数与结果
    │   │   ├── config       跨域、MyBatis-Plus 分页插件
    │   │   ├── controller   对话、模型管理、模型配置管理接口
    │   │   ├── mapper       ai_model、ai_model_config 两张表的 Mapper
    │   │   ├── model        entity 表映射、request 入参、response 出参
    │   │   └── service      按表里的模型配置临时构建客户端完成对话，以及两张表的增删改查
    │   └── resources
    │       ├── application.yml           通用配置，默认激活 local
    │       ├── application-local.yml     本地数据源，不进版本库
    │       ├── application-test.yml      测试用假配置
    │       └── db/ai_model.sql           建表脚本
    └── test/java/com/chat
        ├── be/ChatBeApplicationTests.java   上下文加载
        └── service/ChatServiceTest.java     地址拼接规则、ChatModel 构建

chat-fe
├── index.html
├── vite.config.js      端口 5173，/api 代理到 8080
└── src
    ├── api             请求后端
    ├── layouts         管理后台布局
    ├── router          对话页与管理后台路由
    ├── stores          对话状态
    ├── styles          全局样式
    ├── views           对话、模型管理、模型配置页面
    ├── App.vue
    ├── main.js
    └── theme.js        Naive UI 主题覆盖
```
