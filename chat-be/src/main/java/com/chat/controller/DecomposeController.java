package com.chat.controller;

import com.chat.model.request.DecomposeRequest;
import com.chat.model.response.DecomposeResult;
import com.chat.service.DecomposeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/demo")
public class DecomposeController {

    private final DecomposeService decomposeService;

    @PostMapping("/decompose")
    public DecomposeResult decompose(@Valid @RequestBody DecomposeRequest request) {
        return decomposeService.run(request);
    }
}
