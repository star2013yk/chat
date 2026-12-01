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
| Spring Boot | 3.5.15 | `chat-be` |
| Spring AI   | 1.1.8  | `chat-be` |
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

默认接本机 LM Studio 的 OpenAI 兼容接口。当前已加载的模型是 `qwen3-8b`，服务地址 `http://127.0.0.1:1234`。配置在 `chat-be/src/main/resources/application.yml`，通过环境变量覆盖：

| 变量 | 作用 | 默认 |
| --- | --- | --- |
| `OPENAI_API_KEY` | 模型密钥 | `lm-studio`，本地服务不校验 |
| `OPENAI_BASE_URL` | OpenAI 兼容接口根地址 | `http://127.0.0.1:1234` |
| `OPENAI_CHAT_MODEL` | 模型名 | `qwen3-8b` |

不要在地址末尾再加 `/v1`，客户端会自己拼接。换成本机其他已加载模型时，只改 `OPENAI_CHAT_MODEL`。

国内云端示例：

```bash
export OPENAI_API_KEY="你的密钥"
export OPENAI_BASE_URL="https://api.deepseek.com"
export OPENAI_CHAT_MODEL="deepseek-chat"
```

通义兼容模式的根地址一般是 `https://dashscope.aliyuncs.com/compatible-mode`。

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
└── src/main/java/com/chat/be
    ├── ChatBeApplication.java
    ├── config          跨域、MyBatis-Plus 分页
    ├── chat            对话
    ├── model           大模型增删改查，MyBatis-Plus
    └── common          统一错误响应

chat-fe
├── index.html
├── vite.config.js      端口 5173，/api 代理到 8080
└── src
    ├── api             请求后端
    ├── stores          对话状态
    ├── router
    └── views           页面
```
