import { startTransition, useActionState, useEffect, useOptimistic, useRef } from 'react'
import { askPolicy } from './api'
import { Composer } from './components/Composer'
import { ExchangeView } from './components/ExchangeView'
import type { Exchange } from './types'

const EXAMPLES = [
  'What is the daily transfer limit?',
  'I lost my card. What should I do?',
  'What is the mortgage interest rate?',
]

type Ask = { id: string; question: string }

// An Action: takes the previous chat and one question, returns the new chat.
async function askAction(chat: Exchange[], { id, question }: Ask): Promise<Exchange[]> {
  const earlier = chat.filter((item) => item.id !== id)
  const start = performance.now()
  try {
    const { answer, sources } = await askPolicy(question)
    const seconds = (performance.now() - start) / 1000
    return [...earlier, { id, question, status: 'answered', answer, sources, seconds }]
  } catch {
    return [...earlier, { id, question, status: 'failed' }]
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

  return (
    <div className="app">
      {/* React 19 moves this into the page's <head>. */}
      <title>{isPending ? 'Checking the policies…' : 'Demo Bank policy assistant'}</title>

      <header className="top">
        <h1>Policy assistant</h1>
        <p>Demo Bank, a fictional bank</p>
      </header>

      <main className="chat">
        {shownChat.length === 0 ? (
          <section className="empty">
            <h2>Ask about Demo Bank’s transfer and card policies</h2>
            <p>Answers come from the policy files. Try one of these:</p>
            <ul>
              {EXAMPLES.map((example) => (
                <li key={example}>
                  <button type="button" onClick={() => ask(example)}>
                    {example}
                  </button>
                </li>
              ))}
            </ul>
          </section>
        ) : (
          <div aria-live="polite">
            {shownChat.map((item) => (
              <ExchangeView
                key={item.id}
                exchange={item}
                onRetry={() => ask(item.question, item.id)}
              />
            ))}
          </div>
        )}
        <div ref={endRef} />
      </main>

      <Composer ref={inputRef} busy={isPending} onAsk={ask} />
    </div>
  )
}
