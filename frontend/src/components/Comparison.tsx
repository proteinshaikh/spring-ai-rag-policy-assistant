type Side = { short: string; detail: string }
type Stage = { title: string; chatGpt: Side; here: Side }

// Keep every claim true. The online version sends some questions to Google, so its text differs.
const whereItGoes = (online: boolean): Side =>
  online
    ? {
        short: 'The bank can keep it inside',
        detail: 'The AI can run on the bank’s own computers. This online version uses Google.',
      }
    : { short: 'It stays on this computer', detail: 'The AI runs here. It does not need the internet.' }

const stages = (online: boolean): Stage[] => [
  {
    title: 'Where does your question go?',
    chatGpt: { short: 'To another company', detail: 'It is sent to OpenAI’s computers.' },
    here: whereItGoes(online),
  },
  {
    title: 'Where does the answer come from?',
    chatGpt: { short: 'Its memory', detail: 'What it learned from the internet. It can sound right and be wrong.' },
    here: { short: 'The bank’s own rules', detail: 'It finds the rule first, then answers from it.' },
  },
  {
    title: 'Who sees the account?',
    chatGpt: { short: 'It sees what you paste', detail: 'It is not connected to your account.' },
    here: { short: 'Not the AI', detail: 'Normal bank software shows the balance. It is never given to the AI.' },
  },
  {
    title: 'Who checks the answer?',
    chatGpt: { short: 'You do', detail: 'It does not know this bank’s fees.' },
    here: { short: 'The bank’s software', detail: 'It compares every number with the rules before you see it.' },
  },
]

const NEVER = ['Open your account', 'Move money', 'Change a bank rule']

export function Comparison({ online }: { online: boolean }) {
  return (
    <section className="compare" aria-labelledby="compare-title">
      <h2 id="compare-title"><span>ChatGPT answers from memory.</span> <span>We check the bank’s rules.</span></h2>
      <p className="asked">“What is the late payment fee?”</p>

      <div className="sides" aria-hidden="true">
        <p>ChatGPT</p>
        <p>Our assistant</p>
      </div>
      {stages(online).map(({ title, chatGpt, here }) => (
        <section className="stage" key={title}>
          <h3>{title}</h3>
          <div className="them">
            <strong>
              <span className="visually-hidden">ChatGPT: </span>
              {chatGpt.short}
            </strong>
            <p>{chatGpt.detail}</p>
          </div>
          <div className="us">
            <strong>
              <span className="visually-hidden">Our assistant: </span>
              {here.short}
            </strong>
            <p>{here.detail}</p>
          </div>
        </section>
      ))}

      <div className="never">
        <h3>What our AI can never do</h3>
        <ul>
          {NEVER.map((item) => (
            <li key={item}>
              <svg viewBox="0 0 16 16" aria-hidden="true">
                <path d="m4 4 8 8m0-8-8 8" />
              </svg>
              {item}
            </li>
          ))}
        </ul>
      </div>
      <p className="note">
        ChatGPT here means the public app, used on its own. It can also search the web, but it does not have the
        bank’s private rules. Before real customers use our assistant, it still needs a login, security tests and the
        bank’s approval.
      </p>
    </section>
  )
}
