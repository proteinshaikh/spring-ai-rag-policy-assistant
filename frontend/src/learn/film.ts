import { pageInView, reel } from './reel'
import data from './scores.json'

// The animation at the top of learn.html. Everything is a function of the time in seconds, so
// play, pause and jumping to a step all use the same draw(time).
// Scores, vectors, token ids and chances were measured with nomic-embed-text and qwen3:4b.

type Scene = { id: string; seconds: number; name: string; text: string; word: string; facts: string[]; code: string }

const SCENES = [
  {
    id: 'cut', seconds: 6, name: 'Cut', word: 'chunking', code: 'PolicyLoader.java',
    text: 'The bank’s rules are cut into 43 small pieces, one rule in each.',
    facts: ['7 text files, one rule on each line.', 'The file’s title goes in front of every rule, so a piece makes sense alone.', 'The file name is kept with it as metadata.'],
  },
  {
    id: 'numbers', seconds: 8, name: 'Numbers', word: 'embeddings, or vectors', code: 'EmbeddingModel, from Spring AI',
    text: 'A small AI turns every piece into 768 numbers that stand for its meaning.',
    facts: ['Model: nomic-embed-text, 137 million parameters, 12 layers.', 'Always 768 numbers out, for one word or a full rule. Only the values change.', 'Every vector has length 1, so only its direction matters.'],
  },
  {
    id: 'store', seconds: 7, name: 'Store', word: 'vector store', code: 'RagConfig.java',
    text: 'Each piece is saved together with its numbers. This happens once, when the app starts.',
    facts: ['SimpleVectorStore keeps all 43 rows in memory.', 'A bank would use a database, such as PostgreSQL with pgvector.', 'With millions of rows, an index such as HNSW avoids comparing them all.'],
  },
  {
    id: 'ask', seconds: 6, name: 'Ask', word: 'HTTP request', code: 'PolicyController.java',
    text: 'You ask a question in your own words. The browser sends it to the bank’s software.',
    facts: ['React sends a POST request with JSON.', 'Your earlier questions go along, because the server keeps nothing.', 'Questions over 300 characters are refused.'],
  },
  {
    id: 'sort', seconds: 7, name: 'Sort', word: 'routing, or intent', code: 'IntentMatcher.java',
    text: 'Plain Java decides which road to take. Account questions never go down the AI road.',
    facts: ['The word “fee” marks this as a question about rules.', 'No AI is needed for this decision.', 'Only unclear messages go to Qwen, which picks from a fixed list.'],
  },
  {
    id: 'compare', seconds: 11, name: 'Compare', word: 'cosine similarity', code: 'SimpleVectorStore, from Spring AI',
    text: 'Your question becomes numbers too. Then it is compared with every rule. Similar rules move closer.',
    facts: ['The same model must be used for rules and questions.', 'Multiply the numbers pair by pair and add up all 768 results.', 'The sum is the score. 1 means the same direction.'],
  },
  {
    id: 'find', seconds: 8, name: 'Find', word: 'top K and similarity threshold', code: 'SearchRequest, in PolicyController.java',
    text: 'The 4 closest rules win. The others are ignored.',
    facts: ['Threshold 0.55: a lower score is never used.', 'Top K is 4, so number 5 is dropped, although 0.582 is above the threshold.', 'If nothing passes, you get “I don’t know that one”.'],
  },
  {
    id: 'prompt', seconds: 9, name: 'Prompt', word: 'prompt, or augmented generation', code: 'QuestionAnswerAdvisor, from Spring AI',
    text: 'Our instructions, your question and the 4 rules go onto one page.',
    facts: ['The system message holds our instructions.', 'The user message holds the question and the rules.', 'Together 245 tokens. Qwen can read up to 262,144.'],
  },
  {
    id: 'tokens', seconds: 8, name: 'Tokens', word: 'tokenizer', code: 'inside Ollama',
    text: 'Qwen cannot read letters. The page is cut into tokens, and each token becomes a number.',
    facts: ['Qwen knows 151,936 tokens, each with a fixed id. A dot marks a space.', 'Each id is then swapped for a list of 2,560 numbers.', 'These are not the 768 search numbers. Qwen has its own.'],
  },
  {
    id: 'layers', seconds: 12, name: 'Layers', word: 'transformer and attention', code: 'inside qwen3:4b',
    text: 'The numbers pass through 36 layers. In each layer, every token looks back at the tokens before it.',
    facts: ['Attention: 32 heads decide which earlier tokens matter now.', 'Feed-forward: then each token is worked on alone.', '4 billion parameters, stored in about 4 bits each: 2.5 GB.'],
  },
  {
    id: 'choose', seconds: 10, name: 'Choose', word: 'softmax and constrained decoding', code: 'temperature=0, in application.properties',
    text: 'Every token gets a chance of being next. Then one is picked.',
    facts: ['Qwen wanted to start with “Okay”. The JSON rule allows only {, so “Okay” is blocked.', 'Later, with the bank’s rule on the page, 2 gets 100%.', 'Temperature 0 means: always take the highest.'],
  },
  {
    id: 'write', seconds: 11, name: 'Write', word: 'autoregressive generation', code: 'chatClient, in PolicyController.java',
    text: 'The new token goes back in, and Qwen picks the next one. Again and again, until the end.',
    facts: ['One full pass through all 36 layers for every token.', 'Earlier work is kept in a KV cache, so it is not done again.', '21 tokens with the JSON marks, about 23 milliseconds each on this laptop.'],
  },
  {
    id: 'check', seconds: 11, name: 'Check', word: 'guardrail', code: 'AnswerCheck.java',
    text: 'Bank software looks for every number in the rules. 200 is there, so you see the answer.',
    facts: ['A regular expression collects the numbers from both texts.', 'Every number in the answer must be in the rules or the question.', 'If one is missing, you get the bank’s own text instead.'],
  },
] as const satisfies Scene[]

