package com.zeeshan.policy;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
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

    /** The browser remembers the chat and sends the last questions along. The server keeps nothing. */
    record Question(String text, List<String> previous, Language language) {}
    record PolicyAnswer(String answer) {}
    record Problem(String message) {}

    private final ChatClient chatClient;
    private final QuestionAnswerAdvisor advisor;
    private final PolicyLoader policyLoader;
    private final RateLimiter rateLimiter;
    private final BankingDesk desk;
    private final IntentClassifier classifier;
    private final FollowUpRewriter rewriter;
    private final Translator translator;
    private final int maxQuestionLength;

    PolicyController(ChatClient chatClient, VectorStore vectorStore, PolicyLoader policyLoader,
            RateLimiter rateLimiter, BankingDesk desk, IntentClassifier classifier,
            FollowUpRewriter rewriter, Translator translator,
            @Value("${app.similarity-threshold}") double similarityThreshold,
            @Value("${app.max-question-length}") int maxQuestionLength) {
        this.chatClient = chatClient;
        this.policyLoader = policyLoader;
        this.rateLimiter = rateLimiter;
        this.desk = desk;
        this.classifier = classifier;
        this.rewriter = rewriter;
        this.translator = translator;
        this.maxQuestionLength = maxQuestionLength;
        this.advisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(4).similarityThreshold(similarityThreshold).build())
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
        var previous = FollowUp.recent(question.previous(), maxQuestionLength);
        // Set when the customer presses a button under a translated reply. The text is English then.
        var chosen = question.language() != null && question.language().isValid()
                && !question.language().isEnglish() ? question.language() : null;
        boolean foreign = chosen != null || Language.looksForeign(text);
        if (!foreign) {
            // The rules need no AI model, so these answers do not count towards the limits.
            var quick = quickAnswer(text, previous);
            if (quick.isPresent()) return ResponseEntity.ok(quick.get());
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
            return ResponseEntity.ok(foreign ? askInLanguage(text, chosen, previous) : askModel(text, previous));
        } catch (RuntimeException e) {
            // Provider down, quota used up, bad key: details go to the log, not to the visitor.
            log.error("The AI provider did not answer", e);
            return problem(HttpStatus.SERVICE_UNAVAILABLE,
                    "The assistant is busy or unavailable right now. Please try again in a few minutes.");
        }
    }

    /** Empty when only the AI model can answer. */
    private Optional<Answer> quickAnswer(String text, List<String> previous) {
        var known = IntentMatcher.match(text)
                .or(() -> desk.isOnlyAPeriod(text) ? Optional.of(FollowUp.topicForPeriod(previous)) : Optional.empty());
        if (known.orElse(Intent.POLICY) == Intent.POLICY && FollowUp.meansManager(text, previous)) {
            known = Optional.of(Intent.MANAGER);
        }
        return known.filter(intent -> intent != Intent.POLICY).map(intent -> desk.answer(intent, text));
    }

    /** Translates to English, answers as usual, and translates the reply back. */
    private Answer askInLanguage(String text, Language chosen, List<String> previous) {
        var language = chosen;
        var english = text;
        if (language == null) {
            var incoming = translator.toEnglish(text);
            language = incoming.language();
            english = language.isEnglish() ? text : incoming.english();
        }
        var question = english;
        var answer = quickAnswer(question, previous).orElseGet(() -> askModel(question, previous));
        return language.isEnglish() ? answer : translator.translate(answer, language, question);
    }

    private Answer askModel(String typed, List<String> previous) {
        policyLoader.ensureLoaded();
        var fixed = Spelling.fix(typed);
        var text = !previous.isEmpty() && FollowUp.needsContext(fixed)
                ? FollowUp.checked(rewriter.rewrite(previous, fixed), fixed, previous) : fixed;
        // "what documents" stays a policy question, even after "how much loan can i get".
        var intent = IntentMatcher.match(fixed).or(() -> IntentMatcher.match(text))
                .orElseGet(() -> classifier.classify(text));
        return intent == Intent.POLICY ? answerFromPolicies(text) : desk.answer(intent, text);
    }

    @SuppressWarnings("unchecked")
    private Answer answerFromPolicies(String text) {
        var response = chatClient.prompt()
                .advisors(advisor)
                .user(text)
                .call()
                // A fixed shape also stops the local model from writing its reasoning in the answer.
                .responseEntity(PolicyAnswer.class, spec -> spec.useProviderStructuredOutput());

        var answer = response.entity() == null ? null : response.entity().answer();
        if (answer == null || answer.isBlank()) {
            throw new IllegalStateException("The model returned an empty answer");
        }
        var docs = (List<Document>) response.response().getMetadata()
                .get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        var sources = docs.stream()
                .map(d -> String.valueOf(d.getMetadata().get("source")))
                .distinct().toList();
        return new Answer(AnswerCheck.verified(text, answer, docs.stream().map(Document::getText).toList()),
                sources, null, List.of());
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
