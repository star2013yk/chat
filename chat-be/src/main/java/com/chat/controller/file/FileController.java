package com.chat.controller.file;

import com.chat.file.FileParseService;
import com.chat.model.response.FileParseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "文件解析", description = "上传文件并抽出可送给模型的纯文本")
@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileParseService files;

    @Operation(summary = "解析文件", description = "按扩展名选择解析器。Markdown、PDF、现代 Office 和 txt 走专用实现，旧版 Office 以及 PDF、Office 主路径失败时用 Tika。")
    @PostMapping(value = "/api/files/parse", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileParseResponse parse(@RequestParam("file") MultipartFile file) {
        return files.parse(file);
    }
}
