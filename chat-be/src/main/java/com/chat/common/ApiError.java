package com.chat.common;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "错误响应")
public record ApiError(@Schema(description = "错误说明") String message) {
}