type Id = (typeof SCENES)[number]['id']
const starts = SCENES.map((_scene, i) => SCENES.slice(0, i).reduce((sum, { seconds }) => sum + seconds, 0))
const END = starts[starts.length - 1] + SCENES[SCENES.length - 1].seconds
const AT = Object.fromEntries(SCENES.map(({ id }, i) => [id, starts[i]])) as Record<Id, number>

const TOKENS = ['The', '·late', '·payment', '·fee', '·is', '·', '2', '0', '0', '·A', 'ED']
const WIDTHS = [58, 68, 122, 60, 46, 32, 34, 34, 34, 46, 48]
const QUESTION = 'What is the late payment fee?'
const QUESTION_TOKENS: [string, number][] = [['What', 3838], ['·is', 374], ['·the', 279], ['·late', 3309], ['·payment', 8160], ['·fee', 11060], ['?', 30]]
const FOUND = [
  { file: 'credit-cards.txt', rule: 'The late payment fee is 200 AED', vector: '0.074 0.013 -0.188 …' },
  { file: 'salary.txt', rule: 'Salary late? Ask your employer', vector: '0.040 -0.015 -0.164…' },
  { file: 'loans.txt', rule: 'Early settlement fee is 1%', vector: '0.071 0.034 -0.193 …' },
  { file: 'services.txt', rule: 'Shop took a payment twice?', vector: '0.057 0.040 -0.217 …' },
]

type Box = { x: number; y: number; w: number; h: number; r: number }
const box = (x: number, y: number, w: number, h: number, r: number): Box => ({ x, y, w, h, r })
const dot = (x: number, y: number, r: number) => box(x - r, y - r, r * 2, r * 2, r)

const TARGET = { x: 555, y: 265 }
const distance = (score: number) => ((0.9 - score) / 0.65) * 250
const scores = data.questions[0].scores
const order = scores.map((_score, i) => i).sort((a, b) => scores[b] - scores[a])
const MODEL = dot(165, 285, 6)
// The page of the prompt: instructions, question, 4 rules, last instruction.
const row = (i: number) => box(196, 72 + i * 60, 408, 48, 12)

// Where each chunk is at each stage: a line in the document, a card, a dot, a dot at its real distance.
const chunks = scores.map((score, i) => {
  const angle = (i / scores.length) * 2 * Math.PI - Math.PI / 2
  const spread = 205 * Math.sqrt((i + 0.5) / scores.length)
  return {
    rank: order.indexOf(i),
    line: box(70, 98 + i * 9, 150 + ((i * 37) % 60), 5, 2),
    card: box(385 + (i % 7) * 55, 70 + Math.floor(i / 7) * 46, 47, 36, 7),
    loose: dot(TARGET.x + spread * Math.cos(i * 2.4), TARGET.y + spread * Math.sin(i * 2.4), 9),
    real: dot(TARGET.x + distance(score) * Math.cos(angle), TARGET.y + distance(score) * Math.sin(angle), 9),
  }
})

const clamp = (value: number) => Math.max(0, Math.min(1, value))
const ease = (value: number) => value * value * (3 - 2 * value)
/** 0 before the start, 1 after the end, smooth between. */
const move = (time: number, start: number, seconds: number) => ease(clamp((time - start) / seconds))
/** Visible between two moments, with a short fade. */
const during = (time: number, from: number, to: number) => Math.min(move(time, from, 0.5), 1 - move(time, to, 0.4))
const mix = (a: number, b: number, k: number) => a + (b - a) * k
const between = (a: Box, b: Box, k: number) =>
  box(mix(a.x, b.x, k), mix(a.y, b.y, k), mix(a.w, b.w, k), mix(a.h, b.h, k), mix(a.r, b.r, k))

