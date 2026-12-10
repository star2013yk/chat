package com.chat.model.response.talk;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "普通对话回复")
public record TalkReply(@Schema(description = "回复内容") String reply) {
}
