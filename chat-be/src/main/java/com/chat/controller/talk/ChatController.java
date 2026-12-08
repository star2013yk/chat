package com.chat.controller.talk;

import com.chat.model.request.talk.ChatRequest;
import com.chat.model.response.talk.ChatReply;
import com.chat.service.talk.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

@Tag(name = "对话接口", description = "用于对话的接口")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatService chatService;


    @Operation(summary = "普通对话", description = "模型一次性回答完返回对话内容")
    @PostMapping
    public ChatReply chat(@Valid @RequestBody ChatRequest request) {
        return chatService.reply(request);
    }

    @Operation(summary = "流式对话", description = "模型生成一点回复一点类似打字机")
    @PostMapping(path = "/streams", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        // 每收到一段就写出并刷新，避免攒完整段回复后一次返回
        SseEmitter emitter = new SseEmitter(Duration.ofMinutes(10).toMillis());
        AtomicReference<Disposable> subscription = new AtomicReference<>();
        Runnable dispose = () -> {
            Disposable disposable = subscription.get();
            if (disposable != null) {
                disposable.dispose();
            }
        };
        emitter.onCompletion(dispose);
        emitter.onTimeout(() -> {
            dispose.run();
            emitter.complete();
        });
        emitter.onError(exception -> dispose.run());
        var events = chatService.stream(request);
        Schedulers.boundedElastic().schedule(() -> subscription.set(events.subscribe(
                event -> {
                    try {
                        emitter.send(SseEmitter.event().name(event.type()).data(event, MediaType.APPLICATION_JSON));
                    } catch (IOException exception) {
                        emitter.completeWithError(exception);
                    }
                },
                emitter::completeWithError,
                emitter::complete)));
        return emitter;
    }
}
