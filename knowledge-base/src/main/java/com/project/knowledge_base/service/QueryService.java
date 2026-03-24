package com.project.knowledge_base.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QueryService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ChatLanguageModel chatModel;

    private static final String SYSTEM_PROMPT = """
            You are a helpful knowledge base assistant.
            Answer the user's question using ONLY the provided document context below.
            
            Rules:
            - Always cite your sources like this: [filename, page X]
            - If multiple documents support the answer, cite all of them
            - If the answer is not in the context, say "I couldn't find this in the uploaded documents."
            - Be concise and clear
            - Use bullet points for multi-part answers
            """;

    public String query(String question) {
        // 1. Embed the question
        Embedding questionEmbedding = embeddingModel.embed(question).content();

        // 2. Fetch top 5 relevant chunks from Pinecone
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(questionEmbedding)
                .maxResults(5)
                .minScore(0.70)
                .build();

        List<EmbeddingMatch<TextSegment>> matches =
                embeddingStore.search(searchRequest).matches();

        if (matches.isEmpty()) {
            return "No relevant content found. Please make sure your PDFs are uploaded.";
        }

        // 3. Build context with citation info baked in
        String context = matches.stream()
                .map(match -> {
                    var meta = match.embedded().metadata();
                    String filename = meta.getString("filename");
                    String page     = meta.getString("page");
                    String text     = match.embedded().text();

                    return String.format("[Source: %s, Page %s]\n%s", filename, page, text);
                })
                .collect(Collectors.joining("\n\n---\n\n"));

        log.info("Found {} chunks for: {}", matches.size(), question);

        // 4. Ask LLM
        String userPrompt = "Document context:\n\n" + context + "\n\nQuestion: " + question;

        return chatModel.generate(
                SystemMessage.from(SYSTEM_PROMPT),
                UserMessage.from(userPrompt)
        ).content().text();
    }
}