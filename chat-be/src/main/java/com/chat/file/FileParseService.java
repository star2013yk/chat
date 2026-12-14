package com.chat.file;

import java.io.IOException;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.chat.common.BadRequestException;
import com.chat.common.StringUtil;
import com.chat.file.entity.FileKind;
import com.chat.file.entity.FileParseFailure;
import com.chat.file.factory.FileParserFactory;
import com.chat.model.response.FileParseResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** 白名单分流：Markdown、PDF、OOXML、纯文本走专用解析器，其余白名单格式和主路径失败走 Tika。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileParseService {

    static final long MAX_BYTES = 20L * 1024 * 1024;

    private final FileParserFactory parsers;

    public FileParseResponse parse(MultipartFile file) {
        // 空文件直接拒绝
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("请上传文件");
        }
        // 超过 20MB 不解析
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("文件不能超过 20MB");
        }
        // 获取文件名
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        // 获取文件尾部类型
        String ext = StringUtil.extension(filename);
        // 获取 MIME，用来补识别 Markdown
        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        // 按扩展名和 MIME 分流到对应解析器
        FileKind kind = kindOf(ext, mime);
        if (kind == null) {
            throw new BadRequestException("只支持 md、txt、pdf、docx、xlsx、pptx，以及旧版 doc、xls、ppt");
        }
        // 读入内存后再交给解析器
        byte[] content = read(file);
        try {
            // 走白名单对应的主解析器
            //按文件类型取出对应解析器并提取文本。
            String text = parsers.of(kind).parse(content, filename);;
            if (text == null || text.isBlank()) {
                throw new BadRequestException("无可提取文本");
            }
            return new FileParseResponse(filename, text.trim());
        } catch (FileParseFailure failure) {
            // PDF / OOXML 主路径失败时改用 Tika
            if (failure.fallback() && (kind == FileKind.PDF || kind == FileKind.OOXML)) {
                log.warn("主解析失败，改用 Tika: {}", filename, failure);
                return new FileParseResponse(filename, fallback(content, filename));
            }
            log.warn("文件解析失败: {}", filename, failure);
            throw new BadRequestException(failure.getMessage());
        }
    }

    /** PDF / OOXML 主解析失败后的 Tika 兜底。 */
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

    /** 扩展名优先，Markdown 额外看 MIME；不在白名单则返回 null。 */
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

    /** 把上传文件读成字节数组，读失败转成业务错误。 */
    private static byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new BadRequestException("无法读取上传文件");
        }
    }

}
