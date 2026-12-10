package com.chat.file.parser;

import com.chat.file.FileKind;
import com.chat.file.FileParseFailure;
import com.chat.file.FileParser;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** 纯文本按 BOM 或 UTF-8 读取，读不了再按 GB18030。不进入 Tika。 */
@Component
public class TextFileParser implements FileParser {

    @Override
    public FileKind kind() {
        return FileKind.TEXT;
    }

    @Override
    public String parse(byte[] content, String filename) {
        try {
            return decode(content);
        } catch (RuntimeException exception) {
            throw new FileParseFailure("无法解析", false, exception);
        }
    }

    private static String decode(byte[] content) {
        if (content.length >= 3
                && (content[0] & 0xFF) == 0xEF
                && (content[1] & 0xFF) == 0xBB
                && (content[2] & 0xFF) == 0xBF) {
            return new String(content, 3, content.length - 3, StandardCharsets.UTF_8);
        }
        if (content.length >= 2 && (content[0] & 0xFF) == 0xFF && (content[1] & 0xFF) == 0xFE) {
            return new String(content, StandardCharsets.UTF_16LE);
        }
        if (content.length >= 2 && (content[0] & 0xFF) == 0xFE && (content[1] & 0xFF) == 0xFF) {
            return new String(content, StandardCharsets.UTF_16BE);
        }
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return decoder.decode(ByteBuffer.wrap(content)).toString();
        } catch (CharacterCodingException exception) {
            return new String(content, Charset.forName("GB18030"));
        }
    }
}
