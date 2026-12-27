import { useEffect, useState } from 'react'
import type { Exchange } from '../types'

type Props = { exchange: Exchange; onRetry: () => void }

export function ExchangeView({ exchange, onRetry }: Props) {
  return (
    <article className="exchange">
      <p className="question">{exchange.question}</p>

      {exchange.status === 'waiting' && <Waiting />}

      {exchange.status === 'failed' && (
        <div className="failed">
          <p>No answer came back. Check that Spring Boot and Ollama are both running.</p>
          <button type="button" onClick={onRetry}>
            Try again
          </button>
        </div>
      )}

      {exchange.status === 'answered' && (
        <div className="answer">
          <p>{exchange.answer}</p>
          <footer>
            <span>{exchange.sources.length > 0 ? 'Files searched:' : 'No matching files'}</span>
            {exchange.sources.map((source) => (
              <code key={source}>{source}</code>
            ))}
            <span className="time">{exchange.seconds.toFixed(1)} s</span>
          </footer>
        </div>
      )}
    </article>
  )
}

function Waiting() {
  const [seconds, setSeconds] = useState(0)

  useEffect(() => {
    const timer = setInterval(() => setSeconds((s) => s + 1), 1000)
    return () => clearInterval(timer)
  }, [])

  return (
    <p className="waiting">
      Checking the policies… <span aria-hidden="true">{seconds} s</span>
    </p>
  )
}
