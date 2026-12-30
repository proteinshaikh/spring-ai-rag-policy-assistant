import {useActionState} from 'react'
import {sendRequest, type Receipt} from '../api'
import type {RequestType} from '../types'

type Props = { label: string; request: RequestType; quiet?: boolean }
type State = { receipt?: Receipt; failed?: boolean }

export function RequestButton({label, request, quiet}: Props) {
    // The form calls "send". React keeps the result in "state" and sets "isPending" meanwhile.
    const [state, send, isPending] = useActionState(async (): Promise<State> => {
        try {
            return {receipt: await sendRequest(request)}
        } catch (error) {
            console.error('POST /requests failed', error)
            return {failed: true}
        }
    }, {})

    if (state.receipt) {
        return (
            <p className="receipt" role="status">
                {state.receipt.message} Reference: <strong>{state.receipt.reference}</strong>
            </p>
        )
    }
    return (
        <form action={send}>
            <button className={quiet ? 'button quiet' : 'button'} disabled={isPending}>
                {label}
            </button>
            {state.failed && <p className="request-failed">That didn’t work. Please try again.</p>}
        </form>
    )
}
