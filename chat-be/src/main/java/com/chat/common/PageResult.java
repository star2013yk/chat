package com.chat.common;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "分页结果")
public record PageResult<T>(
        @Schema(description = "当前页数据") List<T> records,
        @Schema(description = "当前页码", example = "1") long current,
        @Schema(description = "每页条数", example = "10") long size,
        @Schema(description = "总条数") long total) {
}
