import { pageInView, reel } from './reel'

// Runs the slides in learn.html. To change a slide, edit the HTML: no code needed.
const get = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T

const ONLINE = import.meta.env.VITE_ONLINE_DEMO === 'true'
document.querySelectorAll<HTMLElement>('[data-only]').forEach((element) => {
  if ((element.dataset.only === 'online') !== ONLINE) element.remove()
})

const deck = get('deck')
const slides = [...document.querySelectorAll<HTMLElement>('.slide')]
const parts = (slide: HTMLElement) => [...slide.querySelectorAll<HTMLElement>('.later')]
let current = 0
let shown = 0

function show(index: number, showAll = false) {
  const slide = Math.max(0, Math.min(index, slides.length - 1))
  slides.forEach((element, i) => (element.hidden = !reel.matches && i !== slide))
  if (reel.matches) slides[slide].scrollIntoView()
  else get('slides').scrollTo(0, 0)
  enter(slide, showAll || reel.matches)
}

function enter(slide: number, showAll: boolean) {
  current = slide
  reveal(showAll ? parts(slides[current]).length : 0)
  get('notes').textContent = slides[current].querySelector('aside')!.textContent
  get('deck-count').textContent = `${current + 1} of ${slides.length}`
  document.querySelector<HTMLElement>('.deck-line i')!.style.width = `${((current + 1) / slides.length) * 100}%`
  // Kept in the address, so a refresh in the middle of a talk returns to the same slide.
  history.replaceState(null, '', `#slide-${current + 1}`)
}

function reveal(count: number) {
  shown = count
  parts(slides[current]).forEach((part, i) => part.classList.toggle('shown', i < count))
  get<HTMLButtonElement>('deck-back').disabled = current === 0 && shown === 0
  get<HTMLButtonElement>('deck-next').disabled =
    current === slides.length - 1 && shown === parts(slides[current]).length
}

function next() {
  const all = parts(slides[current])
  if (shown < all.length) {
    reveal(shown + 1)
    all[shown - 1].scrollIntoView({ block: 'nearest' })
  } else if (current < slides.length - 1) show(current + 1)
}

function back() {
  if (shown > 0) reveal(shown - 1)
  else if (current > 0) show(current - 1, true)
}

function toggleNotes() {
  get('notes').hidden = !get('notes').hidden
  get('deck-notes').setAttribute('aria-pressed', String(!get('notes').hidden))
}

function toggleFull() {
  if (document.fullscreenElement) document.exitFullscreen()
  else deck.requestFullscreen().catch(() => {})
}

// The index: every slide by name. A jump shows all points of that slide at once.
const index = get<HTMLDialogElement>('deck-index')
index.querySelector('ol')!.innerHTML = slides
  .map((slide) => `<li><button type="button">${slide.querySelector('h1, h2')!.textContent}</button></li>`)
  .join('')
const links = [...index.querySelectorAll('button')]
links.forEach((link, i) =>
  link.addEventListener('click', () => {
    index.close()
    show(i, true)
  }),
)
index.addEventListener('click', (event) => event.target === index && index.close())

function openIndex() {
  links.forEach((link, i) => link.toggleAttribute('aria-current', i === current))
  index.showModal()
  links[current].focus()
}

// In the reel all slides are in one long list, and the swipe chooses the slide.
// It waits for the end of the swipe, because a change during it makes the browser snap back.
let settle = 0
get('slides').addEventListener('scroll', () => {
  clearTimeout(settle)
  settle = window.setTimeout(() => {
    if (deck.hidden || !reel.matches) return
    const slide = pageInView(get('slides'), slides)
    if (slide !== current) enter(slide, true)
  }, 120)
})
reel.addEventListener('change', () => deck.hidden || show(current, true))
slides.forEach((slide) => parts(slide).forEach((part, i) => part.style.setProperty('--i', String(i + 1))))

// PageUp and PageDown are the keys that presentation clickers send.
const KEYS: Record<string, () => void> = {
  ArrowRight: next,
  PageDown: next,
  ' ': next,
  ArrowDown: () => show(current + 1, true),
  ArrowUp: () => show(current - 1, true),
  i: openIndex,
  ArrowLeft: back,
  PageUp: back,
  Home: () => show(0),
  End: () => show(slides.length - 1),
  f: toggleFull,
  Escape: close, // in full screen the browser uses the first Escape to leave it
  n: toggleNotes,
}

addEventListener('keydown', (event) => {
  if (index.open) {
    if (event.key.toLowerCase() === 'i') index.close()
    return
  }
  const target = event.target as HTMLElement
  const action = KEYS[event.key.length === 1 ? event.key.toLowerCase() : event.key]
  if (deck.hidden || !action || event.ctrlKey || event.metaKey || event.altKey) return
  if (target.closest('input, select, textarea') || (event.key === ' ' && target.closest('button, a, summary'))) return
  event.preventDefault()
  action()
})

get('deck-next').addEventListener('click', next)
get('deck-back').addEventListener('click', back)
get('deck-open').addEventListener('click', openIndex)
get('deck-notes').addEventListener('click', toggleNotes)
get('deck-full').addEventListener('click', toggleFull)
get('deck-full').hidden = !document.fullscreenEnabled
document.addEventListener('fullscreenchange', () => {
  get('deck-full').textContent = document.fullscreenElement ? 'Exit full screen' : 'Full screen'
})

// While the slides are open, the page behind cannot be reached with the keyboard.
const others = [...document.body.children].filter((element) => element !== deck && element.tagName !== 'SCRIPT')

function open(slide: number) {
  dispatchEvent(new Event('present')) // pauses the animation
  deck.hidden = false
  others.forEach((element) => element.toggleAttribute('inert', true))
  deck.focus()
  show(slide)
}

function close() {
  if (document.fullscreenElement) document.exitFullscreen()
  deck.hidden = true
  others.forEach((element) => element.removeAttribute('inert'))
  history.replaceState(null, '', location.pathname)
  get('present').focus()
}

get('present').addEventListener('click', () => {
  open(0)
  // Some browsers refuse full screen. The slides still cover the whole window.
  deck.requestFullscreen?.().catch(() => {})
})
get('deck-close').addEventListener('click', close)
const saved = /^#slide-(\d+)$/.exec(location.hash)
if (saved) open(Number(saved[1]) - 1)
