import type {Answer, RequestType} from './types'

export type Receipt = { reference: string; message: string }

// Carries a message from the server that is written for the customer.
export class AskError extends Error {
}

export async function askAssistant(question: string, previous: string[]): Promise<Answer> {
    const response = await fetch('/ask', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({text: question, previous}),
        signal: AbortSignal.timeout(120_000),
    })
    if (!response.ok) {
        // The proxy in front of the server may reply with HTML, so the body may not be JSON.
        const problem = await response.json().catch(() => null)
        if (typeof problem?.message === 'string') throw new AskError(problem.message)
        throw new Error(`The server replied with status ${response.status}`)
    }
    return response.json()
}

export async function sendRequest(type: RequestType): Promise<Receipt> {
    const response = await fetch('/requests', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({type}),
        signal: AbortSignal.timeout(20_000),
    })
    if (!response.ok) throw new Error(`The server replied with status ${response.status}`)
    return response.json()
}
