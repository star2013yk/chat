# 3 OpenAI 使用

`chat-be` 不使用 Spring AI 的自动装配。模型地址、密钥和采样参数都在数据库里，每次对话按所选模型临时建一个客户端。依赖只要这两个：

- `spring-ai-openai`：OpenAI 兼容的 `OpenAiChatModel`
- `spring-ai-client-chat`：`ChatClient`，负责发提示词和读取结果

不要引入 `spring-ai-starter-model-openai`。那个 starter 会按配置文件创建一个全局模型，和「模型存在库里」的做法冲突。

## 调用链

控制器只认识 `ChatService`。查模型、校验配置都在 `ChatService`，真正打 OpenAI 兼容接口的代码在 `com.chat.openai`。

一次性回答：

```text
POST /api/chat
  -> ChatController.chat
  -> ChatService.reply
  -> OpenAiChatService.complete
```

流式回答：

```text
POST /api/chat/stream
  -> ChatController.stream
  -> ChatService.stream
  -> OpenAiChatFlowService.stream
  -> OpenAiChatService.stream
```

`ChatService.conversation` 会先确认：

- 模型存在且已启用
- 最后一条消息是用户输入
- 配置已启用，并且属于这个模型

通过之后才把 `AiModel`、`AiModelConfig` 和消息列表交给 OpenAI 层。

## 调用链实现

控制器不直接碰 OpenAI。一次性回答返回 JSON，流式回答拿到 `Flux` 后再用 `SseEmitter` 按段写出。下面只留调用路径，控制器里取消订阅、超时结束的处理没有贴进来。

```java
@PostMapping
public ChatReply chat(@Valid @RequestBody ChatRequest request) {
    return chatService.reply(request);
}

@PostMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter stream(@Valid @RequestBody ChatRequest request, HttpServletResponse response) {
    response.setHeader("Cache-Control", "no-cache");
    response.setHeader("X-Accel-Buffering", "no");
    SseEmitter emitter = new SseEmitter(Duration.ofMinutes(10).toMillis());
    var events = chatService.stream(request);
    Schedulers.boundedElastic().schedule(() -> events.subscribe(
            event -> emitter.send(SseEmitter.event().name(event.type()).data(event, MediaType.APPLICATION_JSON)),
            emitter::completeWithError,
            emitter::complete));
    return emitter;
}
```

`ChatService` 先取出这次对话要用的模型和配置，两条链路共用这一步，后面只是交给不同的 OpenAI 服务。

```java
private ChatConversation conversation(ChatRequest request) {
    AiModel model = modelService.require(request.modelId());
    if (!model.enabled()) {
        throw new BadRequestException("这个模型已停用");
    }
    List<ChatTurn> turns = request.messages();
    ChatTurn last = turns.get(turns.size() - 1);
    if (!"user".equals(last.role())) {
        throw new BadRequestException("最后一条消息必须是用户输入");
    }
    AiModelConfig config = configService.requireEnabled(request.configId());
    if (!model.id().equals(config.modelId())) {
        throw new BadRequestException("这个配置不属于所选模型");
    }
    return new ChatConversation(model, config, turns);
}

public ChatReply reply(ChatRequest request) {
    ChatConversation conversation = conversation(request);
    OpenAiCompletion completion = openAiChatService.complete(
            conversation.model(), conversation.config(), conversation.turns());
    return new ChatReply(
            stripThinking(completion.text()),
            completion.promptTokens(),
            completion.completionTokens(),
            completion.elapsedMs());
}

public Flux<ChatStreamEvent> stream(ChatRequest request) {
    ChatConversation conversation = conversation(request);
    return openAiChatFlowService.stream(conversation.model(), conversation.config(), conversation.turns());
}
```

`OpenAiChatService` 是唯一建客户端、发请求的地方。`complete` 等整段结果，`stream` 只返回还没订阅的增量流。

