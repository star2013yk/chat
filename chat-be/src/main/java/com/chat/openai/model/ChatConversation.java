package com.chat.model;

import com.chat.model.response.AiModelConfig;
import com.chat.model.response.ChatTurn;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "一次对话要用的模型、配置和消息")
public record ChatConversation(
        @Schema(description = "已启用的模型") AiModel model,
        @Schema(description = "属于该模型的已启用配置") AiModelConfig config,
        @Schema(description = "完整对话历史，最后一条是用户消息") List<ChatTurn> turns) {
}
