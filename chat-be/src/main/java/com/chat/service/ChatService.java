package com.chat.service;

import com.chat.model.response.ChatReply;
import com.chat.model.response.ChatTurn;
import com.chat.model.response.AiModelConfig;
import com.chat.common.BadRequestException;
import com.chat.model.AiModel;
import com.chat.model.request.ChatRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final Pattern THINKING = Pattern.compile("(?s)<think>.*?</think>");

    private final AiModelService modelService;
    private final AiModelConfigService configService;

    /** 按所选模型及其配置完成一轮对话，并返回正文、token 用量和耗时。 */
    public ChatReply reply(ChatRequest request) {
        // 取出请求指定的模型，停用模型不允许继续对话
        AiModel model = modelService.require(request.modelId());
        if (!model.enabled()) {
            throw new BadRequestException("这个模型已停用");
        }
        // 最后一条必须是用户输入，避免对空上下文或助手消息发起补全
        List<ChatTurn> turns = request.messages();
        ChatTurn last = turns.get(turns.size() - 1);
        if (!"user".equals(last.role())) {
            throw new BadRequestException("最后一条消息必须是用户输入");
        }

        // 把前端对话记录转成 Spring AI 的用户消息和助手消息
        List<Message> history = new ArrayList<>();
        for (ChatTurn turn : turns) {
            if ("assistant".equals(turn.role())) {
                history.add(new AssistantMessage(turn.content()));
            } else {
                history.add(new UserMessage(turn.content()));
            }
        }

        // 只使用已启用、且属于当前模型的配置
        AiModelConfig config = configService.requireEnabled(request.configId());
        if (!model.id().equals(config.modelId())) {
            throw new BadRequestException("这个配置不属于所选模型");
        }
        long started = System.nanoTime();
        var spec = client(model, config).prompt();
        // 配置了系统提示词时才写入，空提示词不覆盖模型默认行为
        if (config.systemPrompt() != null && !config.systemPrompt().isBlank()) {
            spec = spec.system(config.systemPrompt());
        }
        ChatResponse response = spec.messages(history).call().chatResponse();
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        // 取出模型正文和本次调用的 token 用量
        String text = "";
        if (response != null && response.getResult() != null && response.getResult().getOutput() != null) {
            text = response.getResult().getOutput().getText();
        }
        Usage usage = response == null ? null : response.getMetadata().getUsage();
        // 去掉思考标签后再返回，用量缺失时按 0 计
        return new ChatReply(
                stripThinking(text),
                tokens(usage == null ? null : usage.getPromptTokens()),
                tokens(usage == null ? null : usage.getCompletionTokens()),
                elapsedMs);
    }

    /** 用模型地址、密钥和采样配置创建一个只服务本次调用的客户端。 */
    private ChatClient client(AiModel model, AiModelConfig config) {
        // Spring AI 会自行追加 /v1，这里先去掉地址末尾的斜杠和 /v1，并套用模型上的超时
        int timeoutSeconds = model.timeoutSeconds() == null || model.timeoutSeconds() < 1 ? 120 : model.timeoutSeconds();
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
        requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(normalizeBaseUrl(model.baseUrl()))
                .apiKey(model.apiKey())
                .restClientBuilder(RestClient.builder().requestFactory(requestFactory))
                .build();
        // 模型编码和温度来自模型本身，核采样和最大 token 来自模型配置
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .model(model.modelCode())
                .temperature(model.temperature());
        if (config.topP() != null) {
            options.topP(config.topP());
        }
        if (config.maxTokens() != null) {
            options.maxTokens(config.maxTokens());
        }
        // 把接口和默认参数组装成聊天模型，再包装成 ChatClient
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(options.build())
                .build();
        return ChatClient.create(chatModel);
    }

    static String normalizeBaseUrl(String baseUrl) {
        String value = baseUrl.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.endsWith("/v1")) {
            value = value.substring(0, value.length() - 3);
        }
        return value;
    }

    private static String stripThinking(String text) {
        if (text == null || text.isBlank()) {
            return "模型没有返回内容";
        }
        String cleaned = THINKING.matcher(text).replaceAll("").trim();
        return cleaned.isEmpty() ? "模型没有返回内容" : cleaned;
    }

    private static int tokens(Integer value) {
        return value == null ? 0 : value;
    }
}
