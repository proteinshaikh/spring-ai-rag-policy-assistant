const money = new Intl.NumberFormat('en', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const whole = new Intl.NumberFormat('en', { maximumFractionDigits: 0 })
const day = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' })

export const formatMoney = (amount: number) => `${money.format(amount)} AED`
export const formatWhole = (amount: number) => `${whole.format(amount)} AED`
// "2021-02-03" is read as UTC, so it is also shown in UTC. Otherwise the day could shift.
export const formatDay = (isoDate: string) => day.format(new Date(isoDate))