```java
public OpenAiCompletion complete(AiModel model, AiModelConfig config, List<ChatTurn> turns) {
    long started = System.nanoTime();
    ChatResponse response = prompt(model, config, turns, false).call().chatResponse();
    long elapsedMs = (System.nanoTime() - started) / 1_000_000;
    String text = "";
    if (response != null && response.getResult() != null && response.getResult().getOutput() != null) {
        text = response.getResult().getOutput().getText();
    }
    Usage usage = response == null ? null : response.getMetadata().getUsage();
    return new OpenAiCompletion(text == null ? "" : text,
            tokens(usage == null ? null : usage.getPromptTokens()),
            tokens(usage == null ? null : usage.getCompletionTokens()),
            elapsedMs);
}

public Flux<ChatResponse> stream(AiModel model, AiModelConfig config, List<ChatTurn> turns) {
    return prompt(model, config, turns, true).stream().chatResponse();
}

private ChatClient client(AiModel model, AiModelConfig config, boolean stream) {
    int timeoutSeconds = model.timeoutSeconds() == null || model.timeoutSeconds() < 1 ? 120 : model.timeoutSeconds();
    OpenAiChatOptions.Builder options = OpenAiChatOptions.builder();
    options.model(model.modelCode());
    options.temperature(model.temperature());
    options.apiKey(model.apiKey());
    options.baseUrl(normalizeBaseUrl(model.baseUrl()));
    options.timeout(Duration.ofSeconds(timeoutSeconds));
    options.maxRetries(0);
    if (stream) {
        options.streamUsage(true);
    }
    if (config.topP() != null) {
        options.topP(config.topP());
    }
    if (config.maxTokens() != null) {
        options.maxTokens(config.maxTokens());
    }
    return ChatClient.create(OpenAiChatModel.builder().options(options.build()).build());
}
```

`OpenAiChatFlowService` 不再查库，只把上面的增量流转成前端事件。`Flux.defer` 保证计时从订阅开始。

```java
public Flux<ChatStreamEvent> stream(AiModel model, AiModelConfig config, List<ChatTurn> turns) {
    Flux<ChatResponse> responses = openAiChatService.stream(model, config, turns);
    return Flux.defer(() -> toEvents(responses));
}

private Flux<ChatStreamEvent> toEvents(Flux<ChatResponse> responses) {
    long started = System.nanoTime();
    ThinkTagFilter filter = new ThinkTagFilter();
    int[] promptTokens = {0};
    int[] completionTokens = {0};
    return responses.concatMap(response -> {
                remember(response == null ? null : response.getMetadata().getUsage(), promptTokens, completionTokens);
                String visible = filter.accept(chunkText(response));
                if (visible.isEmpty()) {
                    return Flux.empty();
                }
                return Flux.just(ChatStreamEvent.delta(visible));
            })
            .concatWith(Flux.defer(() -> {
                String tail = filter.finish();
                long elapsedMs = (System.nanoTime() - started) / 1_000_000;
                ChatStreamEvent done = ChatStreamEvent.done(promptTokens[0], completionTokens[0], elapsedMs);
                if (tail.isEmpty()) {
                    return Flux.just(done);
                }
                return Flux.just(ChatStreamEvent.delta(tail), done);
            }))
            .onErrorResume(exception -> Flux.just(ChatStreamEvent.error(exception.getMessage())));
}
```

## 一次调用用哪些字段

`OpenAiChatService.client` 每次新建 `OpenAiChatOptions`，不复用上一次的客户端。

| 来源 | 字段 | 放进 options |
| --- | --- | --- |
| 模型 | `modelCode` | `model` |
| 模型 | `temperature` | `temperature` |
| 模型 | `apiKey` | `apiKey` |
| 模型 | `baseUrl` | `baseUrl`，先做地址整理 |
| 模型 | `timeoutSeconds` | `timeout`，缺省或小于 1 时按 120 秒 |
| 配置 | `systemPrompt` | 非空才调用 `prompt.system(...)` |
| 配置 | `topP` | 非空才设置 |
| 配置 | `maxTokens` | 非空才设置 |

