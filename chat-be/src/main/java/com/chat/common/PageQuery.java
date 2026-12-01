package com.chat.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "分页请求")
public class PageQuery {

    @Schema(description = "当前页码，从 1 开始", example = "1")
    private long current = 1;

    @Schema(description = "每页条数，最大 100", example = "10")
    private long size = 10;

    public long pageNo() {
        return Math.max(current, 1);
    }

    public long pageSize() {
        return Math.min(Math.max(size, 1), 100);
    }
}
