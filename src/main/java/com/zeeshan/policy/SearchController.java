package com.zeeshan.policy;

import java.util.List;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;

@RestController
class SearchController {

    record Match(String source, Double score, String text) {}

    private final VectorStore vectorStore;

    SearchController(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @GetMapping("/search")
    List<Match> search(@RequestParam String q) {
        var request = SearchRequest.builder().query(q).topK(3).build();
        return vectorStore.similaritySearch(request).stream()
                .map(d -> new Match(
                        String.valueOf(d.getMetadata().get("source")),
                        d.getScore(),
                        d.getText()))
                .toList();
    }
}