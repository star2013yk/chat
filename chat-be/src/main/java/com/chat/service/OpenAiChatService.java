package com.chat.service;

import com.chat.model.AiModel;
import com.chat.model.OpenAiCompletion;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.ChatTurn;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** 按数据库里的模型地址、密钥和采样配置调用 OpenAI 兼容接口。 */
@Service
public class OpenAiChatService {

    /** 完整的补全接口段，用户可能直接把 curl 的地址粘进来 */
    private static final Pattern COMPLETIONS_PATH = Pattern.compile("/(chat/)?completions$");
    /** 已经带版本段的根地址，例如 /v1、/v2、/v1beta */
    private static final Pattern VERSION_SEGMENT = Pattern.compile("/v\\d+[^/]*$", Pattern.CASE_INSENSITIVE);

    /** 用指定模型和配置完成一次补全，返回模型原文和用量。 */
    public OpenAiCompletion complete(AiModel model, AiModelConfig config, List<ChatTurn> turns) {
        List<Message> history = new ArrayList<>();
        for (ChatTurn turn : turns) {
            if ("assistant".equals(turn.role())) {
                history.add(new AssistantMessage(turn.content()));
            } else {
                history.add(new UserMessage(turn.content()));
            }
        }

        long started = System.nanoTime();
        var spec = client(model, config).prompt();
        // 配置了系统提示词时才写入，空提示词不覆盖模型默认行为
        if (config.systemPrompt() != null && !config.systemPrompt().isBlank()) {
            spec = spec.system(config.systemPrompt());
        }
        ChatResponse response = spec.messages(history).call().chatResponse();
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        String text = "";
        if (response != null && response.getResult() != null && response.getResult().getOutput() != null) {
            text = response.getResult().getOutput().getText();
        }
        Usage usage = response == null ? null : response.getMetadata().getUsage();
        return new OpenAiCompletion(
                text == null ? "" : text,
                tokens(usage == null ? null : usage.getPromptTokens()),
                tokens(usage == null ? null : usage.getCompletionTokens()),
                elapsedMs);
    }

    /** 用数据库里的模型地址、密钥和采样配置创建一个只服务本次调用的客户端。 */
    private ChatClient client(AiModel model, AiModelConfig config) {
        // 超时由底层 SDK 控制，不重试，避免一次对话长时间挂住
        int timeoutSeconds = model.timeoutSeconds() == null || model.timeoutSeconds() < 1 ? 120 : model.timeoutSeconds();
        // 连接信息和采样参数都放进 options，ChatModel 会据此自建底层客户端
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder();
        options.model(model.modelCode());
        options.temperature(model.temperature());
        options.apiKey(model.apiKey());
        options.baseUrl(normalizeBaseUrl(model.baseUrl()));
        options.timeout(Duration.ofSeconds(timeoutSeconds));
        options.maxRetries(0);
        if (config.topP() != null) {
            options.topP(config.topP());
        }
        if (config.maxTokens() != null) {
            options.maxTokens(config.maxTokens());
        }
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .options(options.build())
                .build();
        return ChatClient.create(chatModel);
    }

    static String normalizeBaseUrl(String baseUrl) {
        String value = stripTrailingSlashes(baseUrl.trim());
        // 直接粘了完整补全地址（…/v1/chat/completions）时，先去掉接口段只留根地址，
        // 否则 SDK 会再拼一次 /chat/completions 导致 404
        value = stripTrailingSlashes(COMPLETIONS_PATH.matcher(value).replaceFirst(""));
        // openai-java SDK 直接用 baseUrl 拼 /chat/completions，版本段需要我们自己补上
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

    private static int tokens(Integer value) {
        return value == null ? 0 : value;
    }
}
