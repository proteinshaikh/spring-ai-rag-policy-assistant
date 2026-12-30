import type {Ref} from 'react'

type Props = {
    ref: Ref<HTMLInputElement> // React 19: ref is a normal prop, no forwardRef needed
    busy: boolean
    onAsk: (question: string) => void
}

export function Composer({ref, busy, onAsk}: Props) {
    // React 19: a form can take a function. React clears the box afterwards.
    function submit(form: FormData) {
        const question = String(form.get('question')).trim()
        if (question) onAsk(question)
    }

    return (
        <form className="composer" action={submit}>
            <label htmlFor="question" className="visually-hidden">
                Your question
            </label>
            <input
                ref={ref}
                id="question"
                name="question"
                placeholder="Try “how much did I spend today?”"
                autoComplete="off"
                maxLength={300}
                readOnly={busy}
                required
            />
            <button type="submit" disabled={busy}>
                Ask
            </button>
        </form>
    )
}