另外固定 `maxRetries(0)`。失败就返回给调用方，不在 SDK 里自动重试，避免一次对话挂很久。

流式调用额外打开 `streamUsage(true)`，这样结束时才能拿到提问 token 和回复 token。一次性调用不需要这个开关。

消息角色只区分两类：`assistant` 转成 `AssistantMessage`，其余转成 `UserMessage`。

## 地址怎么整理

`normalizeBaseUrl` 给 openai-java 用。这个 SDK 会自己在根地址后面拼 `/chat/completions`。

- 去掉首尾空格和末尾的 `/`
- 如果粘进来的是完整接口，例如 `http://host/v1/chat/completions`，先去掉 `/chat/completions` 或 `/completions`，否则会拼成两次，接口 404
- 根地址没有版本段（`/v1`、`/v2`、`/v1beta` 这种）时，自动补上 `/v1`

所以库里既可以存 `http://127.0.0.1:1234`，也可以存带 `/v1` 的根地址，还可以直接存补全接口地址。

## 一次性回答

`OpenAiChatService.complete` 走 `prompt.call().chatResponse()`，等整段生成结束后再返回 `OpenAiCompletion`：

- `text`：模型原文，可能还带着 `<think>...</think>`
- `promptTokens`、`completionTokens`：用量缺失时按 0
- `elapsedMs`：这次调用的耗时

`ChatService.reply` 再去掉思考标签，空内容换成「模型没有返回内容」，对外是 `ChatReply`：`reply`、`promptTokens`、`completionTokens`、`elapsedMs`。

请求体：

```json
{
  "modelId": 1,
  "configId": 1,
  "messages": [
    { "role": "user", "content": "你好" }
  ]
}
```

`messages` 要带上完整历史，最后一条必须是 `user`。

## 流式回答

`OpenAiChatService.stream` 返回冷的 `Flux<ChatResponse>`。创建这条流的时候还不会请求模型，控制器订阅之后才开始。

`OpenAiChatFlowService` 把每个增量收成前端事件 `ChatStreamEvent`：

| type | 含义 | 主要字段 |
| --- | --- | --- |
| `delta` | 这一小段可见正文 | `text` |
| `done` | 流正常结束 | `promptTokens`、`completionTokens`、`elapsedMs` |
| `error` | 调用中途失败 | `message` |

处理顺序：

1. 按到达顺序读每个增量，记下最后一次非空的 token 用量。
2. `ThinkTagFilter` 丢掉完整的 `<think>...</think>`。标签被拆到多个增量里时先攒着，确认不是标签后再下发。
3. 流结束时把剩余的可见尾巴作为最后一条 `delta`，再发 `done`。耗时从订阅开始算。
4. 调用失败不把连接直接打断，改成一条 `error` 事件，前端还能把已经收到的字留在页面上。

控制器用 `SseEmitter` 按事件立刻写出，并带上 `Cache-Control: no-cache` 和 `X-Accel-Buffering: no`，避免代理把整段回复攒完再返回。异步超时在 `application.yml` 里是 10 分钟。客户端断开或超时时会取消订阅。

响应是 `text/event-stream`，每一段类似：

```text
event:delta
data:{"type":"delta","text":"你"}

event:done
data:{"type":"done","promptTokens":12,"completionTokens":20,"elapsedMs":840}
```

参数错误（模型停用、配置不属于该模型、最后一条不是用户消息）发生在订阅之前，仍然是普通 JSON 错误，不是 SSE。

## 代码位置

```text
com.chat.service.ChatService              校验模型与配置，选择一次性或流式
com.chat.openai.OpenAiChatService         建客户端、整理地址、发起补全
com.chat.openai.OpenAiChatFlowService     把流式结果收成 delta / done / error
com.chat.openai.ThinkTagFilter            流式过程中去掉 think 标签
com.chat.openai.model.OpenAiCompletion    一次性调用的原文和用量
com.chat.openai.model.ChatStreamEvent     流式事件
```
