package com.chat.file;

import com.chat.common.BadRequestException;
import com.chat.model.response.FileParseResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

/** 白名单分流：Markdown、PDF、OOXML、纯文本走专用解析器，其余白名单格式和主路径失败走 Tika。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileParseService {

    static final long MAX_BYTES = 20L * 1024 * 1024;

    private final FileParserFactory parsers;

    public FileParseResponse parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("请上传文件");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("文件不能超过 20MB");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = extension(filename);
        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        FileKind kind = kindOf(ext, mime);
        if (kind == null) {
            throw new BadRequestException("只支持 md、txt、pdf、docx、xlsx、pptx，以及旧版 doc、xls、ppt");
        }
        byte[] content = read(file);
        try {
            String text = readText(kind, content, filename);
            if (text == null || text.isBlank()) {
                throw new BadRequestException("无可提取文本");
            }
            return new FileParseResponse(filename, text.trim());
        } catch (FileParseFailure failure) {
            if (failure.fallback() && (kind == FileKind.PDF || kind == FileKind.OOXML)) {
                log.warn("主解析失败，改用 Tika: {}", filename, failure);
                return new FileParseResponse(filename, fallback(content, filename));
            }
            log.warn("文件解析失败: {}", filename, failure);
            throw new BadRequestException(failure.getMessage());
        }
    }

    private String readText(FileKind kind, byte[] content, String filename) {
        return parsers.of(kind).parse(content, filename);
    }

    private String fallback(byte[] content, String filename) {
        try {
            String text = parsers.of(FileKind.TIKA).parse(content, filename);
            if (text == null || text.isBlank()) {
                throw new BadRequestException("无可提取文本");
            }
            return text.trim();
        } catch (FileParseFailure failure) {
            log.warn("Tika 解析失败: {}", filename, failure);
            throw new BadRequestException(failure.getMessage());
        }
    }

    private static FileKind kindOf(String ext, String mime) {
        if ("md".equals(ext) || "markdown".equals(ext) || mime.startsWith("text/markdown")) {
            return FileKind.MARKDOWN;
        }
        return switch (ext) {
            case "pdf" -> FileKind.PDF;
            case "docx", "xlsx", "pptx" -> FileKind.OOXML;
            case "txt" -> FileKind.TEXT;
            case "doc", "xls", "ppt" -> FileKind.TIKA;
            default -> null;
        };
    }

    private static byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new BadRequestException("无法读取上传文件");
        }
    }

    private static String extension(String filename) {
        int slash = Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\'));
        String name = slash >= 0 ? filename.substring(slash + 1) : filename;
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
