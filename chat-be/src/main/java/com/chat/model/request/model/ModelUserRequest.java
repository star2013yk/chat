package com.chat.model.request.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "用尚未保存的模型信息做一次连通性测试")
public record ModelUserRequest(
        @Schema(description = "要测试的模型信息", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写模型信息")
        @Valid
        AiModelRequest model,
        @Schema(description = "发给模型的测试内容", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请输入测试信息")
        String message) {
}
