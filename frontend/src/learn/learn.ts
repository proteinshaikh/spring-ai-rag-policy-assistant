import '@fontsource-variable/nunito'
import scores from './scores.json'

// The guide is mostly plain HTML in learn.html. This file adds the flow chart and the search demo.
// scores.json was measured with nomic-embed-text. Measure again if the policies or the model change.

type Box = { x: number; y: number; label: string; ai?: boolean }

const BOXES: Record<string, Box> = {
  ask: { x: 40, y: 20, label: 'You ask' },
  lang: { x: 40, y: 105, label: 'Other language?' },
  into: { x: 260, y: 105, label: 'Translate to English', ai: true },
  rules: { x: 40, y: 195, label: 'Do rules know it?' },
  und: { x: 260, y: 285, label: 'Understand it', ai: true },
  acc: { x: 40, y: 360, label: 'Look up account' },
  find: { x: 260, y: 375, label: 'Find 4 closest lines', ai: true },
  write: { x: 260, y: 465, label: 'Write the answer', ai: true },
  check: { x: 40, y: 465, label: 'Check the numbers' },
  back: { x: 40, y: 555, label: 'Translate back?' },
  out: { x: 260, y: 555, label: 'Translate the reply', ai: true },
  end: { x: 40, y: 640, label: 'You see the answer' },
}

// Each key is "from-to". Each value is the SVG path of the arrow.
const ARROWS: Record<string, string> = {
  'ask-lang': 'M127 70V101',
  'lang-into': 'M215 130H256',
  'lang-rules': 'M112 155V191',
  'into-rules': 'M347 155V175H165V191',
  'rules-acc': 'M80 245V356',
  'rules-und': 'M165 245V300H256',
  'und-acc': 'M260 322H150V356',
  'und-find': 'M347 335V371',
  'find-write': 'M347 425V461',
  'write-check': 'M260 490H219',
  'check-back': 'M127 515V551',
  'acc-back': 'M40 385H16V580H36',
  'back-out': 'M215 580H256',
  'back-end': 'M127 605V636',
  'out-end': 'M347 605V665H219',
}

const ARROW_LABELS = [
  { x: 237, y: 122, text: 'yes' },
  { x: 94, y: 178, text: 'no' },
  { x: 62, y: 300, text: 'yes' },
  { x: 184, y: 268, text: 'no' },
  { x: 200, y: 341, text: 'account' },
  { x: 378, y: 358, text: 'policy' },
  { x: 237, y: 572, text: 'yes' },
  { x: 109, y: 627, text: 'no' },
]

// "path" lists the boxes that a question passes, in order.
const EXAMPLES = [
  {
    question: 'Show my balance',
    path: 'ask lang rules acc back end',
    calls: 'No AI used',
    steps: [
      'The message is in English.',
      'A Java rule knows the word “balance”.',
      'Java reads the account and writes the reply.',
    ],
  },
  {
    question: 'What is the late payment fee?',
    path: 'ask lang rules und find write check back end',
    calls: '2 AI calls: embed, answer',
    steps: [
      'The rules see a policy question, so it needs a search.',
      'The embedding model turns the question into numbers, and Java finds the closest policy lines.',
      'The chat model writes an answer from those lines.',
      'Java checks that 200 AED really is in the policy.',
    ],
  },
  {
    question: 'someone nicked my wallet',
    path: 'ask lang rules und acc back end',
    calls: '1 AI call: classify',
    steps: [
      'No rule knows the word “nicked”.',
      'The chat model picks “lost card” from a fixed list.',
      'Java writes the reply about blocking the card.',
    ],
  },
  {
    question: 'Can I repay my loan early? … what is the fee',
    path: 'ask lang rules und find write check back end',
    calls: '3 AI calls: rewrite, embed, answer',
    steps: [
      '“What is the fee” is unclear alone.',
      'The chat model uses the earlier question to write a full one.',
      'Search finds the early repayment line, and the model answers from it.',
      'Java checks the numbers: 1% and 10,000 AED.',
    ],
  },
  {
    question: 'كم رصيدي (what is my balance)',
    path: 'ask lang into rules acc back out end',
    calls: '2 AI calls: translate in, translate out',
    steps: [
      'Java sees Arabic letters, and the chat model translates the message to English.',
      'A Java rule knows the word “balance”, and Java reads the account.',
      'Java hides the numbers, the model translates the reply, and Java puts the numbers back.',
      'This is the online version. On a laptop the reply stays in English.',
    ],
  },
]

