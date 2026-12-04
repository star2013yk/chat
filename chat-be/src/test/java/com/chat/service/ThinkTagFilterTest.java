package com.chat.service;

import com.chat.openai.ThinkTagFilter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThinkTagFilterTest {

    @Test
    void dropsCompleteThinkBlockAcrossChunks() {
        ThinkTagFilter filter = new ThinkTagFilter();
        assertEquals("回答", filter.accept("回答"));
        assertEquals("", filter.accept("<thi"));
        assertEquals("", filter.accept("nk>先想"));
        assertEquals("", filter.accept("一下</thi"));
        assertEquals("后半", filter.accept("nk>后半"));
        assertEquals("", filter.finish());
    }

    @Test
    void keepsTextWhenTagNeverClosesUntilFinishOutsideThink() {
        ThinkTagFilter filter = new ThinkTagFilter();
        assertEquals("你好", filter.accept("你好<thi"));
        assertEquals("<thi", filter.finish());
    }

    @Test
    void discardsUnclosedThinkAtFinish() {
        ThinkTagFilter filter = new ThinkTagFilter();
        assertEquals("", filter.accept("<think>还在想"));
        assertEquals("", filter.finish());
    }
}
