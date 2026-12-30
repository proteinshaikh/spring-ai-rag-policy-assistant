const QUESTIONS = [
    'Show my balance',
    'Where did my money go this month?',
    'I want a credit card',
    'What is the daily transfer limit?',
]

export function Topics({onAsk}: { onAsk: (question: string) => void }) {
    return (
        <div className="suggestions">
            {QUESTIONS.map((question) => (
                <button key={question} type="button" onClick={() => onAsk(question)}>
                    {question}
                </button>
            ))}
        </div>
    )
}
