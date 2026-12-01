package com.chat.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "保存大模型")
public record AiModelRequest(
        @Schema(description = "显示名称", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "名称不能为空")
        @Size(max = 64, message = "名称不能超过 64 个字符")
        String name,
        @Schema(description = "调用时使用的模型名", maxLength = 128, example = "qwen3-8b", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "模型名不能为空")
        @Size(max = 128, message = "模型名不能超过 128 个字符")
        String modelCode,
        @Schema(description = "OpenAI 兼容根地址，不含末尾 /v1", maxLength = 255, example = "http://127.0.0.1:1234", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "接口地址不能为空")
        @Size(max = 255, message = "接口地址不能超过 255 个字符")
        String baseUrl,
        @Schema(description = "接口密钥", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "密钥不能为空")
        @Size(max = 255, message = "密钥不能超过 255 个字符")
        String apiKey,
        @Schema(description = "采样温度", minimum = "0", maximum = "2", example = "0.7", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "温度不能为空")
        @DecimalMin(value = "0.0", message = "温度不能小于 0")
        @DecimalMax(value = "2.0", message = "温度不能大于 2")
        Double temperature,
        @Schema(description = "上下文窗口大小", example = "32768", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "上下文窗口不能为空")
        @Min(value = 1, message = "上下文窗口至少为 1")
        Integer contextWindow,
        @Schema(description = "请求超时秒数", example = "120", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请求超时不能为空")
        @Min(value = 1, message = "请求超时至少为 1 秒")
        Integer timeoutSeconds,
        @Schema(description = "是否启用", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择是否启用")
        Boolean enabled,
        @Schema(description = "备注", maxLength = 255)
        @Size(max = 255, message = "备注不能超过 255 个字符")
        String remark) {
}
