package com.chat.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "系统提示词表 ai_model_prompt")
@TableName("ai_model_prompt")
public class AiModelPromptEntity {

    @Schema(description = "主键", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "提示词名称", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("name")
    private String name;

    @Schema(description = "系统提示词内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("prompt_context")
    private String promptContext;

    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField("created_at")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