const get = <T extends Element = HTMLElement>(id: string) => document.getElementById(id) as unknown as T
const text = (x: number, y: number, content: string, style = '', more = '') =>
  `<text x="${x}" y="${y}" class="${style}" ${more}>${content}</text>`
const rect = ({ x, y, w, h, r }: Box, style: string, more = '') =>
  `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" class="${style}" ${more}/>`
/** A rectangle with text in its middle. */
const label = (b: Box, style: string, content: string, textStyle = '') =>
  rect(b, style) + text(b.x + b.w / 2, b.y + b.h / 2 + 7, content, `mid ${textStyle}`)
const group = (id: string, content: string) => `<g id="${id}">${content}</g>`
const arrow = (d: string) => `<path d="${d}" class="arrow" marker-end="url(#f-head)"/>`

const LAYERS = 36
const layerBox = (i: number) => box(610, 446 - i * 11, 130, 8, 3)
const PAGE_TOKENS = ['late', 'payment', 'fee', 'is', '200', 'AED']
const SO_FAR = ['The', 'late', 'payment', 'fee', 'is']
// How thick each arrow is. Ollama does not show the real attention, so this is only a picture.
const LOOKS = [2, 4, 5, 2, 10, 3]

const cells = (column: number) =>
  Array.from({ length: 9 }, (_cell, i) => {
    const shade = 0.15 + (((column + 2) * (i + 3) * 37) % 80) / 100
    return `<rect x="${46 + column * 104}" y="${318 + i * 17}" width="84" height="14" rx="3" class="f-ai-solid" opacity="${shade.toFixed(2)}"/>`
  }).join('')

const chance = (x: number, y: number, name: string, value: number, style: string, note = `${value}%`) =>
  text(x, y + 20, name, 'mono') + rect(box(x + 78, y, Math.max(3, value * 1.7), 28, 5), style) + text(x + 88 + value * 1.7, y + 21, note, 'small')

