package com.chat.openai;

import com.chat.model.AiModel;
import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.talk.ChatTurn;
import com.chat.openai.base.ChatClientFactory;
import com.chat.service.model.DefaultOpenAiService;
import com.chat.openai.model.OpenAiCompletion;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/** 发起一次补全，并计算耗时和 token 用量。客户端由 {@link DefaultOpenAiService} 准备。 */
@Service
@RequiredArgsConstructor
public class OpenAiChatService {

    private final DefaultOpenAiService clients;

    /** 用指定模型完成一次补全。配置和系统提示词都可以没有。 */
    public OpenAiCompletion complete(AiModel model, AiModelConfig config, String systemPrompt, List<ChatTurn> turns) {
        return invoke(clients.client(model, config, systemPrompt).prompt().messages(ChatMessages.from(turns)));
    }

    private OpenAiCompletion invoke(ChatClient.ChatClientRequestSpec spec) {
        long started = System.nanoTime();
        ChatResponse response = spec.call().chatResponse();
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        String text = "";
        if (response != null && response.getResult() != null) {
            response.getResult();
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
