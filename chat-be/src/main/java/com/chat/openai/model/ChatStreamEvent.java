package com.chat.openai.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "流式对话事件")
public record ChatStreamEvent(
        @Schema(description = "事件类型", allowableValues = {"delta", "done", "error"}) String type,
        @Schema(description = "本次增量文本") String text,
        @Schema(description = "提问 token 数", example = "0") Integer promptTokens,
        @Schema(description = "回复 token 数", example = "0") Integer completionTokens,
        @Schema(description = "响应耗时，单位毫秒", example = "0") Long elapsedMs,
        @Schema(description = "失败原因") String message) {

    public static ChatStreamEvent delta(String text) {
        return new ChatStreamEvent("delta", text, null, null, null, null);
    }

    public static ChatStreamEvent done(int promptTokens, int completionTokens, long elapsedMs) {
        return new ChatStreamEvent("done", null, promptTokens, completionTokens, elapsedMs, null);
    }

    public static ChatStreamEvent error(String message) {
        String text = message == null || message.isBlank() ? "模型调用失败" : message;
        return new ChatStreamEvent("error", null, null, null, null, text);
    }
}
