import { startTransition, useActionState, useEffect, useOptimistic, useRef } from 'react'
import { AskError, askPolicy } from './api'
import { Composer } from './components/Composer'
import { ExchangeView } from './components/ExchangeView'
import { Logo } from './components/Logo'
import { Topics } from './components/Topics'
import type { Exchange } from './types'

// Set by the Dockerfile. In local mode nothing leaves your computer, so no notice is needed.
const ONLINE_DEMO = import.meta.env.VITE_ONLINE_DEMO === 'true'

type Ask = { id: string; question: string }

// An Action: takes the previous chat and one question, returns the new chat.
async function askAction(chat: Exchange[], { id, question }: Ask): Promise<Exchange[]> {
  const earlier = chat.filter((item) => item.id !== id)
  try {
    const { answer, sources } = await askPolicy(question)
    return [...earlier, { id, question, status: 'answered', answer, sources }]
  } catch (error) {
    console.error('POST /ask failed', error)
    const message =
      error instanceof AskError
        ? error.message
        : 'We couldn’t get an answer just now. Please try again.'
    return [...earlier, { id, question, status: 'failed', message }]
  }
}

export default function App() {
  // React stores the result of the Action and tells us while it is running.
  const [chat, runAsk, isPending] = useActionState(askAction, [])

  // Shows the question at once, before the server has answered.
  const [shownChat, addWaiting] = useOptimistic(chat, (current, { id, question }: Ask) => [
    ...current.filter((item) => item.id !== id),
    { id, question, status: 'waiting' as const },
  ])

  const inputRef = useRef<HTMLInputElement>(null)
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (shownChat.length > 0) endRef.current?.scrollIntoView({ block: 'end' })
  }, [shownChat])

  function ask(question: string, id: string = crypto.randomUUID()) {
    startTransition(() => {
      addWaiting({ id, question })
      runAsk({ id, question })
    })
    inputRef.current?.focus()
  }

  const isStart = shownChat.length === 0

  return (
    <div className="app">
      <a
        className="demo-banner"
        href="https://github.com/proteinshaikh/spring-ai-rag-policy-assistant"
      >
        Portfolio demo. Dunemark Bank is not a real bank. Don’t enter personal or account details.
      </a>

      <header className="top">
        <p className="brand">
          <Logo />
          Dunemark Bank
        </p>
        <p className="section">Help Centre</p>
      </header>

      {/* Composer keeps the same place in the tree, so the input keeps its focus. */}
      <main className={isStart ? 'start' : 'talk'}>
        {isStart ? (
          <section className="hero">
            <h1>How can we help?</h1>
            <p>Get answers on transfers and cards, straight from our policies.</p>
          </section>
        ) : (
          <section className="chat" aria-live="polite">
            <h1 className="visually-hidden">Your questions</h1>
            {shownChat.map((item) => (
              <ExchangeView
                key={item.id}
                exchange={item}
                onRetry={() => ask(item.question, item.id)}
              />
            ))}
            <div ref={endRef} />
          </section>
        )}

        <Composer ref={inputRef} busy={isPending} onAsk={ask} />

        {isStart && <Topics onAsk={ask} />}
      </main>

      <footer className="legal">
        Answers are written by AI and can be wrong.
        {ONLINE_DEMO &&
          ' Questions are sent to Google Gemini.'}
      </footer>
    </div>
  )
}
