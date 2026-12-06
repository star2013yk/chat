package com.chat.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "保存模型配置")
public record AiModelConfigRequest(
        @Schema(description = "关联模型主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择模型")
        Long modelId,
        @Schema(description = "配置名称", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "配置名称不能为空")
        @Size(max = 64, message = "配置名称不能超过 64 个字符")
        String name,
        @Schema(description = "系统提示词", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "系统提示词不能为空")
        String systemPrompt,
        @Schema(description = "采样温度", minimum = "0", maximum = "2", example = "0.7", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "温度不能为空")
        @DecimalMin(value = "0.0", message = "温度不能小于 0")
        @DecimalMax(value = "2.0", message = "温度不能大于 2")
        Double temperature,
        @Schema(description = "核采样概率，留空表示不设置", minimum = "0", maximum = "1")
        @DecimalMin(value = "0.0", message = "核采样概率不能小于 0")
        @DecimalMax(value = "1.0", message = "核采样概率不能大于 1")
        Double topP,
        @Schema(description = "最大生成 token，留空表示不限制", minimum = "1")
        @Min(value = 1, message = "最大生成 token 至少为 1")
        Integer maxTokens,
        @Schema(description = "是否启用", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择是否启用")
        Boolean enabled) {
}
