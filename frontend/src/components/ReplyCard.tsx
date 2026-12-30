import {formatDay, formatMoney, formatWhole} from '../format'
import type {Card} from '../types'
import {LoanCard} from './LoanCard'
import {RequestButton} from './RequestButton'
import {Rows} from './Rows'
import {StatementCard, StatementForm} from './StatementCards'

type Props = { card: Card; onAsk: (question: string) => void }

// Chooses the panel for a reply. Like a Java switch over a sealed interface.
export function ReplyCard({card, onAsk}: Props) {
    switch (card.type) {
        case 'balance':
            return (
                <div className="card">
                    <ul className="accounts">
                        {card.accounts.map((account) => (
                            <li key={account.number}>
                <span>
                  {account.name} <small>{account.number}</small>
                </span>
                                <strong>{formatMoney(account.balance)}</strong>
                            </li>
                        ))}
                    </ul>
                    <Rows
                        rows={[
                            {label: 'Total in accounts', value: formatMoney(card.total)},
                            {label: 'Owed on credit card', value: formatMoney(card.cardOutstanding)},
                        ]}
                    />
                </div>
            )

        case 'transactions':
            return (
                <ul className="card items">
                    {card.items.map((item, index) => (
                        <li key={index}>
              <span>
                {item.description} <small>{formatDay(item.date)}</small>
              </span>
                            <strong className={item.amount > 0 ? 'in' : undefined}>
                                {item.amount > 0 && '+'}
                                {formatMoney(item.amount)}
                            </strong>
                        </li>
                    ))}
                </ul>
            )

        case 'purchases':
            return (
                <ul className="card items">
                    {card.shops.map((shop) => (
                        <li key={shop.name}>
              <span>
                {shop.name}{' '}
                  <small>
                  {shop.card}
                      {shop.visits > 1 && `, ${shop.visits} visits`}
                </small>
              </span>
                            <strong>{formatMoney(shop.amount)}</strong>
                        </li>
                    ))}
                </ul>
            )

        case 'spending': {
            const largest = Math.max(...card.categories.map((category) => category.amount), 1)
            return (
                <ul className="card bars">
                    {card.categories.map(({name, amount}) => (
                        <li key={name} title={`${name}: ${Math.round((amount / card.total) * 100)}% of spending`}>
                            <span>{name}</span>
                            <span className="track">
                <span className="bar" style={{width: `${(amount / largest) * 100}%`}}/>
              </span>
                            <span className="value">{formatMoney(amount)}</span>
                        </li>
                    ))}
                </ul>
            )
        }

        case 'statement':
            return <StatementCard card={card}/>

        case 'statementForm':
            return <StatementForm card={card} onAsk={onAsk}/>

        case 'creditCards':
            return (
                <ul className="offers">
                    {card.offers.map((offer) => (
                        <li className="card" key={offer.name}>
                            <h3>{offer.name}</h3>
                            <p>{offer.benefit}</p>
                            <p className="note">
                                {offer.yearlyFee === 0 ? 'No yearly fee' : `${formatWhole(offer.yearlyFee)} a year`}.
                                Salary from {formatWhole(offer.minimumSalary)}.
                            </p>
                            {offer.eligible ? (
                                <RequestButton label="Apply" request="CREDIT_CARD"/>
                            ) : (
                                <p className="note">Your salary is below the minimum for this card.</p>
                            )}
                        </li>
                    ))}
                </ul>
            )

        case 'details':
            return (
                <div className="card">
                    <Rows rows={card.rows}/>
                    {card.action && <RequestButton label={card.action.label} request={card.action.request}/>}
                </div>
            )

        case 'loan':
            return <LoanCard card={card}/>

        case 'contact':
            return (
                <div className="card">
                    <h3>{card.name}</h3>
                    <p className="note">{card.role}</p>
                    <Rows
                        rows={[
                            {label: 'Phone', value: card.phone},
                            {label: 'Email', value: card.email},
                            {label: 'Hours', value: card.hours},
                        ]}
                    />
                    <RequestButton label="Ask for a call back" request="CALLBACK"/>
                </div>
            )
    }
}
