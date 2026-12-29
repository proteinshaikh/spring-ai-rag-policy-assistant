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
  current = Math.max(0, Math.min(index, slides.length - 1))
  slides.forEach((slide, i) => (slide.hidden = i !== current))
  reveal(showAll ? parts(slides[current]).length : 0)
  get('slides').scrollTo(0, 0)
  get('notes').textContent = slides[current].querySelector('aside')!.textContent
  get('deck-count').textContent = `${current + 1} of ${slides.length}`
  document.querySelector<HTMLElement>('.deck-line i')!.style.width = `${((current + 1) / slides.length) * 100}%`
  // Kept in the address, so a refresh in the middle of a talk returns to the same slide.
  history.replaceState(null, '', current ? `#slide-${current + 1}` : location.pathname)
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
  n: toggleNotes,
}

addEventListener('keydown', (event) => {
  if (index.open) {
    if (event.key.toLowerCase() === 'i') index.close()
    return
  }
  const target = event.target as HTMLElement
  const action = KEYS[event.key.length === 1 ? event.key.toLowerCase() : event.key]
  // Lower on the page the keys must scroll and type as usual.
  const { top, bottom } = deck.getBoundingClientRect()
  const inView = top > -innerHeight / 2 && bottom > innerHeight / 2
  if (!action || !inView || event.ctrlKey || event.metaKey || event.altKey) return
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
show(Number(/^#slide-(\d+)$/.exec(location.hash)?.[1] ?? 1) - 1)
