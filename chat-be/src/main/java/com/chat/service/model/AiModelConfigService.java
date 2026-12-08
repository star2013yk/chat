package com.chat.service.model;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chat.common.BadRequestException;
import com.chat.common.StringUtil;
import com.chat.common.NotFoundException;
import com.chat.common.PageResult;
import com.chat.mapper.AiModelConfigMapper;
import com.chat.model.entity.AiModelConfigEntity;
import com.chat.model.request.model.AiModelConfigPageQuery;
import com.chat.model.request.model.AiModelConfigRequest;
import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.model.EnabledModelConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiModelConfigService {

    private final AiModelConfigMapper configs;

    public PageResult<AiModelConfig> page(AiModelConfigPageQuery request) {
        long pageNo = request.pageNo();
        long pageSize = request.pageSize();
        LambdaQueryWrapper<AiModelConfigEntity> query = new LambdaQueryWrapper<AiModelConfigEntity>()
                .like(StringUtil.hasText(request.getName()), AiModelConfigEntity::getName, request.getName() == null ? null : request.getName().trim())
                .eq(request.getEnabled() != null, AiModelConfigEntity::getEnabled, request.getEnabled())
                .orderByDesc(AiModelConfigEntity::getId);
        Page<AiModelConfigEntity> result = configs.selectPage(new Page<>(pageNo, pageSize), query);
        List<AiModelConfig> records = result.getRecords().stream()
                .map(entity -> Convert.convert(AiModelConfig.class, entity))
                .toList();
        return new PageResult<>(records, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public AiModelConfig require(long id) {
        AiModelConfigEntity entity = configs.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型配置不存在");
        }
        return Convert.convert(AiModelConfig.class, entity);
    }

    public AiModelConfig requireEnabled(long id) {
        AiModelConfig config = require(id);
        if (!Boolean.TRUE.equals(config.enabled())) {
            throw new BadRequestException("这个模型配置已停用");
        }
        return config;
    }

    public List<EnabledModelConfig> findEnabled() {
        return configs.selectList(new LambdaQueryWrapper<AiModelConfigEntity>()
                        .eq(AiModelConfigEntity::getEnabled, true)
                        .orderByDesc(AiModelConfigEntity::getId))
                .stream()
                .map(entity -> new EnabledModelConfig(entity.getId(), entity.getName()))
                .toList();
    }

    public AiModelConfig create(AiModelConfigRequest request) {
        AiModelConfigEntity entity = BeanUtil.toBean(request, AiModelConfigEntity.class);
        entity.setName(request.name().trim());
        configs.insert(entity);
        return require(entity.getId());
    }

    public AiModelConfig update(long id, AiModelConfigRequest request) {
        AiModelConfigEntity existing = configs.selectById(id);
        if (existing == null) {
            throw new NotFoundException("模型配置不存在");
        }
        existing.setName(request.name().trim());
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
}
