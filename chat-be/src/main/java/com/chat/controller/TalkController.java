package com.chat.controller;

import com.chat.model.request.TalkRequest;
import com.chat.model.response.TalkReply;
import com.chat.service.TalkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "普通对话接口", description = "用于测试client工厂")
@RestController
@RequiredArgsConstructor
public class TalkController {

    private final TalkService talkService;

    @Operation(summary = "普通对话", description = "通过模型工厂生成client的测试")
    @PostMapping("/api/talk")
    public TalkReply talk(@Valid @RequestBody TalkRequest request) {
        return talkService.reply(request);
    }
}
