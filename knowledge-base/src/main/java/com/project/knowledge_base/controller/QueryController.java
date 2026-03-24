package com.project.knowledge_base.controller;


import com.project.knowledge_base.model.QueryRequest;
import com.project.knowledge_base.service.QueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/query")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class QueryController {

    private final QueryService queryService;

    @PostMapping
    public ResponseEntity<Map<String, String>> query(
            @RequestBody QueryRequest request) {

        if (request.getQuestion() == null || request.getQuestion().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Question cannot be empty"));
        }

        String answer = queryService.query(request.getQuestion());
        return ResponseEntity.ok(Map.of("answer", answer));
    }
}
