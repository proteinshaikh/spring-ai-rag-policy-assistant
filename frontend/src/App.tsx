import {startTransition, useActionState, useEffect, useOptimistic, useRef} from 'react'
import {AskError, askAssistant} from './api'
import {Composer} from './components/Composer'
import {ExchangeView} from './components/ExchangeView'
import {Logo} from './components/Logo'
import {Topics} from './components/Topics'
import type {Exchange} from './types'

type Ask = { id: string; question: string }

// An Action: takes the previous chat and one question, returns the new chat.
async function askAction(chat: Exchange[], message: Ask): Promise<Exchange[]> {
    const earlier = chat.filter((item) => item.id !== message.id)
    try {
        // Only questions are sent, never answers, because answers contain account data.
        const previous = earlier.slice(-3).map((item) => item.question)
        const reply = await askAssistant(message.question, previous)
        return [...earlier, {...message, status: 'answered', ...reply}]
    } catch (error) {
        console.error('POST /ask failed', error)
        const text =
            error instanceof AskError
                ? error.message
                : 'We couldn’t get an answer just now. Please try again.'
        return [...earlier, {...message, status: 'failed', message: text}]
    }
}

export default function App() {
    // React stores the result of the Action and tells us while it is running.
    const [chat, runAsk, isPending] = useActionState(askAction, [])

    // Shows the question at once, before the server has answered.
    const [shownChat, addWaiting] = useOptimistic(chat, (current, message: Ask) => [
        ...current.filter((item) => item.id !== message.id),
        {...message, status: 'waiting' as const},
    ])

    const inputRef = useRef<HTMLInputElement>(null)
    const endRef = useRef<HTMLDivElement>(null)

    useEffect(() => {
        if (shownChat.length > 0) endRef.current?.scrollIntoView({block: 'end'})
    }, [shownChat])

    // "Try again" passes the old id, so the failed question is replaced.
    function ask(question: string, id: string = crypto.randomUUID()) {
        const message = {id, question}
        startTransition(() => {
            addWaiting(message)
            runAsk(message)
        })
        inputRef.current?.focus()
    }

    const isStart = shownChat.length === 0

    return (
        <div className="app">
            <header className="top">
                {/* A normal link: it reloads the page, which also clears the chat. */}
                <a className="brand" href="/">
                    <Logo/>
                    Komorebi Bank
                </a>
                <p className="user">Adam Karim</p>
            </header>

            {/* Composer keeps the same place in the tree, so the input keeps its focus. */}
            <main className={isStart ? 'start' : 'talk'}>
                {isStart ? (
                    <h1>Hey Adam, what’s up?</h1>
                ) : (
                    <section className="chat" aria-live="polite">
                        <h1 className="visually-hidden">Your questions</h1>
                        {shownChat.map((item, index) => (
                            <ExchangeView
                                key={item.id}
                                exchange={item}
                                isLast={index === shownChat.length - 1}
                                onAsk={(question) => ask(question)}
                                onRetry={() => ask(item.question, item.id)}
                            />
                        ))}
                        <div ref={endRef}/>
                    </section>
                )}

                <Composer ref={inputRef} busy={isPending} onAsk={(question) => ask(question)}/>

                {isStart && <Topics onAsk={(question) => ask(question)}/>}
            </main>
        </div>
    )
}
