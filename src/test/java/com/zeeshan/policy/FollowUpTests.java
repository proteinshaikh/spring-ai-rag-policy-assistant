package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class FollowUpTests {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    PolicyLoader policyLoader; // no call to Ollama
    @MockitoBean
    FollowUpRewriter rewriter;

    @ParameterizedTest
    @ValueSource(strings = {"what is her email", "what is the fee", "how long does it take", "why"})
    void needsTheEarlierQuestions(String text) {
        assertThat(FollowUp.needsContext(text)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"What is the daily transfer limit?", "Can I repay my loan early?",
            "how do i change my mobile number"})
    void standsAlone(String text) {
        assertThat(FollowUp.needsContext(text)).isFalse();
    }

    @Test
    void keepsOnlyTheNewestUsableQuestions() {
        assertThat(FollowUp.recent(null, 300)).isEmpty();
        assertThat(FollowUp.recent(Arrays.asList("a", "b", null, " ", "x".repeat(301), "c", "d"), 300))
                .containsExactly("b", "c", "d");
    }

    @Test
    void rewrittenQuestionIsAnswered() throws Exception {
        when(rewriter.rewrite(List.of("i want a credit card"), "how do i get it"))
                .thenReturn("how do i get a credit card");
        ask("how do i get it", "i want a credit card").andExpect(jsonPath("$.card.type").value("creditCards"));
    }

    @Test
    void sheIsTheManagerWithoutAi() throws Exception {
        ask("what is her email", "who is my manager").andExpect(jsonPath("$.card.type").value("contact"));
        verify(rewriter, never()).rewrite(any(), any());
    }

    @Test
    void rewriteMustKeepAPolicyQuestion() {
        var previous = List.of("i want a credit card");
        assertThat(FollowUp.checked("i want a credit card", "which documents", previous))
                .isEqualTo("which documents credit card");
        assertThat(FollowUp.checked("how long does a loan take", "how long will they take", List.of("i have a complaint")))
                .isEqualTo("i have a complaint. how long will they take");
        assertThat(FollowUp.checked("when will the new one come", "when will the new one come", List.of("i lost my card")))
                .isEqualTo("i lost my card. when will the new one come");
        assertThat(FollowUp.checked("who won the world cup", "who won the world cup", previous))
                .isEqualTo("who won the world cup");
        assertThat(FollowUp.checked("which documents for a credit card", "which documents", previous))
                .isEqualTo("which documents for a credit card");
    }

    @Test
    void periodKeepsTheTopicWithoutAi() throws Exception {
        ask("what about last year?", "how much did i spend this month")
                .andExpect(jsonPath("$.card.type").value("spending"));
        ask("what about last year?", "i need a statement").andExpect(jsonPath("$.card.type").value("statement"));
        verify(rewriter, never()).rewrite(any(), any());
    }

    @Test
    void newTopicIgnoresTheEarlierQuestions() throws Exception {
        ask("balance", "who is my manager").andExpect(jsonPath("$.card.type").value("balance"));
        verify(rewriter, never()).rewrite(any(), any());
    }

    private ResultActions ask(String text, String previous) throws Exception {
        return mvc.perform(post("/ask").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"" + text + "\",\"previous\":[\"" + previous + "\"]}"))
                .andExpect(status().isOk());
    }
}
