package com.chat.openai;

import com.chat.model.AiModel;
import com.chat.model.response.AiModelConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 模型客户端工厂：一行"模型 + 配置"对应一个现成的 ChatClient。
 *
 * <p>为什么按配置缓存而不是按模型：Spring AI 2.0 的模型层不把请求 options 和自己拆开的字段合并，
 * 只要请求带了 options 就整体替换。所以采样参数必须和连接信息放进同一份 options，
 * 一份配置生成一个客户端最省心。ChatClient 内部持有 HTTP 连接池，构建昂贵，必须复用。
 *
 * <p>失效靠两张表的 updated_at：改模型（地址/密钥/超时）或改配置（温度/提示词）都会让
 * 对应行的时间戳变化，下一次调用自然重建，不需要重启也不需要手动刷新。
 */
@Slf4j
@Component
public class ChatClientFactory {

    /** 完整的补全接口段，用户可能直接把 curl 的地址粘进来 */
    private static final Pattern COMPLETIONS_PATH = Pattern.compile("/(chat/)?completions$");
    /** 已经带版本段的根地址，例如 /v1、/v2、/v1beta */
    private static final Pattern VERSION_SEGMENT = Pattern.compile("/v\\d+[^/]*$", Pattern.CASE_INSENSITIVE);

    private record Cached(long modelId, LocalDateTime modelVersion,
                          LocalDateTime configVersion, ChatClient client) {}

    private final Map<Long, Cached> clients = new ConcurrentHashMap<>();

    /** 取一次对话用的客户端，配置没变就复用，变了就重建。 */
    public ChatClient of(AiModel model, AiModelConfig config) {
        Cached cached = clients.get(config.id());
        // 两边的时间戳都没变才算命中；并发下最多重复构建一次，两个实例都能用
        if (cached != null
                && cached.modelId() == model.id()
                && Objects.equals(cached.modelVersion(), model.updatedAt())
                && Objects.equals(cached.configVersion(), config.updatedAt())) {
            return cached.client();
        }
        ChatClient client = build(model, config);
        clients.put(config.id(), new Cached(model.id(), model.updatedAt(), config.updatedAt(), client));
        return client;
    }

    /** 改完配置后可以顺手清掉，不清也行，下一次调用会因为 updated_at 变化自动重建。 */
    public void evict(long configId) {
        clients.remove(configId);
    }

    /** 删除模型时调用，把挂在它下面的配置客户端一起清掉。 */
    public void evictModel(long modelId) {
        clients.values().removeIf(cached -> cached.modelId() == modelId);
    }

    private ChatClient build(AiModel model, AiModelConfig config) {
        // 连接信息和采样参数放进同一份 options，避免分层后互相覆盖
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .apiKey(model.apiKey())
                .baseUrl(normalizeBaseUrl(model.baseUrl()))
                .model(model.modelCode())
                .timeout(timeoutOf(model))
                .maxRetries(0)     // 对话不重试，避免一次请求长时间挂住
                .streamUsage(true); // 流式也要用量统计，非流式请求不受影响

        options.temperature(config.temperature());
        if (config.topP() != null) {
            options.topP(config.topP());
        }
        if (config.maxTokens() != null) {
            options.maxTokens(config.maxTokens());
        }

        ChatClient.Builder client = ChatClient.builder(
                OpenAiChatModel.builder().options(options.build()).build());
        if (hasText(config.systemPrompt())) {
            // 写成默认提示词，调用方还可以在 prompt 上覆盖
            client = client.defaultSystem(config.systemPrompt());
        }
        log.info("构建模型客户端: configId={}, model={}", config.id(), model.modelCode());
        return client.build();
    }

    private static Duration timeoutOf(AiModel model) {
        int seconds = model.timeoutSeconds() == null || model.timeoutSeconds() < 1 ? 120 : model.timeoutSeconds();
        return Duration.ofSeconds(seconds);
    }

    /** 根地址或完整的 /chat/completions 地址，都归一化成 SDK 需要的形式。 */
    public static String normalizeBaseUrl(String baseUrl) {
        String value = stripTrailingSlashes(baseUrl.trim());
        // 直接粘了完整补全地址时先去掉接口段，否则 SDK 会再拼一次 /chat/completions 导致 404
        value = stripTrailingSlashes(COMPLETIONS_PATH.matcher(value).replaceFirst(""));
        // openai-java SDK 直接用 baseUrl 拼路径，版本段需要我们自己补
        if (!VERSION_SEGMENT.matcher(value).find()) {
            value = value + "/v1";
        }
        return value;
    }

    private static String stripTrailingSlashes(String value) {
        String trimmed = value;
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}