const stage = get<SVGSVGElement>('film')
stage.innerHTML = `
  <defs><marker id="f-head" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto"><path d="M0 0 10 5 0 10z"/></marker></defs>

  ${group('f-doc', rect(box(50, 50, 240, 450, 14), 'page') + text(70, 84, '7 policy files', 'strong'))}
  ${group('f-count', text(575, 425, '43 chunks', 'mid strong') + label(box(330, 442, 450, 58, 12), 'f-rule', 'Credit card policy. The late payment…', 'small'))}
  <circle id="f-zone" cx="${TARGET.x}" cy="${TARGET.y}"/>
  ${group('f-sheet', rect(box(178, 14, 444, 492, 18), 'page') + text(400, 50, 'The prompt: 245 tokens', 'mid strong') + rect(row(0), 'f-soft') + rect(row(6), 'f-soft'))}
  <g id="f-chunks">${chunks.map((_chunk, i) => `<rect id="f-c${i}"/>`).join('')}</g>
  <rect id="f-question" class="f-you"/>
  <text id="f-asked">${QUESTION}</text>
  ${group('f-rows', [
    'Answer only from the context…', QUESTION, ...FOUND.map(({ rule }) => rule), 'Not there? Say you can’t answer.',
  ].map((line, i) => text(214, row(i).y + 32, line)).join(''))}
  ${group('f-roles', text(166, 102, 'system', 'mono end') + text(166, 162, 'user', 'mono end') + '<path d="M170 150V470" class="arrow"/>')}

  ${group('f-embed', rect(box(45, 205, 240, 160, 22), 'f-ai') + text(165, 255, 'nomic-embed-text', 'mid strong') + text(165, 290, '12 layers', 'mid') + text(165, 325, '137M parameters', 'mid small'))}
  ${group('f-numbers', text(165, 400, '[0.036, 0.026, -0.171, …]', 'mid mono') + text(165, 432, '768 numbers', 'mid'))}

  ${group('f-table', rect(box(30, 40, 740, 430, 18), 'page') + ['metadata', 'text', 'vector'].map((name, i) => text([56, 246, 545][i], 82, name, 'strong')).join('') +
    FOUND.map(({ file, rule, vector }, i) => `<g id="f-r${i}">${rect(box(44, 100 + i * 74, 712, 62, 10), 'f-rule') + text(56, 138 + i * 74, file, 'mono') + text(246, 138 + i * 74, rule, 'small') + text(545, 138 + i * 74, vector, 'mono')}</g>`).join('') +
    text(400, 438, '+ 39 more rows', 'mid'))}

  ${group('f-send', rect(box(30, 60, 430, 380, 22), 'page') + text(52, 100, 'Browser, React', 'strong') + rect(box(52, 125, 386, 62, 18), 'f-you') + '<text id="f-typed" x="72" y="164"></text>' +
    group('f-json', text(52, 245, 'POST /ask', 'mono strong') + text(52, 282, '{', 'mono') + text(74, 312, '"text": "What is the late', 'mono') + text(74, 342, '         payment fee?",', 'mono') + text(74, 372, '"previous": []', 'mono') + text(52, 402, '}', 'mono')) +
    rect(box(580, 170, 190, 150, 22), 'f-soft') + text(675, 236, 'Bank software', 'mid strong') + text(675, 270, 'Java, Spring Boot', 'mid small') + arrow('M466 245H570'))}
  <circle id="f-packet" r="12" class="f-you-solid"/>

  ${group('f-roads', label(box(270, 130, 260, 66, 16), 'f-soft', 'IntentMatcher', 'strong') + arrow('M400 88V122') + arrow('M330 200 210 268') + arrow('M470 200 590 268') +
    group('f-road-a', rect(box(50, 276, 310, 170, 18), 'f-soft') + text(205, 316, 'About my account?', 'mid strong') + text(205, 354, 'BankingDesk.java', 'mid mono') + text(205, 388, 'Reads the account', 'mid small') + text(205, 418, 'No AI', 'mid small')) +
    group('f-road-b', rect(box(440, 276, 310, 170, 18), 'f-rule') + text(595, 316, 'About a rule?', 'mid strong') + text(595, 354, 'Search, then Qwen', 'mid') + text(595, 388, 'No account data', 'mid small') + text(595, 418, 'This one', 'mid strong')))}

  ${group('f-math', text(28, 210, 'question', 'small') + text(28, 262, 'best rule', 'small') +
    ['0.055', '0.043', '-0.158', '…'].map((n, i) => text(28 + i * 66, 234, n, 'mono blue')).join('') +
    ['0.074', '0.013', '-0.188', '…'].map((n, i) => text(28 + i * 66, 286, n, 'mono amber')).join('') +
    group('f-times', text(28, 326, 'multiply each pair', 'small') + ['0.004', '0.001', '0.030', '…'].map((n, i) => text(28 + i * 66, 350, n, 'mono')).join('')) +
    group('f-sum', text(28, 398, 'add up all 768', 'small') + text(28, 440, '= 0.755', 'huge')))}
  <circle id="f-ask" r="13" class="f-you-solid"/>
  <g id="f-ranks">${order.slice(0, 4).map((i, rank) => text(chunks[i].real.x + 9, chunks[i].real.y + 16, String(rank + 1), 'rank')).join('')}</g>
  ${group('f-list', text(28, 170, 'Best scores', 'strong') + [...FOUND.map(({ file }) => file), 'credit-cards.txt'].map((file, i) => {
    const score = scores[order[i]]
    return `<g id="f-s${i}">${text(28, 212 + i * 56, `${i + 1}  ${score.toFixed(3)}  ${file}`, 'mono') + rect(box(28, 222 + i * 56, score * 280, 12, 4), i < 4 ? 'f-rule-solid' : 'lost')}</g>`
  }).join('') + text(28, 486, '5 is dropped: top K is 4', 'small'))}

  ${group('f-tokens', text(46, 60, 'Your question, as Qwen gets it', 'strong') + text(46, 306, '2,560 numbers for each token', 'small') +
    QUESTION_TOKENS.map(([token, id], i) => `<g id="f-q${i}">${label(box(46 + i * 104, 84, 84, 50, 10), 'f-you', token, 'tile')}</g><g id="f-i${i}">${arrow(`M${88 + i * 104} 140V170`) + label(box(46 + i * 104, 178, 84, 50, 10), 'page', String(id), 'mono')}</g><g id="f-v${i}">${arrow(`M${88 + i * 104} 234V276`) + cells(i)}</g>`).join(''))}

  ${group('f-layers', text(40, 50, 'On the page', 'small') + PAGE_TOKENS.map((token, i) => label(box(40 + i * 88, 62, 80, 48, 10), 'f-rule', token, 'tile')).join('') +
    `<g id="f-looks">${LOOKS.map((width, i) => `<path d="M456 224C456 165 ${80 + i * 88} 175 ${80 + i * 88} 114" class="look" stroke-width="${width}"/>`).join('')}</g>` +
    text(40, 216, 'Written so far', 'small') + SO_FAR.map((token, i) => label(box(40 + i * 94, 228, 86, 48, 10), 'f-ai', token, 'tile')).join('') + label(box(516, 228, 54, 48, 10), 'page', '?', 'strong') +
    group('f-attention', rect(box(40, 312, 252, 116, 16), 'f-ai') + text(166, 352, 'Attention', 'mid strong') + text(166, 382, 'look back at the', 'mid small') + text(166, 406, 'tokens that matter', 'mid small')) +
    group('f-feed', rect(box(318, 312, 252, 116, 16), 'f-ai') + text(444, 352, 'Feed-forward', 'mid strong') + text(444, 382, 'work on each', 'mid small') + text(444, 406, 'token alone', 'mid small')) +
    text(40, 480, 'Simplified. The real arrow sizes are not visible to us.', 'small') +
    Array.from({ length: LAYERS }, (_layer, i) => rect(layerBox(i), '', `id="f-l${i}"`)).join('') + '<text id="f-layer" x="675" y="490" class="mid strong"></text>')}

  ${group('f-choose', rect(box(24, 40, 366, 430, 18), 'page') + text(44, 82, 'The first token', 'strong') +
    chance(44, 110, 'Okay', 68, 'lost') + chance(44, 156, 'Hmm', 28, 'lost') + chance(44, 202, 'I', 2, 'lost') +
    group('f-mask', '<path d="M40 124H300M40 170H232M40 216H188" class="strike"/>' + text(44, 290, 'JSON rule: the answer must', 'small') + text(44, 316, 'look like {"answer": "…"}', 'small') + label(box(44, 344, 326, 62, 12), 'f-soft', 'Only { is allowed', 'strong') + text(44, 440, '→ {', 'huge')) +
    group('f-later', rect(box(410, 40, 366, 430, 18), 'page') + text(430, 82, 'After “… fee is ”', 'strong') + chance(430, 110, '2', 100, 'f-ai-solid') + chance(430, 156, '1', 0, 'f-ai-solid') + chance(430, 202, '3', 0, 'f-ai-solid') +
      text(430, 290, '200 is on the page, so', 'small') + text(430, 316, 'there is nothing to guess', 'small') + text(430, 440, '→ 2', 'huge')))}

  ${group('f-qwen', rect(box(270, 50, 260, 160, 26), 'f-ai') + text(400, 118, 'Qwen', 'mid huge') + text(400, 156, '36 layers', 'mid') + text(400, 188, '+ KV cache', 'mid small'))}
  ${group('f-loop', arrow('M130 350V130H258') + text(40, 100, 'goes back in', 'small'))}
  ${group('f-next', text(560, 104, 'Next token') + rect(box(560, 122, 10, 26, 6), 'f-ai-solid', 'id="f-bar"') + '<text id="f-guess" x="560" y="192" class="huge"></text>')}
  ${group('f-rule', label(box(130, 30, 540, 62, 14), 'f-rule', 'Rule 1: The late payment fee is 200 AED.'))}
  <g>${TOKENS.map((token, i) => `<g id="f-t${i}"><rect width="${WIDTHS[i]}" height="50" rx="10"/><text x="${WIDTHS[i] / 2}" y="33" class="mid tile">${token}</text></g>`).join('')}</g>
  <rect id="f-scan" y="112" width="8" height="106" rx="4" class="f-soft-solid"/>
  ${group('f-sets', text(60, 270, 'Numbers in the answer', 'small') + label(box(60, 284, 80, 50, 10), 'f-ai', '200', 'mono strong') +
    text(330, 270, 'Numbers in the 4 rules', 'small') + ['5', '200', '1', '10000', '30', '10'].map((n, i) => label(box([330, 390, 470, 530, 620, 680][i], 284, [50, 70, 50, 80, 50, 50][i], 50, 10), i === 1 ? 'f-ok' : 'f-rule', n, 'mono strong')).join('') + arrow('M146 309H320'))}
  ${group('f-done', text(400, 400, '✓ Every number is known', 'mid huge good') + text(400, 450, '{"answer": "The late payment fee is 200 AED."}', 'mid mono'))}`

