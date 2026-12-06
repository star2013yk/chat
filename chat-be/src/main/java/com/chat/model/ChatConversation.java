package com.chat.model;

import com.chat.model.response.AiModelConfig;
import com.chat.model.response.ChatTurn;

import java.util.List;

/** 一次对话已经核对过的模型、配置和消息。 */
public record ChatConversation(AiModel model, AiModelConfig config, List<ChatTurn> turns) {
}