const TOP_K = 4

function find<T extends Element = HTMLElement>(id: string) {
  return document.getElementById(id) as unknown as T
}

function drawFlow() {
  const marker = (id: string, color: string) =>
    `<marker id="${id}" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="12" markerHeight="12" markerUnits="userSpaceOnUse" orient="auto"><path d="M0 0L10 5L0 10z" fill="${color}"/></marker>`
  const arrows = Object.entries(ARROWS).map(([key, d]) => `<path class="e" id="e-${key}" d="${d}"/>`)
  const labels = ARROW_LABELS.map(({ x, y, text }) => `<text class="l" x="${x}" y="${y}">${text}</text>`)
  const boxes = Object.entries(BOXES).map(
    ([key, { x, y, label, ai }]) =>
      `<g class="n${ai ? ' ai' : ''}" id="n-${key}"><rect x="${x}" y="${y}" width="175" height="50" rx="16"/><text x="${x + 87.5}" y="${y + 31}">${label}</text></g>`,
  )
  find('flow').innerHTML =
    `<defs>${marker('arrow', '#fff')}${marker('arrow-on', 'var(--bright)')}</defs>` +
    [...arrows, ...labels, ...boxes].join('')
}

function showExample(index: number) {
  const { path, calls, steps } = EXAMPLES[index]
  const boxes = path.split(' ')
  const arrows = boxes.slice(1).map((box, i) => `${boxes[i]}-${box}`)
  for (const key in BOXES) find(`n-${key}`).classList.toggle('on', boxes.includes(key))
  for (const key in ARROWS) {
    const on = arrows.includes(key)
    find(`e-${key}`).classList.toggle('on', on)
    find(`e-${key}`).setAttribute('marker-end', `url(#${on ? 'arrow-on' : 'arrow'})`)
  }
  find('calls').textContent = calls
  find('steps').innerHTML = steps.map((step) => `<li>${step}</li>`).join('')
  document
    .querySelectorAll('#pick button')
    .forEach((button, i) => button.setAttribute('aria-pressed', String(i === index)))
}

function showSearch() {
  const threshold = Number(find<HTMLInputElement>('th').value)
  const { closest } = scores[Number(find<HTMLSelectElement>('q').value)]
  const passes = closest.map(({ score }, i) => i < TOP_K && score >= threshold)
  const count = passes.filter(Boolean).length
  find('tv').textContent = threshold.toFixed(2)
  find('verdict').textContent =
    count === 0
      ? 'Nothing passes, so the customer gets “I don’t know that one.”'
      : `${count} ${count === 1 ? 'line goes' : 'lines go'} to the model.`
  find('hits').innerHTML = closest
    .map(
      ({ score, text }, i) =>
        `<div class="bar ${passes[i] ? 'ok' : ''}"><div><span>${text}</span><span>${score.toFixed(3)}</span></div><i><b style="width:${score * 100}%"></b></i></div>`,
    )
    .join('')
}

drawFlow()
find('pick').innerHTML = EXAMPLES.map(({ question }) => `<button type="button">${question}</button>`).join('')
document
  .querySelectorAll('#pick button')
  .forEach((button, i) => button.addEventListener('click', () => showExample(i)))
showExample(1)

find('q').innerHTML = scores.map(({ question }, i) => `<option value="${i}">${question}</option>`).join('')
find('q').addEventListener('change', showSearch)
find('th').addEventListener('input', showSearch)
showSearch()

// On a phone each table cell shows its column name.
document.querySelectorAll<HTMLTableCellElement>('.stack td:nth-child(n+2)').forEach((cell) => {
  cell.dataset.l = cell.closest('table')?.rows[0].cells[cell.cellIndex].textContent ?? ''
})
