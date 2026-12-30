package com.zeeshan.policy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Embeds the policy files once. This calls the AI provider, so it can fail. A failure must not
 * stop the app: the page still opens, and the next question tries again.
 */
@Component
class PolicyLoader {

    private static final Logger log = LoggerFactory.getLogger(PolicyLoader.class);

    private final VectorStore vectorStore;
    private final List<Document> chunks = new ArrayList<>();
    private boolean loaded;

    PolicyLoader(VectorStore vectorStore,
                 @Value("classpath:policies/*.txt") Resource[] files) throws IOException {
        this.vectorStore = vectorStore;
        for (Resource file : files) {
            // The first line is the title. Every other line is one rule and becomes one chunk,
            // with the title in front so that it makes sense alone.
            var lines = file.getContentAsString(StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).toList();
            for (var rule : lines.subList(1, lines.size())) {
                chunks.add(new Document(lines.getFirst() + " " + rule, Map.of("source", file.getFilename())));
            }
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    void loadAtStartup() {
        try {
            ensureLoaded();
        } catch (RuntimeException e) {
            log.warn("Could not embed the policies yet, will retry on the next question", e);
        }
    }

    // The chunks keep their ids, so a retry replaces them instead of adding copies.
    synchronized void ensureLoaded() {
        if (!loaded) {
            vectorStore.add(chunks);
            loaded = true;
            log.info("Embedded {} policy chunks", chunks.size());
        }
    }
}
