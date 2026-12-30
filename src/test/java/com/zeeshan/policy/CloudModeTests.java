package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "GEMINI_API_KEY=not-a-real-key")
@ActiveProfiles("cloud")
@AutoConfigureMockMvc
class CloudModeTests {

    @Autowired
    ApplicationContext context;
    @Autowired
    MockMvc mvc;
    @MockitoBean
    PolicyLoader policyLoader;

    // Every question fails here, as if Gemini were down. No real call is made.
    @BeforeEach
    void geminiIsDown() {
        doThrow(new RuntimeException("429 quota: secret detail")).when(policyLoader).ensureLoaded();
    }

    @Test
    void onlyGeminiIsActive() {
        assertThat(context.getBeansOfType(ChatModel.class).values())
                .singleElement().isInstanceOf(GoogleGenAiChatModel.class);
        assertThat(context.getBeansOfType(EmbeddingModel.class).values())
                .singleElement().isInstanceOf(GoogleGenAiTextEmbeddingModel.class);
    }

    @Test
    void searchIsOff() throws Exception {
        mvc.perform(get("/search").param("q", "limit")).andExpect(status().isNotFound());
    }

    @Test
    void providerFailureGivesFriendlyMessage() throws Exception {
        ask("What is the limit?", "10.0.0.1")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(
                        "The assistant is busy or unavailable right now. Please try again in a few minutes."));
    }

    @Test
    void healthIsUpEvenWhenGeminiIsDown() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        verify(policyLoader, never()).ensureLoaded();
    }

    @Test
    void longOrEmptyQuestionNeverReachesGemini() throws Exception {
        ask("x".repeat(301), "10.0.0.2").andExpect(status().isBadRequest());
        ask("  ", "10.0.0.2").andExpect(status().isBadRequest());
        verify(policyLoader, never()).ensureLoaded();
    }

    @Test
    void sixthQuestionInAMinuteIsRefused() throws Exception {
        // Ask 11 times, so the test also passes if the minute changes half way.
        int refused = 0;
        for (int i = 0; i < 11; i++) {
            if (ask("What is the limit?", "10.0.0.3").andReturn().getResponse().getStatus() == 429) refused++;
        }
        assertThat(refused).isPositive();
        ask("What is the limit?", "10.0.0.4").andExpect(status().isServiceUnavailable()); // other visitor is fine
    }

    @Test
    void bankingAnswersNeedNoAiAndHaveNoLimit() throws Exception {
        for (int i = 0; i < 11; i++) {
            ask("balance", "10.0.0.5").andExpect(status().isOk())
                    .andExpect(jsonPath("$.card.type").value("balance"))
                    .andExpect(jsonPath("$.card.accounts.length()").value(2));
        }
        ask("3 feb to 9june 2021", "10.0.0.5").andExpect(jsonPath("$.card.from").value("2021-02-03"));
        verify(policyLoader, never()).ensureLoaded();
    }

    @Test
    void statementsDownload() throws Exception {
        var pdf = mvc.perform(get("/statements").param("from", "2021-02-03").param("to", "2021-06-09"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        mvc.perform(get("/statements").param("from", "2021-02-03").param("to", "2021-06-09").param("format", "csv"))
                .andExpect(status().isOk());
        mvc.perform(get("/statements").param("from", "2010-01-01").param("to", "2010-02-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void buttonsReturnAReference() throws Exception {
        mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"CREDIT_CARD\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reference").isNotEmpty());
    }

    private ResultActions ask(String text, String visitor) throws Exception {
        return mvc.perform(post("/ask").header("CF-Connecting-IP", visitor)
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"" + text + "\"}"));
    }
}
