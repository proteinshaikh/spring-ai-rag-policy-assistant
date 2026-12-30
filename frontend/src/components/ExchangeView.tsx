import type {Exchange} from '../types'
import {ReplyCard} from './ReplyCard'

type Props = {
    exchange: Exchange
    isLast: boolean
    onRetry: () => void
    onAsk: (question: string) => void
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

export function ExchangeView({exchange, isLast, onRetry, onAsk}: Props) {
    return (
        <article className="exchange">
            <p className="question">{exchange.question}</p>

            <div className="reply">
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
                        <p>{exchange.answer}</p>
                        {exchange.card && <ReplyCard card={exchange.card} onAsk={onAsk}/>}
                        {exchange.sources.length > 0 && (
                            <footer>
                                Policies checked:{' '}
                                {exchange.sources.map((source) => POLICY_NAMES[source] ?? source).join(', ')}
                            </footer>
                        )}
                        {isLast && exchange.suggestions.length > 0 && (
                            <div className="suggestions">
                                {exchange.suggestions.map((suggestion) => (
                                    <button key={suggestion} type="button" onClick={() => onAsk(suggestion)}>
                                        {suggestion}
                                    </button>
                                ))}
                            </div>
                        )}
                    </div>
                )}
            </div>
        </article>
    )
}
