package com.chat.model.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "模型配置表 ai_model_config")
@TableName("ai_model_config")
public class AiModelConfigEntity {

    @Schema(description = "主键", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "关联模型主键", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("model_id")
    private Long modelId;

    @Schema(description = "配置名称", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("name")
    private String name;

    @Schema(description = "系统提示词，留空表示不设置")
    @TableField(value = "system_prompt", updateStrategy = FieldStrategy.ALWAYS)
    private String systemPrompt;

    @Schema(description = "采样温度", minimum = "0", maximum = "2", example = "0.70", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("temperature")
    private Double temperature;

    @Schema(description = "核采样概率", minimum = "0", maximum = "1")
    @TableField(value = "top_p", updateStrategy = FieldStrategy.ALWAYS)
    private Double topP;

    @Schema(description = "最大生成 token")
    @TableField(value = "max_tokens", updateStrategy = FieldStrategy.ALWAYS)
    private Integer maxTokens;

    @Schema(description = "是否启用，1 启用，0 停用", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("enabled")
    private Boolean enabled;

    @Schema(description = "是否默认配置，1 是，0 否")
    @TableField("is_default")
    private Boolean defaulted;

    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField("created_at")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
