package com.chat.file.factory;

import org.springframework.stereotype.Component;

import com.chat.file.entity.FileKind;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 按解析路径取出对应实现。每种路径只注册一个解析器。 */
@Component
public class FileParserFactory {

    private final Map<FileKind, FileParser> parsers;

    public FileParserFactory(List<FileParser> parsers) {
        Map<FileKind, FileParser> mapped = new EnumMap<>(FileKind.class);
        for (FileParser parser : parsers) {
            FileParser previous = mapped.put(parser.kind(), parser);
            if (previous != null) {
                throw new IllegalStateException("重复的文件解析器: " + parser.kind());
            }
        }
        this.parsers = Map.copyOf(mapped);
    }

    public FileParser of(FileKind kind) {
        FileParser parser = parsers.get(kind);
        if (parser == null) {
            throw new IllegalStateException("没有文件解析器: " + kind);
        }
        return parser;
    }
}
