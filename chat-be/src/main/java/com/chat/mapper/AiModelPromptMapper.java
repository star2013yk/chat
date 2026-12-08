package com.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chat.model.entity.AiModelPromptEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiModelPromptMapper extends BaseMapper<AiModelPromptEntity> {
}
