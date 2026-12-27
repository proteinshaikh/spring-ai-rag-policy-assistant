package com.zeeshan.policy;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;

@RestController
class PolicyController {

    record Question(String text) {}
    record Answer(String answer, List<String> sources) {}

    private final ChatClient chatClient;
    private final QuestionAnswerAdvisor advisor;

    PolicyController(ChatClient chatClient, VectorStore vectorStore) {
        this.chatClient = chatClient;
        this.advisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(3).similarityThreshold(0.5).build())
                .build();
    }

    @PostMapping("/ask")
    @SuppressWarnings("unchecked")
    Answer ask(@RequestBody Question question) {
        var response = chatClient.prompt()
                .advisors(advisor)
                .user(question.text())
                .call()
                .chatClientResponse();

        var docs = (List<Document>) response.context()
                .get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        var sources = docs.stream()
                .map(d -> String.valueOf(d.getMetadata().get("source")))
                .distinct().toList();

        return new Answer(response.chatResponse().getResult().getOutput().getText(), sources);
    }
}