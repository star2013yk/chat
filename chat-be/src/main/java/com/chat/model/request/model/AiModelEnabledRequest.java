package com.chat.model.request.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "修改模型启用状态")
public record AiModelEnabledRequest(
        @Schema(description = "是否启用", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择是否启用")
        Boolean enabled) {
}
