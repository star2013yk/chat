package com.chat.model.response.talk;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "对话回复")
public record ChatReply(
        @Schema(description = "回复内容") String reply,
        @Schema(description = "提问 token 数") int promptTokens,
        @Schema(description = "回复 token 数") int completionTokens,
        @Schema(description = "响应耗时，单位毫秒") long elapsedMs) {
}
