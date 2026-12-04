package com.chat.service;

import com.chat.openai.OpenAiChatService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ChatServiceTest {

    @Test
    void normalizeBaseUrlKeepsVersionSegment() {
        assertEquals("http://127.0.0.1:1234/v1", OpenAiChatService.normalizeBaseUrl("http://127.0.0.1:1234"));
        assertEquals("http://127.0.0.1:1234/v1", OpenAiChatService.normalizeBaseUrl("http://127.0.0.1:1234/"));
        assertEquals("http://127.0.0.1:1234/v1", OpenAiChatService.normalizeBaseUrl(" http://127.0.0.1:1234/v1/ "));
        assertEquals("https://dashscope.aliyuncs.com/compatible-mode/v1",
                OpenAiChatService.normalizeBaseUrl("https://dashscope.aliyuncs.com/compatible-mode"));
    }

    @Test
    void normalizeBaseUrlDropsCompletionsEndpoint() {
        // 直接粘完整接口地址时只保留根地址，避免 SDK 再拼一次 /chat/completions
        assertEquals("http://10.10.185.26:20000/v1",
                OpenAiChatService.normalizeBaseUrl("http://10.10.185.26:20000/v1/chat/completions"));
        assertEquals("http://10.10.185.26:20000/v1",
                OpenAiChatService.normalizeBaseUrl("http://10.10.185.26:20000/v1/chat/completions/"));
        assertEquals("http://10.10.185.26:20000/v1",
                OpenAiChatService.normalizeBaseUrl("http://10.10.185.26:20000/chat/completions"));
        assertEquals("http://127.0.0.1:1234/v1", OpenAiChatService.normalizeBaseUrl("http://127.0.0.1:1234/v1/completions"));
        assertEquals("http://10.10.185.26:20000/v2",
                OpenAiChatService.normalizeBaseUrl("http://10.10.185.26:20000/v2/chat/completions"));
    }

    @Test
    void normalizeBaseUrlKeepsNonDefaultVersionSegment() {
        assertEquals("http://127.0.0.1:1234/v2", OpenAiChatService.normalizeBaseUrl("http://127.0.0.1:1234/v2"));
        assertEquals("https://host/v1beta", OpenAiChatService.normalizeBaseUrl("https://host/v1beta"));
    }

    @Test
    void chatModelCanBeBuiltFromOptionsWithoutAutoConfiguration() {
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder();
        options.model("test-model");
        options.temperature(0.0);
        options.apiKey("test-key");
        options.baseUrl("http://127.0.0.1:9/v1");
        options.timeout(Duration.ofSeconds(5));
        options.maxRetries(0);
        OpenAiChatModel model = OpenAiChatModel.builder()
                .options(options.build())
                .build();
        assertNotNull(model);
    }
}
