package com.zeeshan.policy;

import java.util.List;

import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.web.bind.annotation.*;

// Shows raw scores for tuning. Switched off in the cloud profile.
@RestController
@ConditionalOnBooleanProperty("app.search-enabled")
class SearchController {

    record Match(String source, Double score, String text) {
    }

    private final VectorStore vectorStore;
    private final PolicyLoader policyLoader;

    SearchController(VectorStore vectorStore, PolicyLoader policyLoader) {
        this.vectorStore = vectorStore;
        this.policyLoader = policyLoader;
    }

    @GetMapping("/search")
    List<Match> search(@RequestParam String q) {
        policyLoader.ensureLoaded();
        var request = SearchRequest.builder().query(q).topK(3).build();
        return vectorStore.similaritySearch(request).stream()
                .map(d -> new Match(
                        String.valueOf(d.getMetadata().get("source")),
                        d.getScore(),
                        d.getText()))
                .toList();
    }
}
