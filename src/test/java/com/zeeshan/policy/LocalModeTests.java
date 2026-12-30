package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class LocalModeTests {

    @Autowired
    ApplicationContext context;
    @MockitoBean
    PolicyLoader policyLoader; // no call to Ollama

    @Test
    void onlyOllamaIsActive() {
        assertThat(context.getBeansOfType(ChatModel.class).values())
                .singleElement().isInstanceOf(OllamaChatModel.class);
        assertThat(context.getBeansOfType(EmbeddingModel.class).values())
                .singleElement().isInstanceOf(OllamaEmbeddingModel.class);
    }

    @Test
    void searchIsAvailable() {
        assertThat(context.getBeansOfType(SearchController.class)).hasSize(1);
    }
}
