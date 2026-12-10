package com.chat.openai;

import com.chat.model.AiModel;
import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.talk.ChatTurn;
import com.chat.service.model.DefaultOpenAiService;
import com.chat.openai.model.ChatStreamEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;

/** 流式对话。正文按增量推送，用量和耗时在结束事件里一次性给出。 */
@Service
@RequiredArgsConstructor
public class OpenAiChatFlowService {

    private final DefaultOpenAiService clients;

    /** 用已经取好的模型订阅输出，转成前端可以逐段渲染的事件流。配置和系统提示词都可以没有。 */
    public Flux<ChatStreamEvent> stream(AiModel model, AiModelConfig config, String systemPrompt, List<ChatTurn> turns) {
        // 这里只组装流，真正请求模型发生在调用方订阅之后。
        Flux<ChatResponse> responses = clients.client(model, config, systemPrompt)
                .prompt()
                .messages(ChatMessages.from(turns))
                .stream()
                .chatResponse();
        // defer 让计时从订阅开始，而不是从创建这条流开始
        return Flux.defer(() -> toEvents(responses));
    }

    /** 把模型的增量块收成 delta，流结束时补一条 done；调用失败时改成 error，避免连接中断后前端无提示。 */
    private Flux<ChatStreamEvent> toEvents(Flux<ChatResponse> responses) {
        long started = System.nanoTime();
        // 思考过程可能被拆进多个增量里，过滤器负责把完整的 think 标签挡在页面外
        ThinkTagFilter filter = new ThinkTagFilter();
        // concatMap 按到达顺序处理，用量用数组记下最后一次非空值
        int[] promptTokens = {0};
        int[] completionTokens = {0};
        return responses.concatMap(response -> {
                    remember(response.getMetadata().getUsage(), promptTokens, completionTokens);
                    String visible = filter.accept(chunkText(response));
                    // 还在思考标签里、或只收到半个标签时，这一段先不发给前端
                    if (visible.isEmpty()) {
                        return Flux.empty();
                    }
                    return Flux.just(ChatStreamEvent.delta(visible));
                })
                .concatWith(Flux.defer(() -> {
                    // 流已经结束，把没被判定成标签的尾巴吐出去，再附上用量和耗时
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

    /** 流式用量通常只在最后一个增量里才完整，中间块有值时就覆盖之前记下的数字。 */
    private static void remember(Usage usage, int[] promptTokens, int[] completionTokens) {
        if (usage == null) {
            return;
        }
        usage.getPromptTokens();
        promptTokens[0] = usage.getPromptTokens();
        usage.getCompletionTokens();
        completionTokens[0] = usage.getCompletionTokens();
    }

    /** 一个增量里的正文。没有输出时返回空串，交给过滤器决定要不要下发。 */
    private static String chunkText(ChatResponse response) {
        if (response == null || response.getResult() == null) {
            return "";
        } else {
            response.getResult();
        }
        String text = response.getResult().getOutput().getText();
        return text == null ? "" : text;
    }
}
