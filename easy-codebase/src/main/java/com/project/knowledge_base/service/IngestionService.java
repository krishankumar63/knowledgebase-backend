package com.project.easy_codebase.service;

import com.project.easy_codebase.model.PdfChunk;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    // LangChain4j's built-in PDF parser
    private final ApachePdfBoxDocumentParser pdfParser = new ApachePdfBoxDocumentParser();

    @Async
    public void ingestPdfs(List<MultipartFile> files) {
        for (MultipartFile file : files) {
            try {
                log.info("Processing: {}", file.getOriginalFilename());
                processPdf(file);
                log.info("Done: {}", file.getOriginalFilename());
            } catch (Exception e) {
                log.error("Failed to process: {}", file.getOriginalFilename(), e);
            }
        }
    }

    private void processPdf(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();

        // 1. Parse PDF → LangChain4j Document
        Document document = pdfParser.parse(file.getInputStream());

        // 2. Split into chunks — 500 tokens, 50 token overlap for context continuity
        var splitter = DocumentSplitters.recursive(500, 50);
        List<TextSegment> segments = splitter.split(document);

        // 3. Attach metadata to each chunk — this is what powers citations
        for (int i = 0; i < segments.size(); i++) {
            TextSegment segment = segments.get(i);

            // Build metadata — page number comes from PDFBox parser automatically
            String pageNum = segment.metadata().getString("page_number") != null
                    ? segment.metadata().getString("page_number")
                    : "unknown";

            TextSegment enriched = TextSegment.from(
                    segment.text(),
                    Metadata.from(Map.of(
                            "filename",   filename,
                            "page",       pageNum,
                            "chunkIndex", String.valueOf(i)
                    ))
            );

            // 4. Embed + store in Pinecone
            Embedding embedding = embeddingModel.embed(enriched).content();
            embeddingStore.add(embedding, enriched);

            log.debug("Stored chunk {}/{} from {}", i + 1, segments.size(), filename);
        }
    }
}