// On a phone the whole picture is too small to read, so a camera follows the action.
// Each shot: seconds into the step, then x, y and width of the part to show.
const SHOTS: Record<Id, [number, number, number, number][]> = {
  cut: [[0, 20, 40, 500], [2.6, 300, 70, 495]],
  numbers: [[0, 15, 130, 420], [4.6, 335, 50, 440]],
  store: [[0, 34, 40, 520], [4, 238, 40, 530]],
  ask: [[0, 20, 50, 450], [3.3, 370, 70, 415]],
  sort: [[0, 190, 5, 420], [1.4, 15, 110, 390], [3.4, 400, 110, 390]],
  compare: [[0, 5, 30, 410], [4.4, 5, 110, 400], [6.6, 295, 40, 520]],
  find: [[0, 295, 40, 520], [4, 10, 145, 400]],
  prompt: [[0, 95, 0, 590]],
  tokens: [[0, 30, 35, 490], [5.4, 285, 35, 490]],
  layers: [[0, 25, 20, 560], [7, 300, 90, 460]],
  choose: [[0, 12, 40, 390], [2, 12, 130, 390], [5.2, 398, 40, 390], [7.4, 385, 92, 420]],
  write: [[0, 255, 30, 510], [3.6, 30, 30, 520], [7.4, 255, 30, 510]],
  check: [[0, 75, 10, 580], [4.2, 50, 120, 450], [5.4, 300, 120, 450], [6.6, 150, 60, 500]],
}

