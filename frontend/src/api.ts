// Matches the Answer record in PolicyController.java
export type Answer = {
  answer: string
  sources: string[]
}

export async function askPolicy(question: string): Promise<Answer> {
  const response = await fetch('/ask', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text: question }),
  })
  if (!response.ok) {
    throw new Error(`The server replied with status ${response.status}`)
  }
  return response.json()
}
