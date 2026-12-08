package com.chat.model;

import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.talk.ChatTurn;

import java.util.List;

/** 一次对话已经核对过的模型、可选配置、系统提示词和消息。 */
public record ChatConversation(AiModel model, AiModelConfig config, String systemPrompt, List<ChatTurn> turns) {
}