function camera(time: number, scene: number) {
  const shots = SHOTS[SCENES[scene].id]
  let [, x, y, width] = shots[0]
  for (const [at, ...to] of shots.slice(1)) {
    const k = move(time, starts[scene] + at, 0.9)
    x = mix(x, to[0], k)
    y = mix(y, to[1], k)
    width = mix(width, to[2], k)
  }
  return [x, y, width, width * 0.87].map((value) => value.toFixed(1)).join(' ')
}

const show = (id: string, opacity: number) => get(id).setAttribute('opacity', opacity.toFixed(3))
function put(id: string, { x, y, w, h, r }: Box) {
  const element = get(id)
  for (const [name, value] of Object.entries({ x, y, width: w, height: h, rx: r })) {
    element.setAttribute(name, value.toFixed(1))
  }
}

function drawChunk(i: number, time: number) {
  const { rank, line, card, loose, real } = chunks[i]
  const chosen = rank < 4
  const into = AT.numbers + 0.4 + i * 0.12
  const toRule = AT.prompt + 1.6 + rank * 0.35
  let now = between(line, card, move(time, 0.8 + i * 0.06, 0.9))
  if (time > into) now = between(card, MODEL, move(time, into, 0.7))
  if (time > into + 0.7) now = between(MODEL, loose, move(time, into + 0.7, 0.8))
  if (time > AT.compare) now = between(loose, real, move(time, AT.compare + 7, 1.8))
  if (chosen && time > AT.find) {
    const big = dot(real.x + 9, real.y + 9, 17)
    now = between(real, big, move(time, AT.find + 1.6 + rank * 0.4, 0.4))
    if (time > toRule) now = between(big, row(rank + 2), move(time, toRule, 1))
  }
  put(`f-c${i}`, now)
  const lost = !chosen && time > AT.find + 1.2
  get(`f-c${i}`).setAttribute('class', lost ? 'lost' : time > into + 0.7 && time < toRule ? 'f-rule-solid' : 'f-rule')
  // The dots rest while the table, the request and the two roads are on screen.
  const resting = during(time, AT.store - 0.4, AT.compare)
  show(`f-c${i}`, Math.min(1 - resting, 1 - move(time, chosen ? AT.tokens : AT.prompt, 0.5)))
}

const lineStart = (800 - WIDTHS.reduce((sum, w) => sum + w + 6, -6)) / 2
const tokenX = WIDTHS.map((_w, i) => lineStart + WIDTHS.slice(0, i).reduce((sum, w) => sum + w + 6, 0))
const PACE = 0.85

