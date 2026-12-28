import type { Exchange } from '../types'
import { Logo } from './Logo'
import { ReplyCard } from './ReplyCard'

type Props = {
  exchange: Exchange
  isLast: boolean
  onRetry: () => void
  onAsk: (question: string, label?: string) => void
}

// Customers see a policy name, not a file name.
const POLICY_NAMES: Record<string, string> = {
  'accounts.txt': 'Account policy',
  'cards.txt': 'Card policy',
  'credit-cards.txt': 'Credit card policy',
  'loans.txt': 'Loan policy',
  'salary.txt': 'Salary policy',
  'services.txt': 'Service policy',
  'transfers.txt': 'Transfer policy',
}

export function ExchangeView({ exchange, isLast, onRetry, onAsk }: Props) {
  return (
    <article className="exchange">
      <p className="question" dir="auto">
        {exchange.label ?? exchange.question}
      </p>

      <div className="reply">
        <span className="avatar">
          <Logo />
        </span>

        {exchange.status === 'waiting' && <p className="waiting">One moment</p>}

        {exchange.status === 'failed' && (
          <div className="failed">
            <p>{exchange.message}</p>
            <button type="button" onClick={onRetry}>
              Try again
            </button>
          </div>
        )}

        {exchange.status === 'answered' && (
          <div className="answer">
            <p dir="auto">{exchange.answer}</p>
            {exchange.card && <ReplyCard card={exchange.card} onAsk={onAsk} />}
            {exchange.sources.length > 0 && (
              <footer>
                Policies checked:{' '}
                {exchange.sources.map((source) => POLICY_NAMES[source] ?? source).join(', ')}
              </footer>
            )}
            {isLast && exchange.suggestions.length > 0 && (
              <div className="suggestions">
                {exchange.suggestions.map((suggestion, index) => {
                  const label = exchange.translation?.suggestionLabels[index]
                  return (
                  <button key={suggestion} type="button" dir="auto" onClick={() => onAsk(suggestion, label)}>
                    {label ?? suggestion}
                  </button>
                  )
                })}
              </div>
            )}
          </div>
        )}
      </div>
    </article>
  )
}
