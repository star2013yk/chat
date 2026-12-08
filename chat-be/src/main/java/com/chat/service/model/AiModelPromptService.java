package com.chat.service.model;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chat.common.NotFoundException;
import com.chat.common.PageResult;
import com.chat.common.StringUtil;
import com.chat.mapper.AiModelPromptMapper;
import com.chat.model.entity.AiModelPromptEntity;
import com.chat.model.request.model.AiModelPromptPageQuery;
import com.chat.model.request.model.AiModelPromptRequest;
import com.chat.model.response.model.AiModelPrompt;
import com.chat.model.response.model.AiModelPromptSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiModelPromptService {

    private final AiModelPromptMapper prompts;

    public PageResult<AiModelPrompt> page(AiModelPromptPageQuery request) {
        LambdaQueryWrapper<AiModelPromptEntity> query = new LambdaQueryWrapper<AiModelPromptEntity>()
                .like(StringUtil.hasText(request.getName()), AiModelPromptEntity::getName, request.getName() == null ? null : request.getName().trim())
                .orderByDesc(AiModelPromptEntity::getId);
        Page<AiModelPromptEntity> result = prompts.selectPage(new Page<>(request.pageNo(), request.pageSize()), query);
        List<AiModelPrompt> records = result.getRecords().stream()
                .map(entity -> Convert.convert(AiModelPrompt.class, entity))
                .toList();
        return new PageResult<>(records, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public List<AiModelPromptSummary> list() {
        return prompts.selectList(new LambdaQueryWrapper<AiModelPromptEntity>()
                        .orderByDesc(AiModelPromptEntity::getId))
                .stream()
                .map(entity -> new AiModelPromptSummary(entity.getId(), entity.getName()))
                .toList();
    }

    public AiModelPrompt require(long id) {
        AiModelPromptEntity entity = prompts.selectById(id);
        if (entity == null) {
            throw new NotFoundException("系统提示词不存在");
        }
        return Convert.convert(AiModelPrompt.class, entity);
    }

    public AiModelPrompt create(AiModelPromptRequest request) {
        AiModelPromptEntity entity = new AiModelPromptEntity();
        entity.setName(request.name().trim());
        entity.setPromptContext(request.promptContext().trim());
        prompts.insert(entity);
        return require(entity.getId());
    }

    public AiModelPrompt update(long id, AiModelPromptRequest request) {
        AiModelPromptEntity existing = prompts.selectById(id);
        if (existing == null) {
            throw new NotFoundException("系统提示词不存在");
        }
        existing.setName(request.name().trim());
        existing.setPromptContext(request.promptContext().trim());
        prompts.updateById(existing);
        return require(id);
    }

    public void delete(long id) {
        if (prompts.deleteById(id) == 0) {
            throw new NotFoundException("系统提示词不存在");
        }
    }
}
