package com.chat.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "问题拆解请求")
public record DecomposeRequest(
        @Schema(description = "待拆解的问题", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请输入问题")
        String question,
        @Schema(description = "规划模型主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择规划模型")
        Long plannerModelId,
        @Schema(description = "规划模型配置主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择规划模型配置")
        Long plannerConfigId,
        @Schema(description = "执行模型主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择执行模型")
        Long executorModelId,
        @Schema(description = "执行模型配置主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择执行模型配置")
        Long executorConfigId) {
}
