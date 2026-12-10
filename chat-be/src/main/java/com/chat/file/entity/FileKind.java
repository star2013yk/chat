package com.chat.file.entity;

/** 解析路径。先专用实现，PDF 和 OOXML 失败时才落到 Tika。 */
public enum FileKind {
    MARKDOWN,
    PDF,
    OOXML,
    TEXT,
    TIKA
}
