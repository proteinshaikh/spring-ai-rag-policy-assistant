import '@fontsource-variable/nunito'
import data from './scores.json'

// The search chart. The rest of the guide is plain HTML in learn.html.
// scores.json was measured with nomic-embed-text. Measure again if the policies or the model change.

const TOP_K = 4
const CENTRE = 200
const get = <T extends Element = HTMLElement>(id: string) => document.getElementById(id) as unknown as T

// A score of 0.9 is in the middle, 0.25 is at the edge.
const radius = (score: number) => ((0.9 - score) / 0.65) * 190

// Dots are spread around the circle in file order, so the rules of one file sit together.
const place = (score: number, i: number) => {
  const angle = (i / data.chunks.length) * 2 * Math.PI - Math.PI / 2
  return { x: CENTRE + radius(score) * Math.cos(angle), y: CENTRE + radius(score) * Math.sin(angle) }
}

function showSearch() {
  const threshold = Number(get<HTMLInputElement>('th').value)
  const { scores } = data.questions[Number(get<HTMLSelectElement>('q').value)]
  const best = scores.map((score, i) => ({ score, i })).sort((a, b) => b.score - a.score)
  const chosen = best.slice(0, TOP_K).filter(({ score }) => score >= threshold)
  const isChosen = (i: number) => chosen.some((item) => item.i === i)

  get('target').innerHTML =
    `<circle class="zone" cx="200" cy="200" r="${radius(threshold)}"/>` +
    scores
      .map((score, i) => {
        const { x, y } = place(score, i)
        const title = `<title>${score.toFixed(2)} ${data.chunks[i].text}</title>`
        return `<circle class="${isChosen(i) ? 'chosen' : 'dot'}" cx="${x}" cy="${y}" r="${isChosen(i) ? 11 : 6}">${title}</circle>`
      })
      .join('') +
    chosen
      .map(({ score, i }, rank) => {
        const { x, y } = place(score, i)
        return `<text class="rank" x="${x}" y="${y + 5}">${rank + 1}</text>`
      })
      .join('') +
    '<circle class="question" cx="200" cy="200" r="13"/><text class="rank" x="200" y="205">?</text>'

  get('tv').textContent = threshold.toFixed(2)
  get('verdict').textContent =
    chosen.length === 0
      ? 'No rule is close enough. You get “I don’t know that one.”'
      : `${chosen.length} ${chosen.length === 1 ? 'rule goes' : 'rules go'} to the AI:`
  get('hits').innerHTML = chosen
    .map(({ score, i }) => `<li><b>${score.toFixed(2)}</b> ${data.chunks[i].text}</li>`)
    .join('')
}

get('q').innerHTML = data.questions.map(({ text }, i) => `<option value="${i}">${text}</option>`).join('')
get('q').addEventListener('change', showSearch)
get('th').addEventListener('input', showSearch)
showSearch()

// On a phone each table cell shows its column name.
document.querySelectorAll<HTMLTableCellElement>('.stack td:nth-child(n+2)').forEach((cell) => {
  cell.dataset.label = cell.closest('table')?.rows[0].cells[cell.cellIndex].textContent ?? ''
})
