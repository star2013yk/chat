package com.chat.model;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "大模型")
public record AiModel(
        @Schema(description = "主键", accessMode = Schema.AccessMode.READ_ONLY) Long id,
        @Schema(description = "显示名称", maxLength = 64) String name,
        @Schema(description = "调用时使用的模型名", maxLength = 128) String modelCode,
        @Schema(description = "OpenAI 兼容地址，根地址或完整的 /chat/completions 地址均可", maxLength = 255) String baseUrl,
        @Schema(description = "接口密钥", maxLength = 255) String apiKey,
        @Schema(description = "采样温度", minimum = "0", maximum = "2", example = "0.7") double temperature,
        @Schema(description = "上下文窗口大小", example = "32768") Integer contextWindow,
        @Schema(description = "请求超时秒数", example = "120") Integer timeoutSeconds,
        @Schema(description = "是否启用") boolean enabled,
        @Schema(description = "备注", maxLength = 255) String remark,
        @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY) LocalDateTime createdAt,
        @Schema(description = "更新时间", accessMode = Schema.AccessMode.READ_ONLY) LocalDateTime updatedAt) {
}
