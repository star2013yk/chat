package com.chat.service;

import com.chat.common.BadRequestException;
import com.chat.model.AiModel;
import com.chat.model.request.DecomposeRequest;
import com.chat.model.response.AiModelConfig;
import com.chat.model.response.DecomposeResult;
import com.chat.model.response.DecomposeResult.StepResult;
import com.chat.openai.OpenAiChatService;
import com.chat.openai.model.OpenAiCompletion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** 规划、执行、汇总。闸门不过或调用失败时退回一次完整解题。 */
@Service
@RequiredArgsConstructor
public class DecomposeService {

    static final int MAX_STEPS = 5;

    private static final String PLAN_SYSTEM = """
            把问题拆成 2~5 个可以直接计算的小问题，每行一个，用 1. 2. 编号。
            每个小问题必须把已知数值写进去，不允许出现「上一步」「剩下的」这类指代。
            只输出列表，不要标题、不要解释、不要总结。
            """;

    private static final String EXEC_SYSTEM = """
            只回答这一个问题，不要复述题目，不要解释你的方法。
            最后单独一行输出：答案：<纯数字，不带单位>
            如果已知信息不足以计算，输出：答案：无法确定
            """;

    private static final String SUM_SYSTEM =
            "根据已知结果回答原问题，只输出最终数字，不带单位、不带解释。";

    private static final String COT_SYSTEM =
            "你是严谨的数学解题助手，按【已知】【列式】【计算】【结论】分步回答，最后单独一行输出：答案：<纯数字>";

    private final AiModelService modelService;
    private final AiModelConfigService configService;
    private final OpenAiChatService openAiChatService;

    public DecomposeResult run(DecomposeRequest request) {
        AiModel planner = enabledModel(request.plannerModelId());
        AiModelConfig plannerConfig = matchingConfig(planner, request.plannerConfigId());
        AiModel executor = enabledModel(request.executorModelId());
        AiModelConfig executorConfig = matchingConfig(executor, request.executorConfigId());
        String question = request.question().trim();
        try {
            OpenAiCompletion planned = openAiChatService.complete(planner, plannerConfig, PLAN_SYSTEM, question);
            List<String> steps = DecomposeTexts.parse(planned.text());
            if (steps.isEmpty()) {
                return fallback(question, planner, plannerConfig, "解析为空");
            }
            if (!DecomposeTexts.allSelfContained(steps)) {
                return fallback(question, planner, plannerConfig, "子问题不包含具体数值");
            }
            if (steps.size() == 1) {
                return fallback(question, planner, plannerConfig, "仅拆出一步");
            }
            if (steps.size() > MAX_STEPS) {
                steps = List.copyOf(steps.subList(0, MAX_STEPS));
            }

            StringBuilder known = new StringBuilder();
            List<StepResult> results = new ArrayList<>();
            for (String step : steps) {
                OpenAiCompletion out = openAiChatService.complete(executor, executorConfig, EXEC_SYSTEM, "问题：" + step);
                String raw = DecomposeTexts.stripThinking(out.text());
                String answer = DecomposeTexts.extractAnswer(raw);
                results.add(new StepResult(step, raw, answer));
                known.append("\n已知结果：").append(answer);
            }

            OpenAiCompletion summary = openAiChatService.complete(
                    executor, executorConfig, SUM_SYSTEM, question + "\n" + known);
            String finalAnswer = DecomposeTexts.extractAnswer(summary.text());
            return new DecomposeResult(question, "decompose", steps, results, finalAnswer, null);
        } catch (Exception exception) {
            return fallback(question, planner, plannerConfig, "异常：" + message(exception));
        }
    }

    private DecomposeResult fallback(String question, AiModel planner, AiModelConfig plannerConfig, String reason) {
        try {
            OpenAiCompletion text = openAiChatService.complete(planner, plannerConfig, COT_SYSTEM, question);
            return new DecomposeResult(
                    question, "cot", List.of(), List.of(), DecomposeTexts.extractAnswer(text.text()), reason);
        } catch (Exception exception) {
            return new DecomposeResult(
                    question,
                    "cot",
                    List.of(),
                    List.of(),
                    "无法确定",
                    reason + "；兜底失败：" + message(exception));
        }
    }

    private AiModel enabledModel(long id) {
        AiModel model = modelService.require(id);
        if (!model.enabled()) {
            throw new BadRequestException("这个模型已停用");
        }
        return model;
    }

    private AiModelConfig matchingConfig(AiModel model, long configId) {
        AiModelConfig config = configService.requireEnabled(configId);
        if (!model.id().equals(config.modelId())) {
            throw new BadRequestException("这个配置不属于所选模型");
        }
        return config;
    }

    private static String message(Exception exception) {
        String text = exception.getMessage();
        return text == null || text.isBlank() ? exception.getClass().getSimpleName() : text;
    }
}
