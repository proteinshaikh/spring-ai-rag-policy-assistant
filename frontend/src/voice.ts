import { useEffect, useRef, useState } from 'react'

// Only the parts we use. TypeScript has no built-in types for this browser feature.
type Recognition = {
  lang: string
  interimResults: boolean
  onresult: (event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void
  onerror: (event: { error: string }) => void
  onend: () => void
  start(): void
  stop(): void
  abort(): void
}
type RecognitionClass = new () => Recognition

const browser = window as unknown as {
  SpeechRecognition?: RecognitionClass
  webkitSpeechRecognition?: RecognitionClass
}
// Chrome and Safari have it. Firefox does not, so there the button is hidden.
const SpeechRecognition = browser.SpeechRecognition ?? browser.webkitSpeechRecognition

export const canListen = SpeechRecognition !== undefined

const ENGLISH = navigator.language.startsWith('en') ? navigator.language : 'en-US'

// The browser cannot detect a spoken language, so the customer chooses it. Typing needs no choice.
export const VOICE_LANGUAGES = [
  { code: ENGLISH, name: 'English' },
  { code: 'ar-AE', name: 'العربية' },
  { code: 'hi-IN', name: 'हिन्दी' },
  { code: 'ur-PK', name: 'اردو' },
  { code: 'fil-PH', name: 'Filipino' },
  { code: 'es-ES', name: 'Español' },
  { code: 'fr-FR', name: 'Français' },
  { code: 'ja-JP', name: '日本語' },
]

// A custom hook: state and functions that a component can reuse, like a small service class.
export function useVoice(onText: (text: string) => void, language: string) {
  const [listening, setListening] = useState(false)
  const [heard, setHeard] = useState('')
  const [problem, setProblem] = useState('')
  const current = useRef<Recognition | null>(null)

  // Turns the microphone off if the component disappears.
  useEffect(() => () => current.current?.abort(), [])

  function toggle() {
    if (listening) {
      current.current?.stop()
      return
    }
    if (!SpeechRecognition) return
    stopSpeaking() // or the microphone would hear the last answer
    const recognition = new SpeechRecognition()
    recognition.lang = language
    recognition.interimResults = true
    // This runs many times while you speak: "Hey", "Hey what's", "Hey what's up".
    // So only remember the newest text here, and send it once, in onend.
    let text = ''
    recognition.onresult = (event) => {
      text = Array.from(event.results, (result) => result[0].transcript).join(' ').replace(/\s+/g, ' ').trim()
      setHeard(text)
    }
    recognition.onerror = ({ error }) => {
      text = ''
      if (error === 'not-allowed') setProblem('Allow the microphone in your browser, then try again.')
      else if (error !== 'aborted') setProblem('I didn’t catch that. Try again, or type your question.')
    }
    recognition.onend = () => {
      setListening(false)
      setHeard('')
      const question = text
      text = ''
      if (question) onText(question)
    }
    current.current = recognition
    setProblem('')
    setListening(true)
    recognition.start()
  }

  return { listening, heard, problem, toggle }
}

export function speak(text: string, language?: string | null) {
  if (!('speechSynthesis' in window)) return
  stopSpeaking()
  const speaksEnglish = !language || language.startsWith('en')
  const speech = new SpeechSynthesisUtterance(speaksEnglish ? text.replaceAll('AED', 'dirhams') : text)
  speech.lang = speaksEnglish ? ENGLISH : language
  window.speechSynthesis.speak(speech)
}

export function stopSpeaking() {
  if ('speechSynthesis' in window) window.speechSynthesis.cancel()
}
