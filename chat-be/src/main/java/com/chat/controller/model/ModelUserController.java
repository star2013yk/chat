package com.chat.controller.model;

import com.chat.model.request.model.ModelConfigUserRequest;
import com.chat.model.request.model.ModelUserRequest;
import com.chat.model.response.talk.ModelUserReply;
import com.chat.service.model.ModeUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "模型测试", description = "用表单中的模型信息试一次调用，不保存")
@RestController
@RequestMapping("/api/model-trials")
@RequiredArgsConstructor
public class ModelUserController {

    private final ModeUserService modeUserService;

    @Operation(summary = "测试模型", description = "需要测试内容和模型的名称、模型名、接口地址、密钥。调用成功返回模型正文。")
    @PostMapping
    public ModelUserReply test(@Valid @RequestBody ModelUserRequest request) {
        return modeUserService.test(request.model(), request.message());
    }

    @Operation(summary = "测试模型配置", description = "用表单中的配置和一个已启用模型试一次调用，不保存配置。")
    @PostMapping("/configs")
    public ModelUserReply testConfig(@Valid @RequestBody ModelConfigUserRequest request) {
        return modeUserService.testConfig(request.modelId(), request.config(), request.message());
    }
}
