package com.chat.controller.model;

import com.chat.common.PageResult;
import com.chat.model.request.model.AiModelPromptPageQuery;
import com.chat.model.request.model.AiModelPromptRequest;
import com.chat.model.response.model.AiModelPrompt;
import com.chat.model.response.model.AiModelPromptSummary;
import com.chat.service.model.AiModelPromptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "系统提示词", description = "维护对话使用的系统提示词。对话页只传主键，由服务端查出正文")
@RestController
@RequestMapping("/api/model-prompts")
@RequiredArgsConstructor
public class ModelPromptController {

    private final AiModelPromptService service;

    @Operation(summary = "查询系统提示词列表", description = "返回全部提示词的主键和名称，供一次性对话和流式对话选择。")
    @GetMapping(params = "summary")
    public List<AiModelPromptSummary> summary() {
        return service.list();
    }

    @Operation(summary = "分页查询系统提示词", description = "可按名称筛选，按主键倒序分页返回。")
    @GetMapping(params = "!summary")
    public PageResult<AiModelPrompt> page(@ParameterObject AiModelPromptPageQuery query) {
        return service.page(query);
    }

    @Operation(summary = "查询系统提示词详情", description = "按主键返回。不存在时返回 404。")
    @GetMapping("/{id}")
    public AiModelPrompt get(@Parameter(description = "提示词主键") @PathVariable long id) {
        return service.require(id);
    }

    @Operation(summary = "新增系统提示词", description = "保存名称和提示词正文。")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AiModelPrompt create(@Valid @RequestBody AiModelPromptRequest request) {
        return service.create(request);
    }

    @Operation(summary = "修改系统提示词", description = "按主键更新名称和提示词正文。不存在时返回 404。")
    @PutMapping("/{id}")
    public AiModelPrompt update(@Parameter(description = "提示词主键") @PathVariable long id,
                                 @Valid @RequestBody AiModelPromptRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "删除系统提示词", description = "按主键删除。删除成功无响应体，不存在时返回 404。")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "提示词主键") @PathVariable long id) {
        service.delete(id);
    }
}
