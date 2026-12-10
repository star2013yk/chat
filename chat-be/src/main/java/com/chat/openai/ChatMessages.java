package com.chat.openai;

import com.chat.model.response.talk.ChatTurn;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.ArrayList;
import java.util.List;

/** 把接口里的对话记录转成 Spring AI 的消息。 */
public final class ChatMessages {

    private ChatMessages() {
    }

    public static List<Message> from(List<ChatTurn> turns) {
        List<Message> history = new ArrayList<>();
        for (ChatTurn turn : turns) {
            if ("assistant".equals(turn.role())) {
                history.add(new AssistantMessage(turn.content()));
            } else {
                history.add(new UserMessage(turn.content()));
            }
        }
        return history;
    }
}
