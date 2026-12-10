package com.chat.model.request.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "用尚未保存的模型配置，对一个已启用模型做一次调用")
public record ModelConfigUserRequest(
        @Schema(description = "已启用模型的主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择模型")
        Long modelId,
        @Schema(description = "要测试的模型配置", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写模型配置")
        @Valid
        AiModelConfigRequest config,
        @Schema(description = "发给模型的测试内容", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请输入测试信息")
        String message) {
}
