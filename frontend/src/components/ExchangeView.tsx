import type { Exchange } from '../types'
import { Logo } from './Logo'

type Props = { exchange: Exchange; onRetry: () => void }

// Customers see a policy name, not a file name.
const POLICY_NAMES: Record<string, string> = {
  'cards.txt': 'Card policy',
  'transfers.txt': 'Transfer policy',
}

export function ExchangeView({ exchange, onRetry }: Props) {
  return (
    <article className="exchange">
      <p className="question">{exchange.question}</p>

      <div className="reply">
        <span className="avatar">
          <Logo />
        </span>

        {exchange.status === 'waiting' && <p className="waiting">Checking our policies</p>}

        {exchange.status === 'failed' && (
          <div className="failed">
            <p>We couldn’t get an answer just now. Please try again.</p>
            <button type="button" onClick={onRetry}>
              Try again
            </button>
          </div>
        )}

        {exchange.status === 'answered' && (
          <div className="answer">
            <p>{exchange.answer}</p>
            {exchange.sources.length > 0 && (
              <footer>
                Policies checked:{' '}
                {exchange.sources.map((source) => POLICY_NAMES[source] ?? source).join(', ')}
              </footer>
            )}
          </div>
        )}
      </div>
    </article>
  )
}
