package com.chat.service;

import com.chat.common.BadRequestException;
import com.chat.model.request.TalkRequest;
import com.chat.model.response.ChatTurn;
import com.chat.model.response.TalkReply;
import com.chat.openai.ChatMessages;
import com.chat.openai.base.DefaultOpenAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/** 普通对话。模型固定为 Redis 里的默认模型，不统计耗时和 token。 */
@Service
@RequiredArgsConstructor
public class TalkService {

    private static final Pattern THINKING = Pattern.compile("(?s)<think>.*?</think>");

    private final DefaultOpenAiService defaultOpenAiService;

    public TalkReply reply(TalkRequest request) {
        List<ChatTurn> turns = request.messages();
        if (!"user".equals(turns.getLast().role())) {
            throw new BadRequestException("最后一条消息必须是用户输入");
        }
        ChatClient client = defaultOpenAiService.client();
        String text = client.prompt().messages(ChatMessages.from(turns)).call().content();
        return new TalkReply(stripThinking(text));
    }

    private static String stripThinking(String text) {
        if (text == null || text.isBlank()) {
            return "模型没有返回内容";
        }
        String cleaned = THINKING.matcher(text).replaceAll("").trim();
        return cleaned.isEmpty() ? "模型没有返回内容" : cleaned;
    }
}
