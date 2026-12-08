package com.chat.controller.model;

import com.chat.common.PageResult;
import com.chat.model.request.model.AiModelConfigPageQuery;
import com.chat.model.request.model.AiModelConfigRequest;
import com.chat.model.request.model.AiModelEnabledRequest;
import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.model.EnabledModelConfig;
import com.chat.service.model.AiModelConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "模型配置", description = "维护与模型无关的调用配置。对话只使用已启用的配置，也可以不选配置")
@RestController
@RequestMapping("/api/model-configs")
@RequiredArgsConstructor
public class ModelConfigController {

    private final AiModelConfigService service;

    @Operation(summary = "查询模型配置摘要", description = "返回启用中的配置，供一次性对话和流式对话选择。")
    @GetMapping(params = "summary")
    public List<EnabledModelConfig> summary() {
        return service.findEnabled();
    }

    @Operation(summary = "分页查询模型配置", description = "可按配置名称和启用状态筛选。管理页包含停用配置。")
    @GetMapping(params = "!summary")
    public PageResult<AiModelConfig> page(@ParameterObject AiModelConfigPageQuery query) {
        return service.page(query);
    }

    @Operation(summary = "查询模型配置详情", description = "按配置主键返回。配置不存在时返回 404。")
    @GetMapping("/{id}")
    public AiModelConfig get(@Parameter(description = "配置主键") @PathVariable long id) {
        return service.require(id);
    }

    @Operation(summary = "新增模型配置", description = "新增一条与模型无关的调用配置。")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AiModelConfig create(@Valid @RequestBody AiModelConfigRequest request) {
        return service.create(request);
    }

    @Operation(summary = "修改模型配置", description = "修改名称、采样参数和启用状态。")
    @PutMapping("/{id}")
    public AiModelConfig update(@Parameter(description = "配置主键") @PathVariable long id,
                                 @Valid @RequestBody AiModelConfigRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "启用或禁用模型配置", description = "只修改启用状态。禁用后对话不能再选择这条配置。")
    @PatchMapping("/{id}")
    public AiModelConfig updateEnabled(
            @Parameter(description = "配置主键") @PathVariable long id,
            @Valid @RequestBody AiModelEnabledRequest request) {
        return service.updateEnabled(id, request.enabled());
    }
}
