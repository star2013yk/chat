package com.chat.openai.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "一次 OpenAI 兼容补全")
public record OpenAiCompletion(
        @Schema(description = "模型原文") String text,
        @Schema(description = "提问 token 数", example = "0") int promptTokens,
        @Schema(description = "回复 token 数", example = "0") int completionTokens,
        @Schema(description = "响应耗时，单位毫秒", example = "0") long elapsedMs) {
}
