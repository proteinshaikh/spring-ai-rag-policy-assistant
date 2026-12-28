package com.zeeshan.policy;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RagConfig {

    // Starts empty. PolicyLoader fills it.
    @Bean
    VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    @Bean
    ChatClient chatClient(ChatClient.Builder builder) {
        // No bank name here or in the policies: the small local model misspells it.
        return builder.defaultSystem("""
                You are a support assistant for a bank.
                Answer only from the context you are given.
                Use short, simple sentences and plain text without markdown.
                If the answer is not there, say you don't know and suggest asking the relationship manager.
                """).build();
    }
}
