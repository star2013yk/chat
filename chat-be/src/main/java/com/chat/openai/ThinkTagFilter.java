package com.chat.openai;

/** 流式输出时丢掉完整的 think 标签，未闭合的标签先留在缓冲里。 */
public class ThinkTagFilter {

    private static final String OPEN = "<think>";
    private static final String CLOSE = "</think>";

    private final StringBuilder pending = new StringBuilder();
    private boolean inside;

    public String accept(String delta) {
        if (delta == null || delta.isEmpty()) {
            return "";
        }
        pending.append(delta);
        StringBuilder visible = new StringBuilder();
        while (!pending.isEmpty()) {
            String buffer = pending.toString();
            if (inside) {
                int end = buffer.indexOf(CLOSE);
                if (end < 0) {
                    keepPossibleTag(buffer, CLOSE);
                    break;
                }
                pending.delete(0, end + CLOSE.length());
                inside = false;
                continue;
            }
            int start = buffer.indexOf(OPEN);
            if (start < 0) {
                int keep = partialSuffix(buffer, OPEN);
                if (buffer.length() > keep) {
                    visible.append(buffer, 0, buffer.length() - keep);
                }
                keepTail(buffer, keep);
                break;
            }
            if (start > 0) {
                visible.append(buffer, 0, start);
            }
            pending.delete(0, start + OPEN.length());
            inside = true;
        }
        return visible.toString();
    }

    /** 流结束时吐出还没被判定为标签的尾巴。思考段没闭合则整段丢弃。 */
    public String finish() {
        if (inside) {
            pending.setLength(0);
            return "";
        }
        String rest = pending.toString();
        pending.setLength(0);
        return rest;
    }

    private void keepPossibleTag(String buffer, String tag) {
        keepTail(buffer, partialSuffix(buffer, tag));
    }

    private void keepTail(String buffer, int keep) {
        pending.setLength(0);
        if (keep > 0) {
            pending.append(buffer.substring(buffer.length() - keep));
        }
    }

    private static int partialSuffix(String buffer, String tag) {
        int max = Math.min(buffer.length(), tag.length() - 1);
        for (int length = max; length > 0; length--) {
            if (tag.startsWith(buffer.substring(buffer.length() - length))) {
                return length;
            }
        }
        return 0;
    }
}
