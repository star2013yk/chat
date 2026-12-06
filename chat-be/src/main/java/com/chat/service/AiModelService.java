package com.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chat.common.NotFoundException;
import com.chat.model.entity.AiModelEntity;
import com.chat.model.AiModel;
import com.chat.mapper.AiModelMapper;
import com.chat.openai.base.ChatClientFactory;
import com.chat.model.request.AiModelPageQuery;
import com.chat.model.request.AiModelRequest;
import com.chat.common.PageResult;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiModelService {

    private final AiModelMapper models;
    private final ChatClientFactory clients;

    public PageResult<AiModel> page(AiModelPageQuery request) {
        long pageNo = request.pageNo();
        long pageSize = request.pageSize();
        LambdaQueryWrapper<AiModelEntity> query = new LambdaQueryWrapper<AiModelEntity>()
                .like(hasText(request.getName()), AiModelEntity::getName, request.getName() == null ? null : request.getName().trim())
                .like(hasText(request.getModelCode()), AiModelEntity::getModelCode, request.getModelCode() == null ? null : request.getModelCode().trim())
                .eq(request.getEnabled() != null, AiModelEntity::getEnabled, request.getEnabled())
                .orderByDesc(AiModelEntity::getId);
        Page<AiModelEntity> result = models.selectPage(new Page<>(pageNo, pageSize), query);
        List<AiModel> records = result.getRecords().stream().map(entity -> Convert.convert(AiModel.class, entity)).toList();
        return new PageResult<>(records, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public List<AiModel> findEnabled() {
        return models.selectList(new LambdaQueryWrapper<AiModelEntity>()
                        .eq(AiModelEntity::getEnabled, true)
                        .orderByDesc(AiModelEntity::getId))
                .stream()
                .map(entity -> Convert.convert(AiModel.class, entity))
                .toList();
    }

    public AiModel insert(AiModelRequest request) {
        AiModelEntity entity = BeanUtil.toBean(request, AiModelEntity.class);
        models.insert(entity);
        return require(entity.getId());
    }

    public AiModel update(long id, AiModelRequest request) {
        if (models.selectById(id) == null) {
            throw new NotFoundException("模型不存在");
        }
        AiModelEntity entity = BeanUtil.toBean(request, AiModelEntity.class);
        entity.setId(id);
        models.updateById(entity);
        return require(id);
    }

    public void delete(long id) {
        if (models.deleteById(id) == 0) {
            throw new NotFoundException("模型不存在");
        }
        clients.evictModel(id);
    }

    public AiModel updateEnabled(long id, boolean enabled) {
        AiModelEntity entity = models.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型不存在");
        }
        entity.setEnabled(enabled);
        models.updateById(entity);
        return Convert.convert(AiModel.class, entity);
    }

    public AiModel require(long id) {
        AiModelEntity entity = models.selectById(id);
        if (entity == null) {
            throw new NotFoundException("模型不存在");
        }
        return Convert.convert(AiModel.class, entity);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
