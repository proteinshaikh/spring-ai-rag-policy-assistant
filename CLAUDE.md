# Policy Assistant

A learning project: RAG over fictional Dunemark Bank policies.

- Backend: Java 25, Spring Boot 4.2, Spring AI 2.1, Ollama (qwen3:4b, nomic-embed-text). Run with `./mvnw spring-boot:run`.
- Frontend: React 19, TypeScript, Vite, in `frontend/`. Run with `npm run dev` on Node 24.
- Never add real bank data, code or secrets. This repo is public.

## Next steps
1. Record /search scores and choose a similarity threshold
2. Clear chat button in React
3. Automated tests with expected answers
4. PostgreSQL with pgvector
5. Chat memory
