package com.chat.controller;

import com.chat.common.PageResult;
import com.chat.model.request.AiModelConfigPageQuery;
import com.chat.model.request.AiModelConfigRequest;
import com.chat.model.request.AiModelEnabledRequest;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.EnabledModelConfig;
import com.chat.service.AiModelConfigService;
import com.chat.service.DefaultModelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "模型配置", description = "维护模型调用配置。一个模型可以有多条配置，对话只使用已启用的配置")
@RestController
@RequiredArgsConstructor
public class ModelConfigController {

    private final AiModelConfigService service;
    private final DefaultModelService defaultModelService;

    @Operation(summary = "查询已启用的模型配置", description = "按模型返回启用中的配置，供对话选择。")
    @GetMapping("/api/models/{modelId}/configs")
    public List<EnabledModelConfig> enabled(@Parameter(description = "模型主键") @PathVariable long modelId) {
        return service.findEnabled(modelId);
    }

    @Operation(summary = "分页查询模型配置", description = "可按配置名称、模型显示名称和启用状态筛选。管理页包含停用配置。")
    @GetMapping("/api/admin/model-configs")
    public PageResult<AiModelConfig> page(@ParameterObject AiModelConfigPageQuery query) {
        return service.page(query);
    }

    @Operation(summary = "查询模型配置详情", description = "按配置主键返回。配置不存在时返回 404。")
    @GetMapping("/api/admin/model-configs/{id}")
    public AiModelConfig get(@Parameter(description = "配置主键") @PathVariable long id) {
        return service.require(id);
    }

    @Operation(summary = "新增模型配置", description = "为一个模型新增调用配置。同一模型可以有多条配置。")
    @PostMapping("/api/admin/model-configs")
    @ResponseStatus(HttpStatus.CREATED)
    public AiModelConfig create(@Valid @RequestBody AiModelConfigRequest request) {
        return service.create(request);
    }

    @Operation(summary = "修改模型配置", description = "修改名称、系统提示词、采样参数和启用状态。")
    @PutMapping("/api/admin/model-configs/{id}")
    public AiModelConfig update(@Parameter(description = "配置主键") @PathVariable long id,
                                 @Valid @RequestBody AiModelConfigRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "设为默认配置", description = "同一模型只保留这一条默认配置，并把该模型和配置写入 Redis。")
    @PutMapping("/api/admin/model-configs/{id}/default")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void useDefault(@Parameter(description = "配置主键") @PathVariable long id) {
        defaultModelService.useConfig(id);
    }

    @Operation(summary = "启用或禁用模型配置", description = "只修改启用状态。禁用后对话不能再选择这条配置。")
    @PutMapping("/api/admin/model-configs/{id}/enabled")
    public AiModelConfig updateEnabled(
            @Parameter(description = "配置主键") @PathVariable long id,
            @Valid @RequestBody AiModelEnabledRequest request) {
        return service.updateEnabled(id, request.enabled());
    }
}
