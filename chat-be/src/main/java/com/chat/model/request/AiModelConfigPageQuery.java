package com.chat.model.request;

import com.chat.common.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "模型配置分页查询")
public class AiModelConfigPageQuery extends PageQuery {

    @Schema(description = "配置名称，模糊匹配")
    private String name;

    @Schema(description = "模型显示名称，模糊匹配")
    private String modelName;

    @Schema(description = "是否启用，不传则查询全部")
    private Boolean enabled;
}
