package com.chat.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "文件解析结果")
public record FileParseResponse(
        @Schema(description = "原始文件名") String filename,
        @Schema(description = "抽出的纯文本") String content) {
}
