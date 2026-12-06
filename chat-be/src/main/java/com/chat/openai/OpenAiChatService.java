package com.chat.openai;

import com.chat.model.AiModel;
import com.chat.openai.model.OpenAiCompletion;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.ChatTurn;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/** 按数据库里的模型地址、密钥和采样配置调用 OpenAI 兼容接口。 */
@Service
@RequiredArgsConstructor
public class OpenAiChatService {

    private final ChatClientFactory clients;

    /** 用指定模型和配置完成一次补全，返回模型原文和用量。系统提示词用客户端上的默认值。 */
    public OpenAiCompletion complete(AiModel model, AiModelConfig config, List<ChatTurn> turns) {
        return invoke(clients.of(model, config).prompt().messages(ChatMessages.from(turns)));
    }

    /** 用调用方给定的系统提示词做单轮补全，覆盖配置表里的系统提示词。 */
    public OpenAiCompletion complete(AiModel model, AiModelConfig config, String system, String user) {
        return invoke(clients.of(model, config).prompt().system(system).user(user));
    }

    private OpenAiCompletion invoke(ChatClient.ChatClientRequestSpec spec) {
        long started = System.nanoTime();
        ChatResponse response = spec.call().chatResponse();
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

    public static String normalizeBaseUrl(String baseUrl) {
        return ChatClientFactory.normalizeBaseUrl(baseUrl);
    }

    private static int tokens(Integer value) {
        return value == null ? 0 : value;
    }
}
