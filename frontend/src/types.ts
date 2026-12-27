export type Exchange = { id: string; question: string } & (
  | { status: 'waiting' }
  | { status: 'failed' }
  | { status: 'answered'; answer: string; sources: string[]; seconds: number }
)
