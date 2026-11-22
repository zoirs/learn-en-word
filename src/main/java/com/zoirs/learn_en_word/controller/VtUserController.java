package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.req.VtUserCreateReq;
import com.zoirs.learn_en_word.req.VtUserCreateResponse;
import com.zoirs.learn_en_word.service.VtUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vt/users")
@RequiredArgsConstructor
@Tag(name = "VT Users", description = "Extension user registration")
public class VtUserController {

    private final VtUserService vtUserService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an extension user and return its UUID and token")
    public VtUserCreateResponse create(@Valid @RequestBody VtUserCreateReq request) {
        return vtUserService.create(request);
    }
}
