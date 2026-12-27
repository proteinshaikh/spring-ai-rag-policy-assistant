package com.zeeshan.policy;

import java.io.IOException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
class RagConfig {

    @Bean
    VectorStore vectorStore(EmbeddingModel embeddingModel,
            @Value("classpath:policies/*.txt") Resource[] files) throws IOException {
        var store = SimpleVectorStore.builder(embeddingModel).build();
        var splitter = TokenTextSplitter.builder().withChunkSize(200).build();
        for (Resource file : files) {
            store.add(splitter.split(new TextReader(file).read()));
        }
        return store;
    }

    @Bean
    ChatClient chatClient(ChatClient.Builder builder) {
        return builder.defaultSystem("""
                You are a support assistant for Dunemark Bank.
                Answer only from the context you are given.
                If the answer is not there, say you don't know.
                """).build();
    }
}