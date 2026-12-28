export type RequestType = 'CREDIT_CARD' | 'LOAN' | 'BLOCK_CARD' | 'CALLBACK'

// Matches Card.java. TypeScript uses "type" to know which other fields exist.
export type Card =
  | {
      type: 'balance'
      accounts: { name: string; number: string; balance: number }[]
      total: number
      cardOutstanding: number
    }
  | { type: 'transactions'; items: { date: string; description: string; amount: number }[] }
  | { type: 'spending'; total: number; categories: { name: string; amount: number }[] }
  | {
      type: 'purchases'
      total: number
      shops: { name: string; visits: number; card: string; amount: number }[]
    }
  | {
      type: 'statement'
      account: string
      from: string
      to: string
      count: number
      opening: number
      moneyIn: number
      moneyOut: number
      closing: number
      pdfUrl: string
      csvUrl: string
    }
  | { type: 'statementForm'; earliest: string; latest: string }
  | {
      type: 'creditCards'
      offers: {
        name: string
        benefit: string
        yearlyFee: number
        minimumSalary: number
        eligible: boolean
      }[]
    }
  | {
      type: 'details'
      rows: { label: string; value: string }[]
      action: { label: string; request: RequestType } | null
    }
  | {
      type: 'loan'
      amount: number
      months: number
      maxAmount: number
      maxMonths: number
      yearlyRate: number
      maxInstalment: number
    }
  | {
      type: 'contact'
      name: string
      role: string
      phone: string
      email: string
      hours: string
    }

// Picks one member of the union, for example CardOf<'loan'>.
export type CardOf<T extends Card['type']> = Extract<Card, { type: T }>

// Matches Answer.java
export type Answer = {
  answer: string
  sources: string[]
  card: Card | null
  suggestions: string[]
  translation: { language: Language; understoodAs: string; suggestionLabels: string[] } | null
}

export type Language = { name: string; code: string | null }

// "question" is sent to the server. "label" is shown instead, when a translated button was pressed.
export type Exchange = { id: string; question: string; label?: string; language?: Language } & (
  | { status: 'waiting' }
  | { status: 'failed'; message: string }
  | ({ status: 'answered' } & Answer)
)
