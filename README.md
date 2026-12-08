# chat

AI 相关学习项目。前端选模型和调用参数，后端按数据库里的记录临时构建 OpenAI 兼容客户端。

```text
chat
├── chat-be     Spring Boot 后端
└── chat-fe     Vue 3 前端
```

## 版本

| 组件 | 版本 | 位置 |
| --- | --- | --- |
| Spring Boot | 4.1.0 | `chat-be` |
| Spring AI | 2.0.0 | `chat-be` |
| MyBatis-Plus | 3.5.19 | `chat-be` |
| Java | 21 | `chat-be` |
| Vue | 3.5 | `chat-fe` |
| Vue Router | 5 | `chat-fe` |
| Pinia | 4 | `chat-fe` |
| Element Plus | 2.14 | `chat-fe` |
| Vite | 8 | `chat-fe` |

## 模型

对接 OpenAI 兼容接口，例如本机 LM Studio。地址、密钥、模型名和超时存在 `ai_model`，不写进 `application*.yml`，也不需要 `spring.ai.*` 或 `OPENAI_*`。

三张表各管一块：

| 表 | 内容 |
| --- | --- |
| `ai_model` | 连接信息、启用状态、是否默认模型 |
| `ai_model_config` | 采样温度、核采样、最大 token。与模型无关，对话可以不选 |
| `ai_model_prompt` | 系统提示词的名称和正文。对话只传主键，由后端查出正文 |

建库执行 `chat-be/src/main/resources/db/ai_model.sql`。已有库的变更脚本也在这个目录，按文件名顺序自己执行。

地址末尾写不写 `/v1` 都可以，缺少时由后端补上。默认模型只把模型信息写入 Redis，普通对话读这份缓存。一次性回答和流式回答按请求里的模型、配置和提示词构建客户端。

## 页面

| 路径 | 作用 |
| --- | --- |
| `/` | 一次性回答 |
| `/stream` | 流式回答 |
| `/talk` | 普通对话，使用 Redis 里的默认模型 |
| `/admin/models` | 模型信息 |
| `/admin/model-configs` | 模型配置 |
| `/admin/model-prompts` | 系统提示词 |
| `/admin/redis-cache` | 查看 Redis 中的默认模型 |

## 接口

- 健康检查：`GET http://localhost:8080/actuator/health`
- 对话页模型：`GET /api/models?summary=true`
- 对话页配置：`GET /api/model-configs?summary=true`
- 对话页提示词：`GET /api/model-prompts?summary=true`
- 一次性回答：`POST /api/chats`，例如 `{"modelId":1,"configId":1,"promptId":1,"messages":[{"role":"user","content":"你好"}]}`。`configId` 和 `promptId` 可以不传
- 流式回答：`POST /api/chats/streams`，请求体与一次性回答相同，响应是 `text/event-stream`
- 普通对话：`POST /api/talks`，请求体只有 `messages`
- 默认模型：`GET /api/default`，未设置时返回 204；`PUT /api/default/{id}` 把该模型写入 Redis
- 管理页分页：`GET /api/models`、`GET /api/model-configs`、`GET /api/model-prompts`，查询参数 `current`、`size`，返回 `records`、`current`、`size`、`total`

## 启动

先起后端，默认端口 `8080`。再在 `chat-fe` 目录执行：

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
    │   │   ├── common            统一错误响应、分页、字符串工具
    │   │   ├── config            跨域、MyBatis-Plus 分页插件
    │   │   ├── controller/model  模型、配置、提示词、默认模型、连通性测试
    │   │   ├── controller/talk   一次性回答、流式回答、普通对话
    │   │   ├── mapper            ai_model、ai_model_config、ai_model_prompt
    │   │   ├── model             表映射、入参、出参；talk 与 model 分开放
    │   │   ├── openai            补全、流式输出、客户端工厂
    │   │   └── service           model 管模型和 Redis，talk 管对话
    │   └── resources
    │       ├── application.yml           通用配置，默认激活 local
    │       ├── application-local.yml     本地数据源和 Redis，不进版本库
    │       ├── application-test.yml      测试用假配置
    │       └── db                        建表脚本和后续变更脚本
    └── test/java/com/chat
        ├── be/ChatBeApplicationTests.java
        ├── service/ChatServiceTest.java
        └── service/ThinkTagFilterTest.java

chat-fe
├── index.html
├── vite.config.js      端口 5173，/api 代理到 8080
└── src
    ├── api             请求后端
    ├── layouts         对话壳和管理后台布局
    ├── router          对话页与管理后台路由
    ├── stores          一次性回答和流式回答的状态
    ├── styles          全局样式
    ├── views           对话、模型、配置、提示词、Redis 缓存
    ├── App.vue
    └── main.js
```
