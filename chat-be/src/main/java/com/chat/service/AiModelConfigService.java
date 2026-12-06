package com.chat.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chat.common.BadRequestException;
import com.chat.common.NotFoundException;
import com.chat.common.PageResult;
import com.chat.mapper.AiModelConfigMapper;
import com.chat.mapper.AiModelMapper;
import com.chat.model.entity.AiModelConfigEntity;
import com.chat.model.entity.AiModelEntity;
import com.chat.model.request.AiModelConfigPageQuery;
import com.chat.model.request.AiModelConfigRequest;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.EnabledModelConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiModelConfigService {

    private final AiModelConfigMapper configs;
    private final AiModelMapper models;

    public PageResult<AiModelConfig> page(AiModelConfigPageQuery request) {
        long pageNo = request.pageNo();
        long pageSize = request.pageSize();
        LambdaQueryWrapper<AiModelConfigEntity> query = new LambdaQueryWrapper<AiModelConfigEntity>()
                .like(hasText(request.getName()), AiModelConfigEntity::getName, request.getName() == null ? null : request.getName().trim())
                .eq(request.getEnabled() != null, AiModelConfigEntity::getEnabled, request.getEnabled())
                .orderByDesc(AiModelConfigEntity::getId);
        String modelName = request.getModelName();
        if (modelName != null && !modelName.isBlank()) {
            List<Long> modelIds = models.selectList(new LambdaQueryWrapper<AiModelEntity>()
                            .like(AiModelEntity::getName, modelName.trim()))
                    .stream()
                    .map(AiModelEntity::getId)
                    .toList();
            if (modelIds.isEmpty()) {
                return new PageResult<>(List.of(), pageNo, pageSize, 0);
            }
            query.in(AiModelConfigEntity::getModelId, modelIds);
        }
        Page<AiModelConfigEntity> result = configs.selectPage(new Page<>(pageNo, pageSize), query);
        Map<Long, String> names = modelNames(result.getRecords());
        List<AiModelConfig> records = result.getRecords().stream()
                .map(entity -> toResponse(entity, names.get(entity.getModelId())))
                .toList();
        return new PageResult<>(records, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public AiModelConfig require(long id) {
        AiModelConfigEntity entity = configs.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型配置不存在");
        }
        return toResponse(entity, modelName(entity.getModelId()));
    }

    public AiModelConfig requireEnabled(long id) {
        AiModelConfig config = require(id);
        if (!Boolean.TRUE.equals(config.enabled())) {
            throw new BadRequestException("这个模型配置已停用");
        }
        return config;
    }

    public List<EnabledModelConfig> findEnabled(long modelId) {
        if (models.selectById(modelId) == null) {
            throw new NotFoundException("模型不存在");
        }
        return configs.selectList(new LambdaQueryWrapper<AiModelConfigEntity>()
                        .eq(AiModelConfigEntity::getModelId, modelId)
                        .eq(AiModelConfigEntity::getEnabled, true)
                        .orderByDesc(AiModelConfigEntity::getId))
                .stream()
                .map(entity -> new EnabledModelConfig(entity.getId(), entity.getName(), entity.getModelId()))
                .toList();
    }

    public AiModelConfig create(AiModelConfigRequest request) {
        if (models.selectById(request.modelId()) == null) {
            throw new NotFoundException("模型不存在");
        }
        AiModelConfigEntity entity = BeanUtil.toBean(request, AiModelConfigEntity.class);
        entity.setName(request.name().trim());
        entity.setSystemPrompt(request.systemPrompt().trim());
        configs.insert(entity);
        return require(entity.getId());
    }

    public AiModelConfig update(long id, AiModelConfigRequest request) {
        AiModelConfigEntity existing = configs.selectById(id);
        if (existing == null) {
            throw new NotFoundException("模型配置不存在");
        }
        if (models.selectById(request.modelId()) == null) {
            throw new NotFoundException("模型不存在");
        }
        existing.setModelId(request.modelId());
        existing.setName(request.name().trim());
        existing.setSystemPrompt(request.systemPrompt().trim());
        existing.setTemperature(request.temperature());
        existing.setTopP(request.topP());
        existing.setMaxTokens(request.maxTokens());
        existing.setEnabled(request.enabled());
        configs.updateById(existing);
        return require(id);
    }

    public AiModelConfig updateEnabled(long id, boolean enabled) {
        AiModelConfigEntity entity = configs.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型配置不存在");
        }
        entity.setEnabled(enabled);
        configs.updateById(entity);
        return require(id);
    }

    private Map<Long, String> modelNames(List<AiModelConfigEntity> records) {
        List<Long> ids = records.stream().map(AiModelConfigEntity::getModelId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (AiModelEntity model : models.selectByIds(ids)) {
            names.put(model.getId(), model.getName());
        }
        return names;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String modelName(long modelId) {
        AiModelEntity model = models.selectById(modelId);
        return model == null ? null : model.getName();
    }

    private static AiModelConfig toResponse(AiModelConfigEntity entity, String modelName) {
        Map<String, Object> values = BeanUtil.beanToMap(entity);
        values.put("modelName", modelName);
        return Convert.convert(AiModelConfig.class, values);
    }
}
