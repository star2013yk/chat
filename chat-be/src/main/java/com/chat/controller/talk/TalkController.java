package com.chat.controller.talk;

import com.chat.model.request.talk.TalkRequest;
import com.chat.model.response.talk.TalkReply;
import com.chat.service.talk.TalkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "普通对话接口", description = "用于测试client工厂")
@RestController
@RequestMapping("/api/talks")
@RequiredArgsConstructor
public class TalkController {

    private final TalkService talkService;

    @Operation(summary = "普通对话", description = "通过模型工厂生成client的测试")
    @PostMapping
    public TalkReply talk(@Valid @RequestBody TalkRequest request) {
        return talkService.reply(request);
    }
}
