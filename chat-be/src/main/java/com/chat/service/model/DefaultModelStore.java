package com.chat.service.model;

import com.chat.model.AiModel;
import com.chat.openai.model.DefaultModelSnapshot;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** 默认模型的 Redis 读写。键里只放模型调用所需字段。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultModelStore {

    static final String KEY = "chat:default-model";

    /** 旧缓存里还有配置字段，读的时候丢掉，避免换结构后整条缓存失效。 */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final StringRedisTemplate redis;

    public void save(AiModel model) {
        DefaultModelSnapshot snapshot = new DefaultModelSnapshot(
                model.id(),
                model.name(),
                model.modelCode(),
                model.baseUrl(),
                model.apiKey(),
                model.timeoutSeconds(),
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
