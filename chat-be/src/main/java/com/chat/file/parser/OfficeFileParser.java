package com.chat.file.parser;

import com.chat.file.entity.FileKind;
import com.chat.file.entity.FileParseFailure;
import com.chat.file.factory.FileParser;

import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xslf.extractor.XSLFExtractor;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 只处理现代 Office（docx / xlsx / pptx）。加密文件不改走 Tika。 */
@Component
public class OfficeFileParser implements FileParser {

    static {
        ZipSecureFile.setMinInflateRatio(0.01d);
        ZipSecureFile.setMaxEntrySize(64L * 1024 * 1024);
    }

    /** 当前解析器负责的文件类型。 */
    @Override
    public FileKind kind() {
        return FileKind.OOXML;
    }

    /**
     * 按扩展名抽取 docx / xlsx / pptx 的文本。
     * 扩展名不支持、压缩炸弹以外的普通异常可以改走 Tika；
     * 文件加密或压缩炸弹时直接失败。
     */
    @Override
    public String parse(byte[] content, String filename) {
        String ext = extension(filename);
        try {
            return switch (ext) {
                case "docx" -> readDocx(content);
                case "xlsx" -> readXlsx(content);
                case "pptx" -> readPptx(content);
                default -> throw new FileParseFailure("无法解析", true);
            };
        } catch (FileParseFailure failure) {
            throw failure;
        } catch (EncryptedDocumentException exception) {
            throw new FileParseFailure("文件已加密，无法解析", false, exception);
        } catch (IOException | RuntimeException exception) {
            if (isZipBomb(exception)) {
                throw new FileParseFailure("无法解析", false, exception);
            }
            throw new FileParseFailure("无法解析", true, exception);
        }
    }

    /** 抽取 Word 正文（含表格）文本。 */
    private static String readDocx(byte[] content) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    /** 逐个工作表输出：第一行为表名，之后每行单元格用制表符分隔。 */
    private static String readXlsx(byte[] content) throws IOException {
        DataFormatter formatter = new DataFormatter();
        StringBuilder text = new StringBuilder();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            for (Sheet sheet : workbook) {
                if (!text.isEmpty()) {
                    text.append('\n');
                }
                text.append(sheet.getSheetName()).append('\n');
                for (Row row : sheet) {
                    List<String> cells = new ArrayList<>();
                    for (Cell cell : row) {
                        cells.add(formatter.formatCellValue(cell).trim());
                    }
                    text.append(String.join("\t", cells)).append('\n');
                }
            }
        }
        return text.toString();
    }

    /** 抽取 PowerPoint 各页文本。 */
    private static String readPptx(byte[] content) throws IOException {
        try (XMLSlideShow show = new XMLSlideShow(new ByteArrayInputStream(content));
             XSLFExtractor extractor = new XSLFExtractor(show)) {
            return extractor.getText();
        }
    }

    /** 沿异常链查找 POI 的 zip bomb 提示。 */
    private static boolean isZipBomb(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains("zip bomb")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /** 取小写扩展名，没有扩展名时返回空串。 */
    private static String extension(String filename) {
        int dot = filename == null ? -1 : filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
