package com.chat.model.request.talk;

import com.chat.model.response.talk.ChatTurn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "对话请求")
public record ChatRequest(
        @Schema(description = "已启用模型的主键", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择模型")
        Long modelId,
        @Schema(description = "已启用模型配置的主键，不传则只按模型调用")
        Long configId,
        @Schema(description = "系统提示词主键，不传则不设置系统提示词")
        Long promptId,
        @Schema(description = "完整对话历史，最后一条必须是用户消息", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "消息不能为空")
        @Valid
        List<ChatTurn> messages) {
}
