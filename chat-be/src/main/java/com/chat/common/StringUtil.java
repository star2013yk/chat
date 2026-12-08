package com.chat.common;

import java.util.regex.Pattern;

public final class StringUtil {

    private static final Pattern THINKING = Pattern.compile("(?s)<think>.*?</think>");

    private StringUtil() {
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /** 去掉思考标签。正文为空时返回固定说明。 */
    public static String stripThinking(String text) {
        if (!hasText(text)) {
            return "模型没有返回内容";
        }
        String cleaned = THINKING.matcher(text).replaceAll("").trim();
        return cleaned.isEmpty() ? "模型没有返回内容" : cleaned;
    }

    /** 去掉字符串最后的/ */
    public static String stripTrailingSlashes(String value) {
        String trimmed = value;
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
