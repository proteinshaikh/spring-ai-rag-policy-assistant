import { useRef, useState } from 'react'

type Side = { plain: string; technical: string }
type Stage = { title: string; chatGpt: Side; here: Side; safe: string }

// Keep every claim true. The online version sends some questions to Google, so its text differs.
const stages = (online: boolean): Stage[] => [
  {
    title: 'You ask a question',
    chatGpt: {
      plain: 'Your question goes over the internet to OpenAI, the company behind ChatGPT.',
      technical: 'The text is sent over HTTPS to a GPT model in OpenAI’s data centres.',
    },
    here: online
      ? {
          plain: 'Your question goes to the bank’s app first. This online version uses Google’s AI when it needs one.',
          technical: 'React calls Spring Boot. Spring AI calls Gemini here, or a model run by Ollama on the bank’s own server.',
        }
      : {
          plain: 'Your question goes to the bank’s app. The app and its AI both run on this computer.',
          technical: 'React calls Spring Boot. Spring AI calls the qwen3:4b model, run by Ollama on this machine.',
        },
    safe: online
      ? 'A bank can run the AI on its own computers, so questions stay inside.'
      : 'The question does not leave this computer.',
  },
  {
    title: 'It works out what you want',
    chatGpt: {
      plain: 'One big AI handles every message. It is not connected to your account.',
      technical: 'The text is cut into tokens, and the model reads them all together as its context.',
    },
    here: {
      plain: 'Normal bank software looks first. If you want your balance, it shows it without any AI.',
      technical: 'Java rules match the intent. The model is asked only if they fail, and it can only pick from a fixed list.',
    },
    safe: 'The AI is never given your account. It cannot leak what it does not have.',
  },
  {
    title: 'It looks for the facts',
    chatGpt: {
      plain: 'It uses what it learned from the internet, and can search the web. It does not have the bank’s private rules.',
      technical: 'Facts sit in the model’s trained weights. Web search can add public pages.',
    },
    here: {
      plain: 'It searches the bank’s own rules and takes the 4 closest ones.',
      technical: `Vector search: the question becomes an embedding, compared with 43 policy chunks. Top 4, similarity of at least ${online ? '0.53' : '0.55'}.`,
    },
    safe: 'The bank decides what it can read. No matching rule means it says “I don’t know”.',
  },
  {
    title: 'It writes the answer',
    chatGpt: {
      plain: 'It writes the words that are most likely to come next. It can sound sure and still be wrong.',
      technical: 'The model predicts one token at a time. An invented fact is called a hallucination.',
    },
    here: {
      plain: 'It writes in the same way, but with the bank’s rules in front of it. Like an open-book exam.',
      technical: 'RAG: the prompt holds the rules, the question and “answer only from the context”. The reply must be JSON.',
    },
    safe: 'The facts come from the bank. The AI only puts them into words.',
  },
  {
    title: 'Someone checks it',
    chatGpt: {
      plain: 'You do. It has safety filters, but nobody compares the answer with this bank’s rules.',
      technical: 'The filters look for harmful content, not for a wrong bank fee.',
    },
    here: {
      plain: 'Bank software compares every number with the rules. If one is wrong, you get the bank’s own text.',
      technical: 'AnswerCheck.java takes the numbers out of the answer and looks for each one in the chunks and the question.',
    },
    safe: 'If the AI invents a fee, the software catches the number before you see it.',
  },
]

const NEVER = ['Open your account', 'Move money', 'Change a bank rule']

export function Comparison({ online }: { online: boolean }) {
  // The browser's own <dialog> handles the Escape key, the focus and the dark background.
  const dialog = useRef<HTMLDialogElement>(null)
  const [step, setStep] = useState(0)
  const all = stages(online)
  const stage = all[step]

  function go(next: number) {
    setStep(next)
    dialog.current?.scrollTo(0, 0)
  }

  return (
    <>
      <button
        type="button"
        className="hero-button"
        onClick={() => {
          setStep(0)
          dialog.current?.showModal()
        }}
      >
        Is it safe? Compare with ChatGPT
      </button>

      <dialog
        ref={dialog}
        className="compare"
        aria-labelledby="compare-title"
        // A press on the dark background lands on the dialog itself, not on its content.
        onClick={(event) => event.target === event.currentTarget && dialog.current?.close()}
      >
        <div className="popup">
          <header>
            <p>{stage ? `Stage ${step + 1} of ${all.length}` : 'In short'}</p>
            <button type="button" className="close" aria-label="Close" onClick={() => dialog.current?.close()}>
              <svg viewBox="0 0 16 16" aria-hidden="true">
                <path d="m3 3 10 10m0-10L3 13" />
              </svg>
            </button>
          </header>

          <div className="progress" aria-hidden="true">
            {[...all, null].map((_item, index) => (
              <i key={index} className={index <= step ? 'done' : undefined} />
            ))}
          </div>

          <div aria-live="polite">
            <h2 id="compare-title">{stage ? stage.title : 'What our AI can never do'}</h2>
            {stage ? (
              <>
                <div className="sides">
                  <SideCard name="ChatGPT" side={stage.chatGpt} />
                  <SideCard name="Our assistant" side={stage.here} ours />
                </div>
                <p className="safe">
                  <b>Why it is safer</b> {stage.safe}
                </p>
              </>
            ) : (
              <>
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
                <p>
                  The AI has only one job: words. Before real customers use it, it still needs a login, security tests
                  and the bank’s approval.
                </p>
              </>
            )}
          </div>

          <footer>
            {step > 0 && (
              <button type="button" className="button quiet" onClick={() => go(step - 1)}>
                Back
              </button>
            )}
            {stage ? (
              <button type="button" className="button" onClick={() => go(step + 1)}>
                Next
              </button>
            ) : (
              <a className="button" href="/learn.html">
                See how it all works
              </a>
            )}
          </footer>
        </div>
      </dialog>
    </>
  )
}

function SideCard({ name, side, ours = false }: { name: string; side: Side; ours?: boolean }) {
  return (
    <section className={ours ? 'us' : 'them'}>
      <h3>{name}</h3>
      <p className="plain">{side.plain}</p>
      <p className="technical">
        <b>Technical</b> {side.technical}
      </p>
    </section>
  )
}
