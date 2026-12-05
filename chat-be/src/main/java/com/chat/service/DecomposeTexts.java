package com.chat.service;

import java.util.List;
import java.util.regex.Pattern;

/** 问题拆解里与模型无关的解析、自洽校验和答案抽取。 */
final class DecomposeTexts {

    private static final Pattern THINKING = Pattern.compile("(?s)<think>.*?</think>");
    private static final Pattern ANSWER = Pattern.compile("答案[:：]\\s*(-?[\\d,]+(?:\\.\\d+)?)");
    private static final Pattern NUMBER = Pattern.compile("-?\\d[\\d,]*(?:\\.\\d+)?");

    private DecomposeTexts() {
    }

    static String stripThinking(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String cleaned = THINKING.matcher(text).replaceAll("");
        int open = cleaned.indexOf("<think>");
        if (open >= 0) {
            cleaned = cleaned.substring(0, open);
        }
        return cleaned.trim();
    }

    static List<String> parse(String plan) {
        String cleaned = stripThinking(plan);
        if (cleaned.isEmpty()) {
            return List.of();
        }
        return cleaned.lines()
                .map(String::trim)
                .map(line -> line.replaceAll("^[*#\\s-]+", ""))
                .filter(line -> line.matches("^\\d+[.、:：].+"))
                .map(line -> line.replaceFirst("^\\d+[.、:：]\\s*", ""))
                .map(line -> line.replaceAll("[*\\s]+$", ""))
                .filter(line -> !line.isEmpty())
                .toList();
    }

    static boolean allSelfContained(List<String> steps) {
        return steps.stream().allMatch(step -> step.matches(".*\\d.*"));
    }

    static String extractAnswer(String text) {
        String cleaned = stripThinking(text);
        if (cleaned.isEmpty() || cleaned.contains("无法确定")) {
            return "无法确定";
        }
        var matched = ANSWER.matcher(cleaned);
        if (matched.find()) {
            return matched.group(1).replace(",", "");
        }
        var numbers = NUMBER.matcher(cleaned);
        String last = null;
        while (numbers.find()) {
            last = numbers.group();
        }
        return last == null ? "无法确定" : last.replace(",", "");
    }
}
