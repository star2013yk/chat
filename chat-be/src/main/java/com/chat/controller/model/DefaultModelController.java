package com.chat.controller.model;


import com.chat.openai.model.DefaultModelSnapshot;
import com.chat.service.model.DefaultModelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "默认模型相关接口", description = "维护默认模型相关接口")
@RestController
@RequestMapping("/api/default")
@RequiredArgsConstructor
public class DefaultModelController {

    private final DefaultModelService service;

    @Operation(summary = "查看 Redis 默认模型", description = "返回当前写入 Redis 的默认模型。还没有设置时返回 204。")
    @GetMapping
    public ResponseEntity<DefaultModelSnapshot> currentDefault() {
        DefaultModelSnapshot snapshot = service.current();
        if (snapshot == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(snapshot);
    }

    @Operation(summary = "设为默认模型", description = "把这个模型写入 Redis。缓存里只有模型信息。")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void useDefault(@Parameter(description = "模型主键") @PathVariable long id) {
        service.useModel(id);
    }
}
