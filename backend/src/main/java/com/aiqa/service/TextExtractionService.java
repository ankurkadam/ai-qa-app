package com.aiqa.service;

import com.aiqa.entity.DocumentChunk;
import com.aiqa.entity.UploadedFile;
import com.aiqa.repository.DocumentChunkRepository;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.xml.sax.ContentHandler;

@Service
@RequiredArgsConstructor
@Slf4j
public class TextExtractionService {

    public static final int DEFAULT_CHUNK_SIZE = 1000;
    public static final int DEFAULT_OVERLAP = 200;

    private final DocumentChunkRepository documentChunkRepository;

    @Transactional
    public void extractAndChunk(UploadedFile file, Path filePath) {
        documentChunkRepository.deleteByFileId(file.getId());
        String fullText = extractText(filePath);
        List<String> chunks = chunkText(fullText, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
        Instant now = Instant.now();
        for (int i = 0; i < chunks.size(); i++) {
            DocumentChunk chunk = DocumentChunk.builder()
                    .file(file)
                    .chunkIndex(i)
                    .content(chunks.get(i))
                    .createdAt(now)
                    .build();
            documentChunkRepository.save(chunk);
        }
        log.debug("Stored {} chunks for file {}", chunks.size(), file.getId());
    }

    /**
     * Sliding-window chunking: advance by {@code chunkSize - overlap} until the text end is covered.
     */
    public List<String> chunkText(String fullText, int chunkSize, int overlap) {
        if (chunkSize <= 0 || overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("chunkSize must be positive and overlap must be in [0, chunkSize)");
        }
        if (fullText == null || fullText.isEmpty()) {
            return List.of();
        }
        int stride = chunkSize - overlap;
        List<String> chunks = new ArrayList<>();
        for (int start = 0; start < fullText.length(); start += stride) {
            int end = Math.min(start + chunkSize, fullText.length());
            chunks.add(fullText.substring(start, end));
            if (end >= fullText.length()) {
                break;
            }
        }
        return chunks;
    }

    /** Uses Apache Tika {@link AutoDetectParser} to extract plain text (PDF and other formats). */
    String extractText(Path filePath) {
        try (InputStream stream = Files.newInputStream(filePath)) {
            AutoDetectParser parser = new AutoDetectParser();
            ContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            ParseContext context = new ParseContext();
            parser.parse(stream, handler, metadata, context);
            return handler.toString().trim();
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract text from " + filePath, e);
        }
    }
}
