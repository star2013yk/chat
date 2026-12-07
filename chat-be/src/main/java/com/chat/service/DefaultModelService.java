package com.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.chat.common.BadRequestException;
import com.chat.common.NotFoundException;
import com.chat.mapper.AiModelConfigMapper;
import com.chat.mapper.AiModelMapper;
import com.chat.model.AiModel;
import com.chat.model.entity.AiModelConfigEntity;
import com.chat.model.entity.AiModelEntity;
import com.chat.model.response.AiModelConfig;
import com.chat.openai.base.DefaultModelStore;
import com.chat.openai.model.DefaultModelSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 维护每个模型的默认配置，以及当前写入 Redis 的默认模型。 */
@Service
@RequiredArgsConstructor
public class DefaultModelService {

    private final AiModelMapper models;
    private final AiModelConfigMapper configs;
    private final DefaultModelStore store;

    /** 读取 Redis 里当前的默认模型和配置。还没设置过时返回空。 */
    public DefaultModelSnapshot current() {
        return store.load();
    }

    /** 用该模型已有的默认配置把它设为默认模型，并写入 Redis。 */
    @Transactional
    public void useModel(long modelId) {
        AiModelEntity model = requireModel(modelId);
        if (!Boolean.TRUE.equals(model.getEnabled())) {
            throw new BadRequestException("停用的模型不能设为默认");
        }
        AiModelConfigEntity config = configs.selectOne(new LambdaQueryWrapper<AiModelConfigEntity>()
                .eq(AiModelConfigEntity::getModelId, modelId)
                .eq(AiModelConfigEntity::getDefaulted, true)
                .last("limit 1"));
        if (config == null) {
            throw new BadRequestException("没有默认配置，不能设置");
        }
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            throw new BadRequestException("默认配置已停用，不能设置");
        }
        markDefaultModel(modelId);
        store.save(toModel(requireModel(modelId)), toConfig(requireConfig(config.getId()), model.getName()));
    }

    /** 把这条配置设为所属模型的唯一默认配置，并把该模型和配置写入 Redis。 */
    @Transactional
    public void useConfig(long configId) {
        AiModelConfigEntity config = requireConfig(configId);
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            throw new BadRequestException("这个模型配置已停用");
        }
        AiModelEntity model = requireModel(config.getModelId());
        if (!Boolean.TRUE.equals(model.getEnabled())) {
            throw new BadRequestException("停用的模型不能设为默认");
        }
        configs.update(null, new LambdaUpdateWrapper<AiModelConfigEntity>()
                .eq(AiModelConfigEntity::getModelId, config.getModelId())
                .set(AiModelConfigEntity::getDefaulted, false));
        config.setDefaulted(true);
        configs.updateById(config);
        markDefaultModel(config.getModelId());
        store.save(toModel(requireModel(model.getId())), toConfig(requireConfig(configId), model.getName()));
    }

    private void markDefaultModel(long modelId) {
        models.update(null, new LambdaUpdateWrapper<AiModelEntity>().set(AiModelEntity::getDefaulted, false));
        AiModelEntity model = requireModel(modelId);
        model.setDefaulted(true);
        models.updateById(model);
    }

    private AiModelEntity requireModel(long id) {
        AiModelEntity entity = models.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型不存在");
        }
        return entity;
    }

    private AiModelConfigEntity requireConfig(long id) {
        AiModelConfigEntity entity = configs.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型配置不存在");
        }
        return entity;
    }

    private static AiModel toModel(AiModelEntity entity) {
        return new AiModel(
                entity.getId(),
                entity.getName(),
                entity.getModelCode(),
                entity.getBaseUrl(),
                entity.getApiKey(),
                entity.getContextWindow(),
                entity.getTimeoutSeconds(),
                Boolean.TRUE.equals(entity.getEnabled()),
                Boolean.TRUE.equals(entity.getDefaulted()),
                entity.getRemark(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private static AiModelConfig toConfig(AiModelConfigEntity entity, String modelName) {
        return new AiModelConfig(
                entity.getId(),
                entity.getModelId(),
                modelName,
                entity.getName(),
                entity.getSystemPrompt(),
                entity.getTemperature(),
                entity.getTopP(),
                entity.getMaxTokens(),
                entity.getEnabled(),
                Boolean.TRUE.equals(entity.getDefaulted()),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
