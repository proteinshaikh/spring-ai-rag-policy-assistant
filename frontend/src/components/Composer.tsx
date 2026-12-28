import type { Ref } from 'react'
import { canListen, useVoice } from '../voice'

type Props = {
  ref: Ref<HTMLInputElement> // React 19: ref is a normal prop, no forwardRef needed
  busy: boolean
  voiceLanguage: string
  onAsk: (question: string) => void
  onSpeak: (question: string) => void
}

export function Composer({ ref, busy, voiceLanguage, onAsk, onSpeak }: Props) {
  const voice = useVoice(onSpeak, voiceLanguage)

  // React 19: a form can take a function. React clears the box afterwards.
  function submit(form: FormData) {
    const question = String(form.get('question')).trim()
    if (question) onAsk(question)
  }

  return (
    <form className="composer" action={submit}>
      <label htmlFor="question" className="visually-hidden">
        Your question
      </label>
      <input
        ref={ref}
        id="question"
        name="question"
        dir="auto"
        placeholder={voice.listening ? voice.heard || 'Listening…' : 'Try “how much did I spend today?”'}
        autoComplete="off"
        maxLength={300}
        readOnly={busy}
        required
      />
      {canListen && (
        <button
          type="button"
          className="mic"
          aria-label={voice.listening ? 'Stop listening' : 'Ask by voice'}
          aria-pressed={voice.listening}
          disabled={busy}
          onClick={voice.toggle}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <rect x="9" y="3" width="6" height="11" rx="3" />
            <path d="M5 11a7 7 0 0 0 14 0M12 18v3" />
          </svg>
        </button>
      )}
      <button type="submit" disabled={busy}>
        Ask
      </button>
      {voice.problem && (
        <p className="voice-problem" role="alert">
          {voice.problem}
        </p>
      )}
    </form>
  )
}
