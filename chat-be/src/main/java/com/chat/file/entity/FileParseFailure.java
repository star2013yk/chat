package com.chat.file.entity;

/** 解析失败。fallback 为 true 时，PDF 和 OOXML 可以再交给 Tika。 */
public class FileParseFailure extends RuntimeException {

    private final boolean fallback;

    public FileParseFailure(String message, boolean fallback) {
        super(message);
        this.fallback = fallback;
    }

    public FileParseFailure(String message, boolean fallback, Throwable cause) {
        super(message, cause);
        this.fallback = fallback;
    }

    public boolean fallback() {
        return fallback;
    }
}
