package com.chat.model.response.talk;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "模型测试回复")
public record ModelUserReply(@Schema(description = "模型返回内容") String reply) {
}
