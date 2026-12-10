package com.chat.file.parser;

import com.chat.file.FileKind;
import com.chat.file.FileParseFailure;
import com.chat.file.FileParser;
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

    @Override
    public FileKind kind() {
        return FileKind.OOXML;
    }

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

    private static String readDocx(byte[] content) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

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

    private static String readPptx(byte[] content) throws IOException {
        try (XMLSlideShow show = new XMLSlideShow(new ByteArrayInputStream(content));
             XSLFExtractor extractor = new XSLFExtractor(show)) {
            return extractor.getText();
        }
    }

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

    private static String extension(String filename) {
        int dot = filename == null ? -1 : filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
