package com.chat.file;

/** 一种文件的文本抽取。失败时用 {@link FileParseFailure} 说明能不能改走兜底。 */
public interface FileParser {

    FileKind kind();

    String parse(byte[] content, String filename);
}
