# Spring AI RAG Policy Assistant

A full-stack app (Spring Boot API and React chat page) that answers banking-policy questions from a set of documents, using retrieval-augmented generation (RAG). It runs fully on a local machine, with no API key.

All policies belong to a fictional "Dunemark Bank". No real bank data is used.

## Why RAG?

A general language model answers from what it learned in training. Asked to explain a bank transfer limit, the model used here described a limit per single transaction. Dunemark Bank's policy sets a daily limit instead. This app finds the relevant policy text first and gives it to the model with the question.

## How it works

1. At startup, the policy files are split into chunks.
2. Each chunk is turned into an embedding and kept in an in-memory vector store.
3. For each question, the closest chunks are retrieved.
4. The model gets the question and those chunks, and is told to answer only from them.

## Tech stack

- Java 25, Spring Boot 4.2, Spring AI 2.1
- React 19, TypeScript and Vite
- Ollama, with `qwen3:4b` for answers and `nomic-embed-text` for embeddings

## Run it

You need Java 25 and [Ollama](https://ollama.com).

```bash
ollama pull qwen3:4b
ollama pull nomic-embed-text
./mvnw spring-boot:run
```

For the chat page, install Node.js 22.12 or newer, then in a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

You can also call the API directly:

```bash
curl -X POST localhost:8080/ask -H "Content-Type: application/json" \
  -d '{"text":"What is the daily transfer limit?"}'
```

```json
{
  "answer": "The daily transfer limit for a personal account is 50,000 AED.",
  "sources": ["transfers.txt", "cards.txt"]
}
```

`sources` lists the files that were retrieved, not proof that the model used each one.

## Known limits

- The model is told to use only the documents, but this is an instruction, not a guarantee.
- The vector store is in memory, so it is rebuilt at every start.
- Each question is independent. There is no chat history.
- There is no login or access control, so this is not ready for real data.

## Next steps

- [ ] Filter out weak matches with a similarity threshold
- [ ] Automated tests with expected answers
- [ ] PostgreSQL with pgvector
- [ ] Chat memory