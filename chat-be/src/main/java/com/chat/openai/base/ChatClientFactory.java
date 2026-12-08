package com.chat.openai.base;

import com.chat.common.StringUtil;
import com.chat.model.AiModel;
import com.chat.model.response.model.AiModelConfig;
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
 * 模型客户端工厂。模型必传，配置可以没有。
 *
 * <p>为什么采样参数和连接信息放进同一份 options：Spring AI 2.0 的模型层不把请求 options
 * 和自己拆开的字段合并，只要请求带了 options 就整体替换。ChatClient 内部持有 HTTP 连接池，
 * 构建昂贵，按“模型 + 配置”复用。
 *
 * <p>失效靠 updated_at：改模型或改配置都会让对应行的时间戳变化，下一次调用自然重建。
 * systemPrompt 先留在构建参数上，当前调用方传空，后面再接真正的提示词来源。
 */
@Slf4j
@Component
public class ChatClientFactory {

    /** 完整的补全接口段，用户可能直接把 curl 的地址粘进来 */
    private static final Pattern COMPLETIONS_PATH = Pattern.compile("/(chat/)?completions$");
    /** 已经带版本段的根地址，例如 /v1、/v2、/v1beta */
    private static final Pattern VERSION_SEGMENT = Pattern.compile("/v\\d+[^/]*$", Pattern.CASE_INSENSITIVE);

    private record CacheKey(long modelId, Long configId) {}

    private record Cached(LocalDateTime modelVersion, LocalDateTime configVersion,
                          String systemPrompt, ChatClient client) {}

    private final Map<CacheKey, Cached> clients = new ConcurrentHashMap<>();

    /**
     * 取一次对话用的客户端。模型必传；配置为空时只用模型上的连接信息。
     * systemPrompt 有内容时写成默认系统提示词，为空则不设置。
     */
    public ChatClient of(AiModel model, AiModelConfig config, String systemPrompt) {
        // 还没入库的模型或配置没有主键，例如弹窗里的连通性测试，不进缓存
        if (model.id() == null || (config != null && config.id() == null)) {
            return build(model, config, systemPrompt);
        }
        CacheKey key = new CacheKey(model.id(), config == null ? null : config.id());
        LocalDateTime configVersion = config == null ? null : config.updatedAt();
        Cached cached = clients.get(key);
        if (cached != null
                && Objects.equals(cached.modelVersion(), model.updatedAt())
                && Objects.equals(cached.configVersion(), configVersion)
                && Objects.equals(cached.systemPrompt(), systemPrompt)) {
            return cached.client();
        }
        ChatClient client = build(model, config, systemPrompt);
        clients.put(key, new Cached(model.updatedAt(), configVersion, systemPrompt, client));
        return client;
    }

    /** 删除模型时调用，把用过这个模型的客户端清掉。 */
    public void evictModel(long modelId) {
        clients.keySet().removeIf(key -> key.modelId() == modelId);
    }

    private ChatClient build(AiModel model, AiModelConfig config, String systemPrompt) {
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .apiKey(model.apiKey())
                .baseUrl(normalizeBaseUrl(model.baseUrl()))
                .model(model.modelCode())
                .timeout(timeoutOf(model))
                .maxRetries(0)
                .streamUsage(true);

        if (config != null) {
            options.temperature(config.temperature());
            if (config.topP() != null) {
                options.topP(config.topP());
            }
            if (config.maxTokens() != null) {
                options.maxTokens(config.maxTokens());
            }
        }

        ChatClient.Builder client = ChatClient.builder(
                OpenAiChatModel.builder().options(options.build()).build());
        if (StringUtil.hasText(systemPrompt)) {
            client = client.defaultSystem(systemPrompt);
        }
        log.info("构建模型客户端: model={}, configId={}", model.modelCode(), config == null ? null : config.id());
        return client.build();
    }

    private static Duration timeoutOf(AiModel model) {
        int seconds = model.timeoutSeconds() == null || model.timeoutSeconds() < 1 ? 120 : model.timeoutSeconds();
        return Duration.ofSeconds(seconds);
    }

    /** 根地址或完整的 /chat/completions 地址，都归一化成 SDK 需要的形式。 */
    public static String normalizeBaseUrl(String baseUrl) {
        String value = StringUtil.stripTrailingSlashes(baseUrl.trim());
        value = StringUtil.stripTrailingSlashes(COMPLETIONS_PATH.matcher(value).replaceFirst(""));
        if (!VERSION_SEGMENT.matcher(value).find()) {
            value = value + "/v1";
        }
        return value;
    }

}
