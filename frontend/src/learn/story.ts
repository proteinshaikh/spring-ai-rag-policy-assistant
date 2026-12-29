import { STORIES } from './stories'

// Shows one step at a time. The details stay closed until the reader opens them.
const MORE = [
  ['why', 'Why do we need it?'],
  ['examples', 'Examples'],
  ['make', 'How do you make it?'],
  ['here', 'In this project'],
  ['wrong', 'What can go wrong?'],
] as const

const get = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T
let story = 0
let step = 0

function show() {
  const { title, steps } = STORIES[story]
  const now = steps[step]
  document
    .querySelectorAll('#stories button')
    .forEach((button, i) => button.setAttribute('aria-pressed', String(i === story)))

  get('steps-row').innerHTML = steps
    .map(({ name }, i) => `<li><button type="button" ${i === step ? 'aria-current="step"' : ''}>${name}</button></li>`)
    .join('')
  document.querySelectorAll('#steps-row button').forEach((button, i) =>
    button.addEventListener('click', () => {
      go(i)
      document.querySelectorAll<HTMLElement>('#steps-row button')[i].focus()
    }),
  )

  get('stage').innerHTML =
    `<h2>${now.name}</h2><p class="what">${now.what}</p>` +
    `<div class="turn"><pre>${now.in}</pre><span aria-label="becomes">→</span><pre>${now.out}</pre></div>` +
    `<p class="word">AI people call this: <b>${now.word}</b></p>` +
    `<details><summary>Tell me more</summary><div class="facts">${MORE.map(([key, label]) => `<div><h3>${label}</h3><p>${now[key]}</p></div>`).join('')}</div></details>`

  const isLast = step === steps.length - 1
  get<HTMLButtonElement>('back').disabled = step === 0
  get('next').textContent = !isLast ? 'Next' : story < STORIES.length - 1 ? STORIES[story + 1].title : 'Start again'
  get('count').textContent = `Step ${step + 1} of ${steps.length}`
  get('stage').setAttribute('aria-label', title)
}

function go(newStep: number, newStory = story) {
  story = newStory
  step = newStep
  show()
}

get('stories').innerHTML = STORIES.map(({ title }) => `<button type="button">${title}</button>`).join('')
document.querySelectorAll('#stories button').forEach((button, i) => button.addEventListener('click', () => go(0, i)))
get('back').addEventListener('click', () => go(step - 1))
get('next').addEventListener('click', () => {
  if (step < STORIES[story].steps.length - 1) go(step + 1)
  else go(0, (story + 1) % STORIES.length)
})
show()
