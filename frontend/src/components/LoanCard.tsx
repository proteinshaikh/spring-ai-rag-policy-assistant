import {useState} from 'react'
import {formatMoney, formatWhole} from '../format'
import type {CardOf} from '../types'
import {RequestButton} from './RequestButton'

// Standard formula for equal monthly payments on a reducing balance.
function monthlyPayment(amount: number, months: number, yearlyRate: number) {
    const rate = yearlyRate / 100 / 12
    return (amount * rate) / (1 - (1 + rate) ** -months)
}

export function LoanCard({card}: { card: CardOf<'loan'> }) {
    const [amount, setAmount] = useState(card.amount)
    const [months, setMonths] = useState(card.months)
    const payment = monthlyPayment(amount, months, card.yearlyRate)
    const tooHigh = payment > card.maxInstalment

    return (
        <div className="card">
            <p className="figure">
                {formatMoney(payment)} <small>a month</small>
            </p>
            <label className="slider">
        <span>
          Amount <strong>{formatWhole(amount)}</strong>
        </span>
                <input
                    type="range"
                    min={5000}
                    max={card.maxAmount}
                    step={1000}
                    value={amount}
                    onChange={(event) => setAmount(Number(event.target.value))}
                />
            </label>
            <label className="slider">
        <span>
          Time <strong>{months} months</strong>
        </span>
                <input
                    type="range"
                    min={6}
                    max={card.maxMonths}
                    step={6}
                    value={months}
                    onChange={(event) => setMonths(Number(event.target.value))}
                />
            </label>
            <p className="note">
                {card.yearlyRate}% a year. Total to repay: {formatMoney(payment * months)}.
            </p>
            {tooHigh ? (
                <p className="request-failed">
                    This is more than half of your salary. Choose a smaller amount or a longer time.
                </p>
            ) : (
                <RequestButton label="Apply for this loan" request="LOAN"/>
            )}
        </div>
    )
}
