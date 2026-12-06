package com.chat.openai.base;

import com.chat.model.AiModel;
import com.chat.model.response.AiModelConfig;
import com.chat.openai.model.DefaultModelSnapshot;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** 默认模型和配置的 Redis 读写。键里只放调用所需字段。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultModelStore {

    static final String KEY = "chat:default-model";

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final StringRedisTemplate redis;

    public void save(AiModel model, AiModelConfig config) {
        DefaultModelSnapshot snapshot = new DefaultModelSnapshot(
                model.id(),
                model.name(),
                model.modelCode(),
                model.baseUrl(),
                model.apiKey(),
                model.timeoutSeconds(),
                config.id(),
                config.systemPrompt(),
                config.temperature(),
                config.topP(),
                config.maxTokens(),
                LocalDateTime.now().withNano(0).toString());
        try {
            redis.opsForValue().set(KEY, JSON.writeValueAsString(snapshot));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("默认模型写入 Redis 失败", exception);
        }
    }

    public DefaultModelSnapshot load() {
        String raw = redis.opsForValue().get(KEY);
        log.info("从 Redis 读取默认模型: {}", raw);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return JSON.readValue(raw, DefaultModelSnapshot.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("默认模型读取 Redis 失败", exception);
        }
    }
}
