package com.chat.file.parser;

import com.chat.file.entity.FileKind;
import com.chat.file.entity.FileParseFailure;
import com.chat.file.factory.FileParser;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 数字 PDF 用 PDFBox 抽文本。需要密码或抽出为空时不再交给 Tika。 */
@Component
public class PdfFileParser implements FileParser {

    static final int MAX_PAGES = 200;

    /** 当前解析器负责的文件类型。 */
    @Override
    public FileKind kind() {
        return FileKind.PDF;
    }

    /**
     * 抽取数字 PDF 的文本。
     * 超过 {@link #MAX_PAGES}、需要密码或没有可提取文本时直接失败，不改走 Tika；
     * 其他 IO 异常（例如文件损坏）可以改走 Tika。
     */
    @Override
    public String parse(byte[] content, String filename) {
        try (PDDocument document = Loader.loadPDF(content)) {
            int pages = document.getNumberOfPages();
            if (pages > MAX_PAGES) {
                throw new FileParseFailure("PDF 超过 " + MAX_PAGES + " 页，无法解析", false);
            }
            String text = new PDFTextStripper().getText(document);
            if (text == null || text.isBlank()) {
                throw new FileParseFailure("无可提取文本", false);
            }
            return text;
        } catch (FileParseFailure failure) {
            throw failure;
        } catch (InvalidPasswordException exception) {
            throw new FileParseFailure("文件已加密，无法解析", false, exception);
        } catch (IOException exception) {
            throw new FileParseFailure("无法解析", true, exception);
        }
    }
}
