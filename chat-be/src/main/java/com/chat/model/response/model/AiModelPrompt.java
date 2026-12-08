package com.chat.model.response.model;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "系统提示词")
public record AiModelPrompt(
        @Schema(description = "主键") Long id,
        @Schema(description = "提示词名称") String name,
        @Schema(description = "系统提示词内容") String promptContext,
        @Schema(description = "创建时间") LocalDateTime createdAt,
        @Schema(description = "更新时间") LocalDateTime updatedAt) {
}
