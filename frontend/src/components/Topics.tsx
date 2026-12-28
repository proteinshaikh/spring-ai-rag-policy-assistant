const TOPICS = [
  {
    title: 'My money',
    questions: ['Show my balance', 'How much did I spend today?', 'Where did my money go this month?'],
  },
  {
    title: 'Get things done',
    questions: ['I need a statement', 'I want a credit card', 'How much loan can I get?'],
  },
  {
    title: 'Help and rules',
    questions: [
      'I lost my card',
      'What is the daily transfer limit?',
      'Who is my relationship manager?',
    ],
  },
]

export function Topics({ onAsk }: { onAsk: (question: string) => void }) {
  return (
    <section className="topics" aria-labelledby="topics-title">
      <h2 id="topics-title">Try one of these</h2>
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
