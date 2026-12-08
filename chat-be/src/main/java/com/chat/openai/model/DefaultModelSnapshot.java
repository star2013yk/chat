package com.chat.openai.model;

/** Redis 里保存的默认模型。普通对话只读这一份，不含配置。 */
public record DefaultModelSnapshot(
        long modelId,
        String name,
        String modelCode,
        String baseUrl,
        String apiKey,
        Integer timeoutSeconds,
        String savedAt) {
}
