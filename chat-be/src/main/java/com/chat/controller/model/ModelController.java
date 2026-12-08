package com.chat.controller.model;

import com.chat.model.AiModel;
import com.chat.model.request.model.AiModelEnabledRequest;
import com.chat.model.request.model.AiModelPageQuery;
import com.chat.model.request.model.AiModelRequest;
import com.chat.model.response.model.EnabledModel;
import com.chat.service.model.AiModelService;
import com.chat.common.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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

@Tag(name = "大模型管理", description = "维护可调用的大模型，并给对话页提供已启用模型")
@RestController
@RequestMapping("/api/models")
@RequiredArgsConstructor
public class ModelController {

    private final AiModelService service;

    @Operation(summary = "查询模型摘要", description = "返回启用状态的模型，供对话页选择。不返回密钥和接口地址。")
    @GetMapping(params = "summary")
    public List<EnabledModel> summary() {
        return service.findEnabled().stream()
                .map(model -> new EnabledModel(model.id(), model.name(), model.modelCode()))
                .toList();
    }

    @Operation(summary = "分页查询模型", description = "按名称、模型名和启用状态筛选，按主键倒序分页返回。")
    @GetMapping(params = "!summary")
    public PageResult<AiModel> page(@ParameterObject AiModelPageQuery query) {
        return service.page(query);
    }

    @Operation(summary = "查询模型详情", description = "按主键返回一条模型，包含密钥和接口地址。模型不存在时返回 404。")
    @GetMapping("/{id}")
    public AiModel get(@Parameter(description = "模型主键") @PathVariable long id) {
        return service.require(id);
    }

    @Operation(summary = "新增模型", description = "保存一条模型。成功后返回完整记录。接口地址可填根地址或完整接口地址，调用前统一归一化。")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AiModel create(@Valid @RequestBody AiModelRequest request) {
        return service.insert(request);
    }

    @Operation(summary = "修改模型", description = "按主键更新模型配置。模型不存在时返回 404。")
    @PutMapping("/{id}")
    public AiModel update(@Parameter(description = "模型主键") @PathVariable long id, @Valid @RequestBody AiModelRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "启用或禁用模型", description = "只修改启用状态。禁用后对话页不能再选择这个模型。模型不存在时返回 404。")
    @PatchMapping("/{id}")
    public AiModel updateEnabled(
            @Parameter(description = "模型主键") @PathVariable long id,
            @Valid @RequestBody AiModelEnabledRequest request) {
        return service.updateEnabled(id, request.enabled());
    }

    @Operation(summary = "删除模型", description = "按主键删除模型。删除成功无响应体，模型不存在时返回 404。")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "模型主键") @PathVariable long id) {
        service.delete(id);
    }
}
