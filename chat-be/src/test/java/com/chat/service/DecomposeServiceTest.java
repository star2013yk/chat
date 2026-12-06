package com.chat.service;

import com.chat.common.BadRequestException;
import com.chat.model.AiModel;
import com.chat.model.request.DecomposeRequest;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.DecomposeResult;
import com.chat.openai.OpenAiChatService;
import com.chat.openai.model.OpenAiCompletion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DecomposeServiceTest {

    @Mock
    private AiModelService modelService;
    @Mock
    private AiModelConfigService configService;
    @Mock
    private OpenAiChatService openAiChatService;

    private DecomposeService service;
    private AiModel planner;
    private AiModel executor;
    private AiModelConfig plannerConfig;
    private AiModelConfig executorConfig;

    @BeforeEach
    void setUp() {
        service = new DecomposeService(modelService, configService, openAiChatService);
        planner = model(1L);
        executor = model(2L);
        plannerConfig = config(10L, 1L);
        executorConfig = config(20L, 2L);
    }

    @Test
    void runsEachStepOnItsOwnThenSummarizesKnownResults() {
        stubModels();
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenReturn(completion("1. 3加5等于多少\n2. 8减1等于多少"));
        when(openAiChatService.complete(eq(executor), eq(executorConfig), contains("只回答这一个问题"), eq("问题：3加5等于多少")))
                .thenReturn(completion("答案：8"));
        when(openAiChatService.complete(eq(executor), eq(executorConfig), contains("只回答这一个问题"), eq("问题：8减1等于多少")))
                .thenReturn(completion("答案：7"));
        when(openAiChatService.complete(eq(executor), eq(executorConfig), contains("最终数字"), contains("已知结果：8")))
                .thenReturn(completion("答案：7"));

        DecomposeResult result = service.run(request());

        assertEquals("decompose", result.mode());
        assertNull(result.reason());
        assertEquals(2, result.plan().size());
        assertEquals("8", result.steps().get(0).answer());
        assertEquals("7", result.steps().get(1).answer());
        assertEquals("7", result.finalAnswer());
        verify(openAiChatService, never()).complete(
                eq(executor), eq(executorConfig), contains("只回答这一个问题"), contains("已知结果"));
    }

    @Test
    void keepsOnlyTheFirstFiveSteps() {
        stubModels();
        String plan = IntStream.rangeClosed(1, 6)
                .mapToObj(index -> index + ". 计算 " + index + " 加 1")
                .collect(Collectors.joining("\n"));
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenReturn(completion(plan));
        when(openAiChatService.complete(eq(executor), eq(executorConfig), contains("只回答这一个问题"), anyString()))
                .thenReturn(completion("答案：1"));
        when(openAiChatService.complete(eq(executor), eq(executorConfig), contains("最终数字"), anyString()))
                .thenReturn(completion("答案：1"));

        DecomposeResult result = service.run(request());

        assertEquals(DecomposeService.MAX_STEPS, result.plan().size());
        assertEquals(DecomposeService.MAX_STEPS, result.steps().size());
    }

    @Test
    void fallsBackWhenThePlanIsEmpty() {
        stubModels();
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenReturn(completion("这道题不好拆"));
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("列式"), anyString()))
                .thenReturn(completion("答案：9"));

        DecomposeResult result = service.run(request());

        assertEquals("cot", result.mode());
        assertEquals("解析为空", result.reason());
        assertEquals("9", result.finalAnswer());
        assertTrue(result.steps().isEmpty());
        verify(openAiChatService, never()).complete(eq(executor), eq(executorConfig), anyString(), anyString());
    }

    @Test
    void fallsBackWhenAStepHasNoNumber() {
        stubModels();
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenReturn(completion("1. 把剩下的加上\n2. 再处理上一步"));
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("列式"), anyString()))
                .thenReturn(completion("答案：1"));

        DecomposeResult result = service.run(request());

        assertEquals("cot", result.mode());
        assertEquals("子问题不包含具体数值", result.reason());
    }

    @Test
    void fallsBackWhenOnlyOneStepIsPlanned() {
        stubModels();
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenReturn(completion("1. 3加5等于多少"));
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("列式"), anyString()))
                .thenReturn(completion("答案：8"));

        DecomposeResult result = service.run(request());

        assertEquals("仅拆出一步", result.reason());
        assertEquals("8", result.finalAnswer());
    }

    @Test
    void fallsBackWhenPlanningThrows() {
        stubModels();
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenThrow(new IllegalStateException("超时"));
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("列式"), anyString()))
                .thenReturn(completion("<think>答案：1</think>\n答案：4"));

        DecomposeResult result = service.run(request());

        assertEquals("cot", result.mode());
        assertEquals("异常：超时", result.reason());
        assertEquals("4", result.finalAnswer());
    }

    @Test
    void keepsACotResultWhenTheFallbackAlsoFails() {
        stubModels();
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("把问题拆成"), anyString()))
                .thenThrow(new IllegalStateException("超时"));
        when(openAiChatService.complete(eq(planner), eq(plannerConfig), contains("列式"), anyString()))
                .thenThrow(new IllegalStateException("兜底也失败"));

        DecomposeResult result = service.run(request());

        assertEquals("cot", result.mode());
        assertEquals("无法确定", result.finalAnswer());
        assertTrue(result.reason().contains("超时"));
        assertTrue(result.reason().contains("兜底也失败"));
    }

    @Test
    void rejectsADisabledModelBeforeCallingTheModel() {
        when(modelService.require(1L)).thenReturn(new AiModel(
                1L, "规划", "planner", "http://127.0.0.1:1234", "key", 0.2, 8192, 30, false, null, null, null));

        assertThrows(BadRequestException.class, () -> service.run(request()));
        verifyNoInteractions(openAiChatService);
    }

    @Test
    void rejectsAConfigThatBelongsToAnotherModel() {
        when(modelService.require(1L)).thenReturn(planner);
        when(configService.requireEnabled(10L)).thenReturn(config(10L, 99L));

        BadRequestException exception = assertThrows(BadRequestException.class, () -> service.run(request()));

        assertEquals("这个配置不属于所选模型", exception.getMessage());
        verifyNoInteractions(openAiChatService);
    }

    private void stubModels() {
        when(modelService.require(1L)).thenReturn(planner);
        when(modelService.require(2L)).thenReturn(executor);
        when(configService.requireEnabled(10L)).thenReturn(plannerConfig);
        when(configService.requireEnabled(20L)).thenReturn(executorConfig);
    }

    private static DecomposeRequest request() {
        return new DecomposeRequest("小明有 3 个苹果又买了 5 个", 1L, 10L, 2L, 20L);
    }

    private static OpenAiCompletion completion(String text) {
        return new OpenAiCompletion(text, 1, 1, 1);
    }

    private static AiModel model(long id) {
        return new AiModel(id, "模型" + id, "code-" + id, "http://127.0.0.1:1234", "key", 0.2, 8192, 30, true, null, null, null);
    }

    private static AiModelConfig config(long id, long modelId) {
        return new AiModelConfig(id, modelId, "模型", "默认", "", null, null, true, null, null);
    }
}
