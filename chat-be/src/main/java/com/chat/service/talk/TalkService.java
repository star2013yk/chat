package com.chat.service.talk;

import com.chat.common.BadRequestException;
import com.chat.common.StringUtil;
import com.chat.model.request.talk.TalkRequest;
import com.chat.model.response.talk.ChatTurn;
import com.chat.model.response.talk.TalkReply;
import com.chat.openai.ChatMessages;
import com.chat.service.model.DefaultOpenAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

/** 普通对话。模型固定为 Redis 里的默认模型，不统计耗时和 token。 */
@Service
@RequiredArgsConstructor
public class TalkService {

    private final DefaultOpenAiService defaultOpenAiService;

    public TalkReply reply(TalkRequest request) {
        List<ChatTurn> turns = request.messages();
        if (!"user".equals(turns.getLast().role())) {
            throw new BadRequestException("最后一条消息必须是用户输入");
        }
        ChatClient client = defaultOpenAiService.client();
        String text = client.prompt().messages(ChatMessages.from(turns)).call().content();
        return new TalkReply(StringUtil.stripThinking(text));
    }
}
