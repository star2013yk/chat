package com.chat.model.request.talk;

import com.chat.model.response.talk.ChatTurn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

@Schema(description = "普通对话请求，使用 Redis 中的默认模型")
public record TalkRequest(
        @Schema(description = "完整对话历史，最后一条必须是用户消息", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "消息不能为空")
        @Valid
        List<ChatTurn> messages) {
}
