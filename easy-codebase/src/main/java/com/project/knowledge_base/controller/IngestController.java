package com.project.easy_codebase.controller;

import com.project.easy_codebase.service.IngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/ingest")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class IngestController {

    private final IngestionService ingestionService;

    @PostMapping("/pdfs")
    public ResponseEntity<Map<String, String>> ingestPdfs(
            @RequestParam("files") List<MultipartFile> files) {

        // Validate all files are PDFs
        List<String> invalid = new ArrayList<>();

        for (MultipartFile file : files) {
            String name = file.getOriginalFilename();

            if (!name.endsWith(".pdf")) {
                invalid.add(name);
            }
        }

        if (!invalid.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Only PDF files allowed. Invalid: " + invalid)
            );
        }

        if (files.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "No files uploaded")
            );
        }

        ingestionService.ingestPdfs(files);  // async

        return ResponseEntity.ok(Map.of(
                "message", "Processing " + files.size() + " PDF(s). Ask questions anytime."
        ));
    }
}
