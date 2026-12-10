package com.chat.file.parser;

import com.chat.file.FileKind;
import com.chat.file.FileParseFailure;
import com.chat.file.FileParser;
import org.apache.tika.exception.EncryptedDocumentException;
import org.apache.tika.exception.TikaException;
import org.apache.tika.exception.WriteLimitReachedException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
import java.io.IOException;

/** 旧版 Office 和主路径失败时的兜底。加密文件到这里同样直接失败。 */
@Component
public class TikaFileParser implements FileParser {

    private static final int MAX_CHARS = 2_000_000;

    private final AutoDetectParser parser = new AutoDetectParser();

    @Override
    public FileKind kind() {
        return FileKind.TIKA;
    }

    @Override
    public String parse(byte[] content, String filename) {
        BodyContentHandler handler = new BodyContentHandler(MAX_CHARS);
        Metadata metadata = new Metadata();
        if (filename != null && !filename.isBlank()) {
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, filename);
        }
        try {
            parser.parse(new ByteArrayInputStream(content), handler, metadata, new ParseContext());
            return handler.toString();
        } catch (WriteLimitReachedException exception) {
            throw new FileParseFailure("解析内容过长", false, exception);
        } catch (EncryptedDocumentException exception) {
            throw new FileParseFailure("文件已加密，无法解析", false, exception);
        } catch (TikaException | IOException | SAXException exception) {
            if (isEncrypted(exception)) {
                throw new FileParseFailure("文件已加密，无法解析", false, exception);
            }
            throw new FileParseFailure("无法解析", false, exception);
        }
    }

    private static boolean isEncrypted(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof EncryptedDocumentException) {
                return true;
            }
            String name = current.getClass().getName();
            if (name.endsWith("EncryptedDocumentException")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
