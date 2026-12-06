package com.chat.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecomposeTextsTest {

    @Test
    void parsesNumberedLinesAndDropsProse() {
        String plan = """
                下面是步骤
                **1. 3 加 5**
                - 2、用 8 减去 1
                总结：完成
                """;

        assertEquals(List.of("3 加 5", "用 8 减去 1"), DecomposeTexts.parse(plan));
    }

    @Test
    void dropsThinkBlockBeforeParsing() {
        String plan = "<think>1. 先随便写 9</think>\n1. 计算 3+5\n2. 计算 8-1";

        assertEquals(List.of("计算 3+5", "计算 8-1"), DecomposeTexts.parse(plan));
    }

    @Test
    void rejectsStepsWithoutDigits() {
        assertFalse(DecomposeTexts.allSelfContained(List.of("3 加 5", "把上一步翻倍")));
        assertTrue(DecomposeTexts.allSelfContained(List.of("3 加 5", "8 减 1")));
    }

    @Test
    void prefersAnswerLineAndStripsGroupingComma() {
        assertEquals("1234.5", DecomposeTexts.extractAnswer("过程略\n答案：1,234.5 元"));
    }

    @Test
    void returnsUndeterminedWhenTheModelSaysSo() {
        assertEquals("无法确定", DecomposeTexts.extractAnswer("答案：无法确定"));
    }

    @Test
    void usesTheLastNumberWhenThereIsNoAnswerLine() {
        assertEquals("4", DecomposeTexts.extractAnswer("先得到 3，再得到 4"));
    }

    @Test
    void ignoresNumbersInsideThinkTags() {
        assertEquals("2", DecomposeTexts.extractAnswer("<think>答案：1</think>\n答案：2"));
    }

    @Test
    void dropsAnUnclosedThinkBlock() {
        assertEquals("2", DecomposeTexts.extractAnswer("答案：2\n<think>答案：9"));
    }
}
