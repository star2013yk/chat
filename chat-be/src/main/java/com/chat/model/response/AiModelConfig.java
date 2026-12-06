package com.chat.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "模型配置")
public record AiModelConfig(
        @Schema(description = "主键") Long id,
        @Schema(description = "关联模型主键") Long modelId,
        @Schema(description = "模型显示名称") String modelName,
        @Schema(description = "配置名称") String name,
        @Schema(description = "系统提示词") String systemPrompt,
        @Schema(description = "采样温度", minimum = "0", maximum = "2", example = "0.7") double temperature,
        @Schema(description = "核采样概率") Double topP,
        @Schema(description = "最大生成 token") Integer maxTokens,
        @Schema(description = "是否启用") Boolean enabled,
        @Schema(description = "是否默认配置") boolean defaulted,
        @Schema(description = "创建时间") LocalDateTime createdAt,
        @Schema(description = "更新时间") LocalDateTime updatedAt) {
}
