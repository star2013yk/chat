package com.chat.service.model;

import com.chat.common.BadRequestException;
import com.chat.model.AiModel;
import com.chat.model.response.model.AiModelConfig;
import com.chat.openai.base.ChatClientFactory;
import com.chat.openai.model.DefaultModelSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 准备 OpenAI 兼容客户端。普通对话的模型只从 Redis 读取，不带配置。 */
@Service
@RequiredArgsConstructor
public class DefaultOpenAiService {

    private final DefaultModelStore store;
    private final ChatClientFactory clients;

    /** 用 Redis 里的默认模型取出客户端。没有配置，系统提示词留空。 */
    public ChatClient client() {
        DefaultModelSnapshot snapshot = store.load();
        if (snapshot == null) {
            throw new BadRequestException("还没有默认模型，请先在模型管理里设置");
        }
        return client(toModel(snapshot), null, null);
    }

    /**
     * 用指定模型取出客户端。配置和系统提示词都可以没有。
     * 模型和配置都没变时复用已有实例。
     */
    public ChatClient client(AiModel model, AiModelConfig config, String systemPrompt) {
        return clients.of(model, config, systemPrompt);
    }

    private static AiModel toModel(DefaultModelSnapshot snapshot) {
        LocalDateTime savedAt = LocalDateTime.parse(snapshot.savedAt());
        return new AiModel(
                snapshot.modelId(),
                snapshot.name(),
                snapshot.modelCode(),
                snapshot.baseUrl(),
                snapshot.apiKey(),
                null,
                snapshot.timeoutSeconds(),
                true,
                true,
                null,
                savedAt,
                savedAt);
    }
}
