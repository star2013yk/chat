package com.chat.openai.base;

import com.chat.common.BadRequestException;
import com.chat.model.AiModel;
import com.chat.model.response.AiModelConfig;
import com.chat.openai.model.DefaultModelSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 准备 OpenAI 兼容客户端。普通对话的模型和配置只从 Redis 读取。 */
@Service
@RequiredArgsConstructor
public class DefaultOpenAiService {

    private final DefaultModelStore store;
    private final ChatClientFactory clients;

    /** 用 Redis 里的默认模型和配置取出客户端。 */
    public ChatClient client() {
        DefaultModelSnapshot snapshot = store.load();
        if (snapshot == null) {
            throw new BadRequestException("还没有默认模型，请先在模型管理里设置");
        }
        return client(toModel(snapshot), toConfig(snapshot));
    }

    /** 用指定模型和配置取出客户端。配置没变时复用已有实例。 */
    public ChatClient client(AiModel model, AiModelConfig config) {
        return clients.of(model, config);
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

    private static AiModelConfig toConfig(DefaultModelSnapshot snapshot) {
        LocalDateTime savedAt = LocalDateTime.parse(snapshot.savedAt());
        return new AiModelConfig(
                snapshot.configId(),
                snapshot.modelId(),
                snapshot.name(),
                "默认",
                snapshot.systemPrompt(),
                snapshot.temperature(),
                snapshot.topP(),
                snapshot.maxTokens(),
                true,
                true,
                savedAt,
                savedAt);
    }
}