function draw(time: number) {
  const on = (id: string, from: number, to: number) => show(id, during(time, from, to))

  on('f-doc', -1, AT.numbers - 0.4)
  on('f-count', AT.cut + 3.9, AT.numbers - 0.2)
  chunks.forEach((_chunk, i) => drawChunk(i, time))
  on('f-embed', AT.numbers, AT.store - 0.4)
  on('f-numbers', AT.numbers + 1.2, AT.store - 0.4)

  on('f-table', AT.store, AT.ask - 0.4)
  FOUND.forEach((_rule, i) => show(`f-r${i}`, move(time, AT.store + 0.7 + i * 0.7, 0.6)))

  on('f-send', AT.ask, AT.sort - 0.4)
  get('f-typed').textContent = QUESTION.slice(0, Math.round(clamp((time - AT.ask - 0.5) / 1.7) * QUESTION.length))
  show('f-json', move(time, AT.ask + 2.5, 0.5))
  get('f-packet').setAttribute('cx', String(mix(466, 580, move(time, AT.ask + 3.6, 1.2))))
  get('f-packet').setAttribute('cy', '245')
  on('f-packet', AT.ask + 3.4, AT.ask + 4.7)

  on('f-roads', AT.sort, AT.compare - 0.4)
  const decided = move(time, AT.sort + 3, 0.8)
  show('f-road-a', 1 - 0.7 * decided)

  // The question: above the roads, next to the search, then a line of the prompt.
  const above = box(209, 22, 382, 62, 18)
  const beside = box(16, 40, 382, 62, 18)
  const toRow = move(time, AT.prompt + 0.8, 1)
  const question = between(between(above, beside, move(time, AT.compare - 0.4, 0.8)), row(1), toRow)
  put('f-question', question)
  on('f-question', AT.sort, AT.tokens - 0.4)
  get('f-asked').setAttribute('x', String(question.x + 20))
  get('f-asked').setAttribute('y', String(question.y + question.h / 2 + 8))
  on('f-asked', AT.sort, AT.prompt + 0.5)

  on('f-math', AT.compare + 0.6, AT.find - 0.4)
  show('f-times', move(time, AT.compare + 3, 0.6))
  show('f-sum', move(time, AT.compare + 5, 0.6))
  const ask = move(time, AT.compare + 0.8, 1.2)
  get('f-ask').setAttribute('cx', String(mix(200, TARGET.x, ask)))
  get('f-ask').setAttribute('cy', String(mix(90, TARGET.y, ask)))
  on('f-ask', AT.compare + 0.6, AT.prompt)

  get('f-zone').setAttribute('r', String(distance(0.55) * move(time, AT.find + 0.3, 1)))
  on('f-zone', AT.find + 0.2, AT.prompt)
  on('f-ranks', AT.find + 3.4, AT.prompt)
  on('f-list', AT.find, AT.prompt - 0.4)
  for (let i = 0; i < 5; i++) show(`f-s${i}`, move(time, AT.find + 1.4 + i * 0.4, 0.4))

  on('f-sheet', AT.prompt + 0.2, AT.tokens - 0.4)
  on('f-rows', AT.prompt + 3.8, AT.tokens - 0.4)
  on('f-roles', AT.prompt + 4.4, AT.tokens - 0.4)

  on('f-tokens', AT.tokens, AT.layers - 0.4)
  QUESTION_TOKENS.forEach((_token, i) => {
    show(`f-q${i}`, move(time, AT.tokens + 0.4 + i * 0.12, 0.4))
    show(`f-i${i}`, move(time, AT.tokens + 2.2 + i * 0.15, 0.4))
    show(`f-v${i}`, move(time, AT.tokens + 4.4 + i * 0.15, 0.4))
  })

  on('f-layers', AT.layers, AT.choose - 0.4)
  const passed = clamp((time - AT.layers - 1) / 9.5) * LAYERS
  const layer = Math.min(LAYERS, Math.floor(passed) + 1)
  for (let i = 0; i < LAYERS; i++) get(`f-l${i}`).setAttribute('class', i < passed ? 'f-ai-solid' : 'f-ai')
  get('f-layer').textContent = `Layer ${layer} of ${LAYERS}`
  // The two halves of a layer take turns. One turn lasts a few layers, or it would flicker.
  const attending = passed >= LAYERS || Math.floor(passed / 4) % 2 === 0
  show('f-attention', attending ? 1 : 0.4)
  show('f-looks', attending ? 1 : 0.25)
  show('f-feed', attending && passed < LAYERS ? 0.4 : 1)

  on('f-choose', AT.choose, AT.write - 0.4)
  show('f-mask', move(time, AT.choose + 2.2, 0.6))
  show('f-later', move(time, AT.choose + 5.4, 0.6))

  // Tokens drop out of Qwen one by one, then move up to be checked.
  on('f-qwen', AT.write, AT.check - 0.4)
  on('f-loop', AT.write + 1.4, AT.check - 0.4)
  on('f-next', AT.write + 0.3, AT.check - 0.4)
  const since = (time - AT.write - 0.4) / PACE
  const writing = Math.min(TOKENS.length - 1, Math.max(0, Math.floor(since)))
  get('f-guess').textContent = TOKENS[writing]
  get('f-bar').setAttribute('width', String(190 * clamp((since - writing) / 0.6)))
  const up = move(time, AT.check + 0.2, 1)
  const scan = move(time, AT.check + 1.8, 2.2)
  const scanX = mix(lineStart - 14, 800 - lineStart + 6, scan)
  TOKENS.forEach((_token, i) => {
    const out = move(time, AT.write + 0.4 + (i + 0.6) * PACE, 0.45)
    const left = mix(400 - WIDTHS[i] / 2, tokenX[i], out)
    get(`f-t${i}`).setAttribute('transform', `translate(${left} ${mix(mix(180, 370, out), 140, up)})`)
    show(`f-t${i}`, clamp(out * 3))
    get(`f-t${i}`).setAttribute('class', i >= 6 && i <= 8 && scanX > tokenX[i] ? 'ok' : 'token')
  })
  show('f-rule', move(time, AT.check + 0.6, 0.6))
  get('f-scan').setAttribute('x', String(scanX))
  on('f-scan', AT.check + 1.5, AT.check + 4)
  show('f-sets', move(time, AT.check + 4.4, 0.6))
  show('f-done', move(time, AT.check + 6.6, 0.6))

  const scene = starts.findLastIndex((start) => time >= start)
  if (scene !== shownScene) showScene(scene)
  stage.setAttribute('viewBox', reel.matches ? camera(time, scene) : '0 0 800 520')
  buttons[scene].style.setProperty('--done', String(clamp((time - starts[scene]) / (sceneEnd(scene) - starts[scene]))))
  get('film-line').style.width = `${(time / END) * 100}%`
}

