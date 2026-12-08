package com.chat.model.response.talk;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "一条对话消息")
public record ChatTurn(
        @Schema(description = "角色", allowableValues = {"user", "assistant"}, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "角色不能为空")
        @Pattern(regexp = "user|assistant", message = "角色只能是 user 或 assistant")
        String role,
        @Schema(description = "消息内容", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "消息不能为空")
        String content) {
}
