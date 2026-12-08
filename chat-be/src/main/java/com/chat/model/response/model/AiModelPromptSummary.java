package com.chat.model.response.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "系统提示词摘要")
public record AiModelPromptSummary(
        @Schema(description = "主键") Long id,
        @Schema(description = "提示词名称") String name) {
}
