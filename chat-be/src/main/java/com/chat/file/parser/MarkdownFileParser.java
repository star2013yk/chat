package com.chat.file.parser;

import com.chat.file.entity.FileKind;
import com.chat.file.entity.FileParseFailure;
import com.chat.file.factory.FileParser;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** Markdown 按标题切开后再按原顺序拼回一段，聊天只要上下文文本。 */
@Component
public class MarkdownFileParser implements FileParser {

    /** 当前解析器负责的文件类型。 */
    @Override
    public FileKind kind() {
        return FileKind.MARKDOWN;
    }

    /**
     * 抽取 Markdown 正文文本。
     * 任何解析异常都不再改走 Tika。
     */
    @Override
    public String parse(byte[] content, String filename) {
        try {
            ByteArrayResource resource = new ByteArrayResource(content) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
            MarkdownDocumentReader reader = new MarkdownDocumentReader(resource, MarkdownDocumentReaderConfig.defaultConfig());
            return reader.get().stream()
                    .map(Document::getText)
                    .filter(text -> text != null && !text.isBlank())
                    .collect(Collectors.joining("\n\n"));
        } catch (RuntimeException exception) {
            throw new FileParseFailure("无法解析", false, exception);
        }
    }
}
