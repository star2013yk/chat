package com.chat.service;

import com.chat.common.BadRequestException;
import com.chat.model.AiModel;
import com.chat.model.ChatConversation;
import com.chat.openai.OpenAiChatFlowService;
import com.chat.openai.OpenAiChatService;
import com.chat.openai.model.ChatStreamEvent;
import com.chat.openai.model.OpenAiCompletion;
import com.chat.model.request.ChatRequest;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.ChatReply;
import com.chat.model.response.ChatTurn;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final Pattern THINKING = Pattern.compile("(?s)<think>.*?</think>");

    private final AiModelService modelService;
    private final AiModelConfigService configService;
    private final OpenAiChatService openAiChatService;
    private final OpenAiChatFlowService openAiChatFlowService;

    /** 取出本次对话要使用的模型、配置和消息。停用或不匹配时直接拒绝。 */
    private ChatConversation conversation(ChatRequest request) {
        // 取出请求指定的模型，停用模型不允许继续对话
        AiModel model = modelService.require(request.modelId());
        if (!model.enabled()) {
            throw new BadRequestException("这个模型已停用");
        }
        // 最后一条必须是用户输入，避免对空上下文或助手消息发起补全
        List<ChatTurn> turns = request.messages();
        ChatTurn last = turns.getLast();
        if (!"user".equals(last.role())) {
            throw new BadRequestException("最后一条消息必须是用户输入");
        }
        // 只使用已启用、且属于当前模型的配置
        AiModelConfig config = configService.requireEnabled(request.configId());
        if (!model.id().equals(config.modelId())) {
            throw new BadRequestException("这个配置不属于所选模型");
        }
        return new ChatConversation(model, config, turns);
    }

    /** 按所选模型及其配置完成一轮对话，并返回正文、token 用量和耗时。 */
    public ChatReply reply(ChatRequest request) {
        ChatConversation conversation = conversation(request);
        OpenAiCompletion completion = openAiChatService.complete(
                conversation.model(), conversation.config(), conversation.turns());
        // 去掉思考标签后再返回
        return new ChatReply(
                stripThinking(completion.text()),
                completion.promptTokens(),
                completion.completionTokens(),
                completion.elapsedMs());
    }

    /** 按所选模型及其配置做流式对话，返回可逐段下发的事件。 */
    public Flux<ChatStreamEvent> stream(ChatRequest request) {
        ChatConversation conversation = conversation(request);
        return openAiChatFlowService.stream(conversation.model(), conversation.config(), conversation.turns());
    }

    private static String stripThinking(String text) {
        if (text == null || text.isBlank()) {
            return "模型没有返回内容";
        }
        String cleaned = THINKING.matcher(text).replaceAll("").trim();
        return cleaned.isEmpty() ? "模型没有返回内容" : cleaned;
    }
}
