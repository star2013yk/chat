package com.chat.service.model;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import com.chat.common.BadRequestException;
import com.chat.common.StringUtil;
import com.chat.model.AiModel;
import com.chat.model.entity.AiModelConfigEntity;
import com.chat.model.entity.AiModelEntity;
import com.chat.model.request.model.AiModelConfigRequest;
import com.chat.model.request.model.AiModelRequest;
import com.chat.model.response.model.AiModelConfig;
import com.chat.model.response.talk.ModelUserReply;
import com.chat.openai.base.ChatClientFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/** 用表单里的模型信息直接试一次调用，不落库。 */
@Service
@RequiredArgsConstructor
public class ModeUserService {

    private final ChatClientFactory clients;
    private final AiModelService models;

    public ModelUserReply test(AiModelRequest model, String message) {
        if (!StringUtil.hasText(message)) {
            throw new BadRequestException("请输入测试信息");
        }
        if (model == null
                || !StringUtil.hasText(model.name())
                || !StringUtil.hasText(model.modelCode())
                || !StringUtil.hasText(model.baseUrl())
                || !StringUtil.hasText(model.apiKey())) {
            throw new BadRequestException("请把名称、模型名、接口地址和密钥填完整");
        }
        ChatClient client = clients.of(toModel(model), null, null);
        String text = client.prompt().user(message.trim()).call().content();
        return new ModelUserReply(StringUtil.stripThinking(text));
    }

    /** 按模型主键取出已启用模型，再用表单里的配置试一次调用，不落库。 */
    public ModelUserReply testConfig(long modelId, AiModelConfigRequest config, String message) {
        if (!StringUtil.hasText(message)) {
            throw new BadRequestException("请输入测试信息");
        }
        if (config == null || !StringUtil.hasText(config.name()) || config.temperature() == null) {
            throw new BadRequestException("请填写配置名称和温度");
        }
        AiModel model = models.require(modelId);
        if (!model.enabled()) {
            throw new BadRequestException("这个模型已停用");
        }
        ChatClient client = clients.of(model, toConfig(config), null);
        String text = client.prompt().user(message.trim()).call().content();
        return new ModelUserReply(StringUtil.stripThinking(text));
    }

    private static AiModel toModel(AiModelRequest request) {
        AiModelEntity entity = BeanUtil.toBean(request, AiModelEntity.class);
        entity.setName(entity.getName().trim());
        entity.setModelCode(entity.getModelCode().trim());
        entity.setBaseUrl(entity.getBaseUrl().trim());
        entity.setApiKey(entity.getApiKey().trim());
        entity.setDefaulted(false);
        return Convert.convert(AiModel.class, entity);
    }

    private static AiModelConfig toConfig(AiModelConfigRequest request) {
        AiModelConfigEntity entity = BeanUtil.toBean(request, AiModelConfigEntity.class);
        entity.setName(entity.getName().trim());
        return Convert.convert(AiModelConfig.class, entity);
    }
}
