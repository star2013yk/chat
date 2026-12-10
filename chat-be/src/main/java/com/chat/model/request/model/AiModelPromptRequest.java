package com.chat.model.request.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "保存系统提示词")
public record AiModelPromptRequest(
        @Schema(description = "提示词名称", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "提示词名称不能为空")
        @Size(max = 64, message = "提示词名称不能超过 64 个字符")
        String name,
        @Schema(description = "系统提示词内容", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "系统提示词不能为空")
        @Size(max = 8000, message = "系统提示词不能超过 8000 个字符")
        String promptContext) {
}
