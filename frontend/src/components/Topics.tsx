const TOPICS = [
  {
    title: 'Transfers',
    questions: [
      'What is the daily transfer limit?',
      'When do I need a one-time password?',
      'How long does a failed transfer refund take?',
    ],
  },
  {
    title: 'Cards',
    questions: [
      'I lost my card. What should I do?',
      'How much does a replacement card cost?',
      'What is the daily ATM withdrawal limit?',
    ],
  },
]

export function Topics({ onAsk }: { onAsk: (question: string) => void }) {
  return (
    <section className="topics" aria-labelledby="topics-title">
      <h2 id="topics-title">Common questions</h2>
      <div className="topic-grid">
        {TOPICS.map(({ title, questions }) => (
          <section className="topic" key={title}>
            <h3>{title}</h3>
            <ul>
              {questions.map((question) => (
                <li key={question}>
                  <button type="button" onClick={() => onAsk(question)}>
                    {question}
                    <svg viewBox="0 0 16 16" aria-hidden="true">
                      <path d="m6 3 5 5-5 5" />
                    </svg>
                  </button>
                </li>
              ))}
            </ul>
          </section>
        ))}
      </div>
    </section>
  )
}
