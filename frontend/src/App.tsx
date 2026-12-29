import { startTransition, useActionState, useEffect, useEffectEvent, useOptimistic, useRef, useState } from 'react'
import { AskError, askAssistant } from './api'
import { Comparison } from './components/Comparison'
import { Composer } from './components/Composer'
import { ExchangeView } from './components/ExchangeView'
import { Logo } from './components/Logo'
import { ThemePicker } from './components/ThemePicker'
import { Topics } from './components/Topics'
import type { Exchange, Language } from './types'
import { canListen, speak, stopSpeaking, VOICE_LANGUAGES } from './voice'

// Set by the Dockerfile. In local mode nothing leaves your computer, so no notice is needed.
const ONLINE_DEMO = import.meta.env.VITE_ONLINE_DEMO === 'true'

type Ask = { id: string; question: string; label?: string; language?: Language; spoken?: boolean }

// An Action: takes the previous chat and one question, returns the new chat.
async function askAction(chat: Exchange[], { spoken, ...message }: Ask): Promise<Exchange[]> {
  const { id, question, language } = message
  const earlier = chat.filter((item) => item.id !== id)
  try {
    // Only questions are sent, never answers, because answers contain account data.
    const previous = earlier
      .slice(-3)
      .map((item) => (item.status === 'answered' && item.translation?.understoodAs) || item.question)
    const reply = await askAssistant(question, previous, language)
    if (spoken) speak(reply.answer, reply.translation?.language.code) // asked by voice, so answered by voice
    return [...earlier, { ...message, status: 'answered', ...reply }]
  } catch (error) {
    console.error('POST /ask failed', error)
    const text =
      error instanceof AskError
        ? error.message
        : 'We couldn’t get an answer just now. Please try again.'
    return [...earlier, { ...message, status: 'failed', message: text }]
  }
}

export default function App() {
  // React stores the result of the Action and tells us while it is running.
  const [chat, runAsk, isPending] = useActionState(askAction, [])

  // Shows the question at once, before the server has answered.
  const [shownChat, addWaiting] = useOptimistic(chat, (current, message: Ask) => [
    ...current.filter((item) => item.id !== message.id),
    { ...message, status: 'waiting' as const },
  ])

  const [voiceLanguage, setVoiceLanguage] = useState(VOICE_LANGUAGES[0].code)
  const inputRef = useRef<HTMLInputElement>(null)
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (shownChat.length > 0) endRef.current?.scrollIntoView({ block: 'end' })
  }, [shownChat])

  function ask(question: string, more: Partial<Ask> = {}) {
    const message = { id: crypto.randomUUID(), ...more, question }
    stopSpeaking()
    startTransition(() => {
      addWaiting(message)
      runAsk(message)
    })
    inputRef.current?.focus()
  }

  // The demo links in the presentation open the chat with a question, such as /?ask=balance.
  const askFromLink = useEffectEvent(() => {
    const question = new URLSearchParams(location.search).get('ask')?.trim()
    if (!question) return
    history.replaceState(null, '', '/') // so a refresh does not ask again
    ask(question.slice(0, 300))
  })
  useEffect(() => askFromLink(), [])

  const isStart = shownChat.length === 0

  return (
    <div className="app">
      <header className="top">
        {/* A normal link: it reloads the page, which also clears the chat. */}
        <a className="brand" href="/">
          <Logo />
          Komorebi Bank
        </a>
        <p className="section">Adam Karim</p>
      </header>

      {/* Composer keeps the same place in the tree, so the input keeps its focus. */}
      <main className={isStart ? 'start' : 'talk'}>
        {isStart ? (
          <section className="hero">
            <h1>Hey Adam, what’s up?</h1>
            <p>Ask anything about your money. Typos are fine, or just say it out loud.</p>
            <div className="hero-buttons">
              <Comparison online={ONLINE_DEMO} />
              <a className="hero-button" href="/learn.html">
                Learn how this project works
              </a>
            </div>
          </section>
        ) : (
          <section className="chat" aria-live="polite">
            <h1 className="visually-hidden">Your questions</h1>
            {shownChat.map((item, index) => (
              <ExchangeView
                key={item.id}
                exchange={item}
                isLast={index === shownChat.length - 1}
                onAsk={(question, label) =>
                  ask(question, {
                    label,
                    language: (item.status === 'answered' && item.translation?.language) || undefined,
                  })
                }
                onRetry={() => ask(item.question, { id: item.id, label: item.label, language: item.language })}
              />
            ))}
            <div ref={endRef} />
          </section>
        )}

        <Composer
          ref={inputRef}
          busy={isPending}
          voiceLanguage={voiceLanguage}
          onAsk={ask}
          onSpeak={(question) => ask(question, { spoken: true })}
        />

        {isStart && <ThemePicker />}
        {isStart && <Topics onAsk={(question) => ask(question)} />}
      </main>

      <footer className="legal">
        {canListen && (
          <label className="voice-language">
            I speak{' '}
            <select value={voiceLanguage} onChange={(event) => setVoiceLanguage(event.target.value)}>
              {VOICE_LANGUAGES.map(({ code, name }) => (
                <option key={code} value={code}>
                  {name}
                </option>
              ))}
            </select>
          </label>
        )}
        Answers are written by AI and can be wrong. Komorebi Bank is a fictional bank.
        {ONLINE_DEMO &&
          ' Some questions are sent to Google Gemini, so don’t enter personal details.'}
        {canListen && ' If you use the microphone, your browser may send your voice to its speech service.'}
      </footer>
    </div>
  )
}
