package com.chat.model.request.model;

import com.chat.common.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "系统提示词分页查询")
public class AiModelPromptPageQuery extends PageQuery {

    @Schema(description = "提示词名称，模糊匹配")
    private String name;
}
