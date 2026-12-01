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
@Schema(description = "大模型表 ai_model")
@TableName("ai_model")
public class AiModelEntity {

    @Schema(description = "主键", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "显示名称", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("name")
    private String name;

    @Schema(description = "调用时使用的模型名", maxLength = 128, requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("model_code")
    private String modelCode;

    @Schema(description = "OpenAI 兼容地址，根地址或完整的 /chat/completions 地址均可，后端会自动归一化", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("base_url")
    private String baseUrl;

    @Schema(description = "接口密钥", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("api_key")
    private String apiKey;

    @Schema(description = "采样温度", minimum = "0", maximum = "2", example = "0.70", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("temperature")
    private Double temperature;

    @Schema(description = "上下文窗口大小", example = "32768", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("context_window")
    private Integer contextWindow;

    @Schema(description = "请求超时秒数", example = "120", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("timeout_seconds")
    private Integer timeoutSeconds;

    @Schema(description = "是否启用，1 启用，0 停用", requiredMode = Schema.RequiredMode.REQUIRED)
    @TableField("enabled")
    private Boolean enabled;

    @Schema(description = "备注", maxLength = 255)
    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField("created_at")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
