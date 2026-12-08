package com.chat.service.model;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.chat.common.BadRequestException;
import com.chat.common.NotFoundException;
import com.chat.mapper.AiModelMapper;
import com.chat.model.AiModel;
import com.chat.model.entity.AiModelEntity;
import com.chat.openai.model.DefaultModelSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 维护当前写入 Redis 的默认模型。缓存里只有模型，不含配置。 */
@Service
@RequiredArgsConstructor
public class DefaultModelService {

    private final AiModelMapper models;
    private final DefaultModelStore store;

    /** 读取 Redis 里当前的默认模型。还没设置过时返回空。 */
    public DefaultModelSnapshot current() {
        return store.load();
    }

    /** 把这个模型设为默认模型，并只把模型信息写入 Redis。 */
    @Transactional
    public void useModel(long modelId) {
        AiModelEntity model = requireModel(modelId);
        if (!Boolean.TRUE.equals(model.getEnabled())) {
            throw new BadRequestException("停用的模型不能设为默认");
        }
        markDefaultModel(modelId);
        store.save(Convert.convert(AiModel.class, requireModel(modelId)));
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
}
