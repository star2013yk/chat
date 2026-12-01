package com.chat.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "已启用的模型配置")
public record EnabledModelConfig(
        @Schema(description = "主键") Long id,
        @Schema(description = "配置名称") String name,
        @Schema(description = "关联模型主键") Long modelId) {
}
