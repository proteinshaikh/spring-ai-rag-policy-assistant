import {formatDay, formatMoney} from '../format'
import type {CardOf} from '../types'
import {Rows} from './Rows'

export function StatementCard({card}: { card: CardOf<'statement'> }) {
    return (
        <div className="card">
            <h3>{card.account}</h3>
            <Rows
                rows={[
                    {label: 'Period', value: `${formatDay(card.from)} to ${formatDay(card.to)}`},
                    {label: 'Transactions', value: String(card.count)},
                    {label: 'Opening balance', value: formatMoney(card.opening)},
                    {label: 'Money in', value: formatMoney(card.moneyIn)},
                    {label: 'Money out', value: formatMoney(card.moneyOut)},
                    {label: 'Closing balance', value: formatMoney(card.closing)},
                ]}
            />
            <p className="buttons">
                <a className="button" href={card.pdfUrl} download>
                    Download PDF
                </a>
                <a className="button quiet" href={card.csvUrl} download>
                    Download CSV
                </a>
            </p>
        </div>
    )
}

type FormProps = { card: CardOf<'statementForm'>; onAsk: (question: string) => void }

export function StatementForm({card, onAsk}: FormProps) {
    // The chosen dates become a normal chat message, so there is only one way to get a statement.
    function submit(form: FormData) {
        onAsk(`Statement from ${form.get('from')} to ${form.get('to')}`)
    }

    return (
        <form className="card dates" action={submit}>
            <label>
                From
                <input type="date" name="from" min={card.earliest} max={card.latest} required/>
            </label>
            <label>
                To
                <input type="date" name="to" min={card.earliest} max={card.latest} required/>
            </label>
            <button className="button">Get statement</button>
        </form>
    )
}
