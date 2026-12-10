package com.chat.model.response.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "已启用的模型")
public record EnabledModel(
        @Schema(description = "主键") Long id,
        @Schema(description = "显示名称") String name,
        @Schema(description = "调用时使用的模型名") String modelCode) {
}
