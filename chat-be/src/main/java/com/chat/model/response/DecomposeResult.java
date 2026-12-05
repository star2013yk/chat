package com.chat.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "问题拆解结果")
public record DecomposeResult(
        @Schema(description = "原问题") String question,
        @Schema(description = "本次走法", allowableValues = {"decompose", "cot"}) String mode,
        @Schema(description = "拆出的子问题") List<String> plan,
        @Schema(description = "每一步的执行结果") List<StepResult> steps,
        @Schema(description = "最终答案") String finalAnswer,
        @Schema(description = "退回逐步解题的原因，完整拆解时为空") String reason) {

    @Schema(description = "一个子问题的执行结果")
    public record StepResult(
            @Schema(description = "子问题") String step,
            @Schema(description = "模型原文，已去掉思考标签") String raw,
            @Schema(description = "抽出的答案") String answer) {
    }
}
