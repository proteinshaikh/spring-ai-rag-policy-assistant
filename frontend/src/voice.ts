import { useEffect, useRef, useState } from 'react'

// Only the parts we use. TypeScript has no built-in types for this browser feature.
type Recognition = {
  lang: string
  onresult: (event: { results: { [i: number]: { [i: number]: { transcript: string } } } }) => void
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

// A custom hook: state and functions that a component can reuse, like a small service class.
export function useVoice(onText: (text: string) => void) {
  const [listening, setListening] = useState(false)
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
    recognition.lang = ENGLISH
    recognition.onresult = (event) => {
      const text = event.results[0][0].transcript.trim()
      if (text) onText(text)
    }
    recognition.onerror = ({ error }) => {
      if (error === 'not-allowed') setProblem('Allow the microphone in your browser, then try again.')
      else if (error !== 'aborted') setProblem('I didn’t catch that. Try again, or type your question.')
    }
    recognition.onend = () => setListening(false)
    current.current = recognition
    setProblem('')
    setListening(true)
    recognition.start()
  }

  return { listening, problem, toggle }
}

export function speak(text: string) {
  if (!('speechSynthesis' in window)) return
  stopSpeaking()
  const speech = new SpeechSynthesisUtterance(text.replaceAll('AED', 'dirhams'))
  speech.lang = ENGLISH
  window.speechSynthesis.speak(speech)
}

export function stopSpeaking() {
  if ('speechSynthesis' in window) window.speechSynthesis.cancel()
}
