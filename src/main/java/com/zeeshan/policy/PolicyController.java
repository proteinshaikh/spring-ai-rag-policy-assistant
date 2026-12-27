package com.zeeshan.policy;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class PolicyController {

    private static final Logger log = LoggerFactory.getLogger(PolicyController.class);

    record Question(String text) {}
    record Answer(String answer, List<String> sources) {}
    record Problem(String message) {}

    private final ChatClient chatClient;
    private final QuestionAnswerAdvisor advisor;
    private final PolicyLoader policyLoader;
    private final RateLimiter rateLimiter;
    private final int maxQuestionLength;

    PolicyController(ChatClient chatClient, VectorStore vectorStore, PolicyLoader policyLoader,
            RateLimiter rateLimiter,
            @Value("${app.similarity-threshold}") double similarityThreshold,
            @Value("${app.max-question-length}") int maxQuestionLength) {
        this.chatClient = chatClient;
        this.policyLoader = policyLoader;
        this.rateLimiter = rateLimiter;
        this.maxQuestionLength = maxQuestionLength;
        this.advisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(3).similarityThreshold(similarityThreshold).build())
                .build();
    }

    @PostMapping("/ask")
    ResponseEntity<?> ask(@RequestBody Question question, HttpServletRequest request) {
        var text = question.text() == null ? "" : question.text().strip();
        if (text.isEmpty()) {
            return problem(HttpStatus.BAD_REQUEST, "Please type a question.");
        }
        if (text.length() > maxQuestionLength) {
            return problem(HttpStatus.BAD_REQUEST,
                    "Please keep your question under " + maxQuestionLength + " characters.");
        }
        switch (rateLimiter.tryAcquire(visitor(request))) {
            case VISITOR_LIMIT -> {
                return problem(HttpStatus.TOO_MANY_REQUESTS,
                        "You’ve asked several questions quickly. Please wait a minute and try again.");
            }
            case DAILY_LIMIT -> {
                return problem(HttpStatus.TOO_MANY_REQUESTS,
                        "The assistant has reached its limit for today. Please come back tomorrow.");
            }
            case ALLOWED -> { }
        }
        try {
            return ResponseEntity.ok(answer(text));
        } catch (RuntimeException e) {
            // Provider down, quota used up, bad key: details go to the log, not to the visitor.
            log.error("The AI provider did not answer", e);
            return problem(HttpStatus.SERVICE_UNAVAILABLE,
                    "The assistant is busy or unavailable right now. Please try again in a few minutes.");
        }
    }

    @SuppressWarnings("unchecked")
    private Answer answer(String text) {
        policyLoader.ensureLoaded();
        var response = chatClient.prompt()
                .advisors(advisor)
                .user(text)
                .call()
                .chatClientResponse();

        var answer = response.chatResponse().getResult().getOutput().getText();
        if (answer == null || answer.isBlank()) {
            throw new IllegalStateException("The model returned an empty answer");
        }
        var docs = (List<Document>) response.context()
                .get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        var sources = docs.stream()
                .map(d -> String.valueOf(d.getMetadata().get("source")))
                .distinct().toList();
        return new Answer(answer, sources);
    }

    // Render sits behind Cloudflare, which sets this header itself. X-Forwarded-For can be faked.
    private static String visitor(HttpServletRequest request) {
        var address = request.getHeader("CF-Connecting-IP");
        return address != null ? address : request.getRemoteAddr();
    }

    private static ResponseEntity<Problem> problem(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new Problem(message));
    }
}
