export type Exchange = { id: string; question: string } & (
  | { status: 'waiting' }
  | { status: 'failed'; message: string }
  | { status: 'answered'; answer: string; sources: string[] }
)
