package com.chat.service.talk;

import com.chat.common.BadRequestException;
import com.chat.common.StringUtil;
import com.chat.model.AiModel;
import com.chat.model.ChatConversation;
import com.chat.openai.OpenAiChatFlowService;
import com.chat.openai.OpenAiChatService;
import com.chat.openai.model.ChatStreamEvent;
import com.chat.openai.model.OpenAiCompletion;
import com.chat.model.request.talk.ChatRequest;
import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.talk.ChatReply;
import com.chat.model.response.talk.ChatTurn;
import com.chat.service.model.AiModelConfigService;
import com.chat.service.model.AiModelPromptService;
import com.chat.service.model.AiModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final AiModelService modelService;
    private final AiModelConfigService configService;
    private final AiModelPromptService promptService;
    private final OpenAiChatService openAiChatService;
    private final OpenAiChatFlowService openAiChatFlowService;

    /** 取出本次对话要使用的模型、可选配置和消息。停用时直接拒绝。 */
    private ChatConversation conversation(ChatRequest request) {
        AiModel model = modelService.require(request.modelId());
        if (!model.enabled()) {
            throw new BadRequestException("这个模型已停用");
        }
        List<ChatTurn> turns = request.messages();
        ChatTurn last = turns.getLast();
        if (!"user".equals(last.role())) {
            throw new BadRequestException("最后一条消息必须是用户输入");
        }
        AiModelConfig config = request.configId() == null ? null : configService.requireEnabled(request.configId());
        String systemPrompt = request.promptId() == null ? null : promptService.require(request.promptId()).promptContext();
        return new ChatConversation(model, config, systemPrompt, turns);
    }

    /** 按所选模型及其配置完成一轮对话，并返回正文、token 用量和耗时。 */
    public ChatReply reply(ChatRequest request) {
        ChatConversation conversation = conversation(request);
        OpenAiCompletion completion = openAiChatService.complete(
                conversation.model(), conversation.config(), conversation.systemPrompt(), conversation.turns());
        // 去掉思考标签后再返回
        return new ChatReply(
                StringUtil.stripThinking(completion.text()),
                completion.promptTokens(),
                completion.completionTokens(),
                completion.elapsedMs());
    }

    /** 按所选模型及其配置做流式对话，返回可逐段下发的事件。 */
    public Flux<ChatStreamEvent> stream(ChatRequest request) {
        ChatConversation conversation = conversation(request);
        return openAiChatFlowService.stream(
                conversation.model(), conversation.config(), conversation.systemPrompt(), conversation.turns());
    }
}
