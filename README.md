# Spring AI RAG Policy Assistant

**[Open the live demo](https://spring-ai-rag-policy-assistant.onrender.com/)**. It runs on a free server that sleeps when idle, so the first visit can take a minute or more. Questions are sent to Google Gemini, so please don't type personal details.

A full-stack app (Spring Boot API and React chat page) that answers banking-policy questions from a set of documents, using retrieval-augmented generation (RAG). By default it runs fully on a local machine, with no API key. It can also run as an online demo that uses Google Gemini.

All policies belong to a fictional "Dunemark Bank". No real bank data is used.

## Privacy: local mode and online demo

| | Local mode (default) | Online demo (`cloud` profile) |
|---|---|---|
| AI models | Ollama, on your computer | Google Gemini |
| Where questions go | They stay on your computer | They are sent to Google |
| API key | None | `GEMINI_API_KEY` |

On Gemini's free tier, [Google uses the content to improve its products](https://aistudio.google.com/docs/pricing). Do not type personal or confidential details into the online demo.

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
- Local: Ollama, with `qwen3:4b` for answers and `nomic-embed-text` for embeddings
- Online demo: Gemini, with `gemini-3.5-flash-lite` for answers and `gemini-embedding-001` for embeddings
- Docker

## Run it locally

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

`GET /search?q=...` shows the raw similarity scores. It is for tuning, and is switched off in the online demo.

## Run the online demo version locally

One Docker image holds the React page and the API. You need Docker and a Gemini API key. Never write the key to a file in this repo.

Build the image:

```bash
docker build -t policy-assistant .
```

Then run it. This asks for your key without showing it on screen:

```zsh
read -s "GEMINI_API_KEY?Gemini key: " && export GEMINI_API_KEY && docker run --rm --name policy-demo --memory 512m --memory-swap 512m -e GEMINI_API_KEY -p 127.0.0.1:10000:10000 policy-assistant
```

This `read` syntax is for zsh, the default shell on macOS. In bash, use `read -rsp "Gemini key: " GEMINI_API_KEY` for that part.

Open http://localhost:10000.

To host it on Render, create a web service from this repo with the Docker runtime and the free plan, and add `GEMINI_API_KEY` as an environment variable. Render sets `PORT` itself. The free plan sleeps when idle, so the first visit can take a minute or more.

The online demo allows 5 questions a minute per visitor and 200 a day in total. In both modes a question can have up to 300 characters.

## Known limits

- The model is told to use only the documents, but this is an instruction, not a guarantee.
- The vector store is in memory, so it is rebuilt at every start.
- Each question is independent. There is no chat history.
- The request limits are counted in memory, so they reset on restart and work for one instance only.
- There is no login or access control, so this is not ready for real data.

## Next steps

- [x] Filter out weak matches with a similarity threshold
- [ ] Automated tests with expected answers
- [ ] PostgreSQL with pgvector
- [ ] Chat memory
