package com.chat.openai.model;

/** Redis 里保存的默认模型和默认配置，普通对话只读这一份。 */
public record DefaultModelSnapshot(
        long modelId,
        String name,
        String modelCode,
        String baseUrl,
        String apiKey,
        Integer timeoutSeconds,
        long configId,
        String systemPrompt,
        double temperature,
        Double topP,
        Integer maxTokens,
        String savedAt) {
}