let shownScene = -1
let time = 0
let last = 0
let held = 0
let moving = false
const HOLD = 1.8
// Just before the picture fades into the next step.
const sceneEnd = (scene: number) => (starts[scene + 1] ?? END) - 0.6
let playing = false
const buttons = SCENES.map(({ name }, i) => {
  const item = document.createElement('li')
  item.innerHTML = `<button type="button">${name}</button>`
  get('film-steps').append(item)
  const button = item.querySelector('button')!
  button.addEventListener('click', () => (reel.matches ? pages[i].scrollIntoView() : start(i)))
  return button
})
// The text of each step, as one page of the reel.
get('reel').innerHTML = SCENES.map(
  ({ name, text: sentence, word, facts, code }, i) => `<article><div class="caption">
    <h2>${i + 1}. ${name}</h2><p>${sentence}</p>
    <details><summary>What really happens</summary><ul>${facts.map((fact) => `<li>${fact}</li>`).join('')}</ul>
    <p class="word">Technical name: <b>${word}</b><br />Code: <code>${code}</code></p></details>
    ${i === 0 ? '<p class="swipe">Swipe up ↑</p>' : ''}</div></article>`,
).join('')
const pages = [...get('reel').children] as HTMLElement[]
const still = matchMedia('(prefers-reduced-motion: reduce)')

function showScene(scene: number) {
  shownScene = scene
  const { name, text: sentence, word, facts, code } = SCENES[scene]
  get('film-title').textContent = `${scene + 1}. ${name}`
  get('film-text').textContent = sentence
  get('film-word').textContent = word
  get('film-facts').innerHTML = facts.map((fact) => `<li>${fact}</li>`).join('')
  get('film-code').textContent = code
  buttons.forEach((button, i) => button.toggleAttribute('aria-current', i === scene))
}

function start(scene: number) {
  // Without motion, show the finished picture of the step.
  if (still.matches) jump(sceneEnd(scene))
  else {
    jump(starts[scene])
    play()
  }
}

function jump(to: number) {
  time = to
  held = 0
  draw(time)
}

function frame(now: number) {
  if (!playing) return
  // The first frame can be a little older than play(), and a hidden tab sends no frames.
  const passed = clamp((now - last) / 1000 / 0.1) * 0.1
  last = now
  if (moving) {
    requestAnimationFrame(frame)
    return
  }
  if (reel.matches) {
    // A reel repeats its step until the next swipe, after a moment to look at the result.
    const end = sceneEnd(shownScene)
    if (time + passed < end) time += passed
    else {
      time = end
      held += passed
      if (held > HOLD) jump(starts[shownScene])
    }
  } else time = Math.min(END, time + passed)
  draw(time)
  if (time >= END) pause()
  else requestAnimationFrame(frame)
}

function play() {
  if (time >= END) time = 0
  get('film-play').textContent = 'Pause'
  if (playing) return
  playing = true
  last = performance.now()
  requestAnimationFrame(frame)
}

function pause() {
  playing = false
  get('film-play').textContent = time >= END ? 'Play again' : 'Play'
}

const toggle = () => (playing ? pause() : play())
get('film-play').addEventListener('click', toggle)
stage.addEventListener('click', () => reel.matches && toggle())

// In the reel the swipe chooses the step. The page after the last step is the details.
const all = [...pages, get('details')]
let page = 0
function swiped() {
  if (!reel.matches) return
  const now = pageInView(document.body, all)
  if (now === page) return
  page = now
  if (page < pages.length) start(page)
  else pause()
}
// The picture waits during a swipe. Each new frame would make the browser snap back to the old step.
let settle = 0
function moved() {
  moving = reel.matches
  clearTimeout(settle)
}
function rested() {
  moved()
  settle = window.setTimeout(() => {
    moving = false
    swiped()
  }, 120)
}
document.body.addEventListener('touchstart', moved, { passive: true })
document.body.addEventListener('touchend', rested)
document.body.addEventListener('touchcancel', rested)
document.body.addEventListener('scroll', rested)
reel.addEventListener('change', () => {
  page = shownScene
  if (reel.matches) pages[page].scrollIntoView()
  draw(time)
})
addEventListener('present', pause)
draw(0)
if (!still.matches && !location.hash) play()
