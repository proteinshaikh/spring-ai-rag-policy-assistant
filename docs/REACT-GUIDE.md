# The React frontend, explained for a Java developer

You know how to read a Spring Boot API: main class, controller, service, repository.
This guide shows how to read the React code in `frontend/` in the same way.

**How to use it:** open the code next to this page. Read parts 1 to 5 in order, once. Later, use
the [cheat sheet](#9-cheat-sheet) and the [practice tasks](#8-practice).

1. [The one big difference](#1-the-one-big-difference)
2. [The map: which file is what](#2-the-map-which-file-is-what)
3. [Follow one question through the code](#3-follow-one-question-through-the-code)
4. [The five ideas you need](#4-the-five-ideas-you-need)
5. [App.tsx, piece by piece](#5-apptsx-piece-by-piece)
6. [How React and Spring Boot run together](#6-how-react-and-spring-boot-run-together)
7. [Mistakes Java developers make](#7-mistakes-java-developers-make)
8. [Practice](#8-practice)
9. [Cheat sheet](#9-cheat-sheet)
10. [Explain it to someone else](#10-explain-it-to-someone-else)

---

## 1. The one big difference

A Spring request runs **once**, from top to bottom: controller, service, repository, response, done.

A React page stays **alive**. It remembers some data, called **state**. When the state changes,
React calls your function again and updates the screen.

```mermaid
flowchart LR
  S[State<br>the data] --> F[Component<br>a function]
  F --> U[Screen]
  U -->|user clicks| E[Event handler]
  E -->|changes the state| S
```

Remember this one line:

> **The screen is the result of a function: `screen = component(state)`.**

You never write "find this label and change its text". You change the data, and React changes the
screen. Going through this circle once is called a **render**.

---

## 2. The map: which file is what

| In Spring Boot | In this project | What it does |
|---|---|---|
| `pom.xml` | [`package.json`](../frontend/package.json) | Libraries and commands |
| Maven | npm and Vite | npm gets libraries, Vite runs and builds the app |
| `main()` class | [`main.tsx`](../frontend/src/main.tsx) | Starts React |
| Controller that directs the work | [`App.tsx`](../frontend/src/App.tsx) | Holds the chat and decides what is shown |
| Feign client or `RestClient` | [`api.ts`](../frontend/src/api.ts) | The only file that calls the server with `fetch` |
| DTOs and records | [`types.ts`](../frontend/src/types.ts) | The shape of the JSON |
| Small service class | [`voice.ts`](../frontend/src/voice.ts), [`theme.ts`](../frontend/src/theme.ts) | Microphone, colours |
| Util class | [`format.ts`](../frontend/src/format.ts) | Formats money and dates |
| Thymeleaf fragments | [`components/`](../frontend/src/components) | Small pieces of the screen |

There is **no repository**. The browser has no database here. The chat lives in memory, so a
refresh clears it. The saved colour theme is the only thing that survives.

`.ts` is TypeScript. `.tsx` is TypeScript that also contains HTML-like tags. Those tags are called
**JSX**.

### Components are a tree

Java classes call each other. Components **contain** each other:

```mermaid
flowchart TD
  main[main.tsx] --> App
  App -->|no questions yet| Start[Comparison, ThemePicker, Topics]
  App -->|chat started| EV[ExchangeView<br>one for each question]
  App -->|always| Composer[Composer<br>text box and microphone]
  EV --> RC[ReplyCard<br>chooses a panel]
  RC --> Loan[LoanCard]
  RC --> St[StatementCard, StatementForm]
  RC --> Rows
  RC --> RB[RequestButton]
  Loan --> RB
  St --> Rows
```

### Not everything is React

The learning page (`learn.html` and `src/learn/`) uses plain TypeScript, without React. Skip it
while you learn React.

---

## 3. Follow one question through the code

This is the best way to learn the code. The customer types **"Show my balance"** and presses Ask.

```mermaid
sequenceDiagram
  participant C as Composer
  participant A as App
  participant P as api.ts
  participant J as PolicyController (Java)
  C->>A: onAsk("Show my balance")
  A->>A: addWaiting: show "One moment"
  A->>P: askAction calls askAssistant
  P->>J: POST /ask
  J-->>P: JSON with answer and card
  P-->>A: Answer
  A->>A: new chat, so render again
  A->>A: ExchangeView, then ReplyCard, shows the balance
```

Open each file at each step:

| Step | File | Look for | What happens |
|---|---|---|---|
| 1 | `main.tsx` | `createRoot` | React starts and draws `<App />` inside `<div id="root">` in `index.html` |
| 2 | `Composer.tsx` | `submit` | The form gives us the text. It calls `onAsk(question)` |
| 3 | `App.tsx` | `function ask` | Creates an id and starts the work |
| 4 | `App.tsx` | `addWaiting` | The question appears at once, with "One moment" |
| 5 | `App.tsx` | `askAction` | Calls the server and builds the new chat |
| 6 | `api.ts` | `askAssistant` | `fetch('/ask')`, then JSON becomes an `Answer` |
| 7 | `PolicyController.java` | `ask` | You know this part |
| 8 | `ExchangeView.tsx` | `status === 'answered'` | Shows the answer text |
| 9 | `ReplyCard.tsx` | `case 'balance'` | Shows the accounts |

**How does `Composer` know what to do with the question?** It does not. `App` gives it a function
called `onAsk`, and `Composer` only calls it. In Java you would pass a `Consumer<String>`.

> **Data goes down as props. Events come back up as function calls.**

This rule explains almost every file in the project.

---

## 4. The five ideas you need

### Idea 1: a component is a function that returns a piece of screen

From [`Rows.tsx`](../frontend/src/components/Rows.tsx):

```tsx
export function Rows({ rows }: { rows: { label: string; value: string }[] }) {
  return (
    <dl className="rows">
      {rows.map(({ label, value }) => (
        <div key={label}>
          <dt>{label}</dt>
          <dd>{value}</dd>
        </div>
      ))}
    </dl>
  )
}
```

- `{ rows }` takes one field out of the parameter object. The part after `:` is its type.
- Inside the tags, `{ }` means "here comes TypeScript".
- `rows.map(...)` is like `rows.stream().map(...).toList()`. It makes one block for each row.
- `key` is like an `@Id`. It tells React which item is which when the list changes.
- `className` is the HTML `class`. The word `class` is already taken in JavaScript.

There is no `if` inside the tags, so you will see these two forms:

```tsx
{isPending && <p>Wait</p>}          // if
{isStart ? <Hero /> : <Chat />}     // if / else
```

### Idea 2: props are the parameters

```tsx
<RequestButton label="Apply for this loan" request="LOAN" />
```

This is close to `requestButton("Apply for this loan", LOAN)`. Props are **read-only**. A component
never changes its own props, just as you do not change a Java record.

### Idea 3: state is what a component remembers

The clearest example is [`LoanCard.tsx`](../frontend/src/components/LoanCard.tsx):

```tsx
const [amount, setAmount] = useState(card.amount)
const [months, setMonths] = useState(card.months)
const payment = monthlyPayment(amount, months, card.yearlyRate)
```

- `useState` returns two things: the value now, and a function to change it.
- `card.amount` is only the **first** value. Later renders ignore it.
- `payment` is **not** state. It can be calculated, so it is calculated on every render.

Move the slider and this happens: `onChange` → `setAmount(60000)` → React calls `LoanCard` again →
a new `payment` → the screen changes.

**Why not a normal variable?** Local variables are gone when the function ends, as in Java.
`useState` keeps the value outside the function, and tells React to render again.

### Idea 4: hooks connect a function to React

Every function that starts with `use` is a hook. This project uses six:

| Hook | In one sentence | Where |
|---|---|---|
| `useState` | Remember a value, and render again when it changes | `LoanCard`, `ThemePicker`, `Comparison` |
| `useRef` | Hold a real page element or a value, **without** a new render | `App`, `Comparison`, `voice.ts` |
| `useEffect` | Do something outside React after the screen is updated | Scroll down in `App` |
| `useActionState` | Run an async function, keep its result, and tell me if it is still running | `App`, `RequestButton` |
| `useOptimistic` | Show a temporary value until the real one arrives | `App` |
| `useEffectEvent` | A function for an effect that always sees the newest values | `App` |

**The rule:** call hooks at the top of a component, never inside an `if` or a loop. React
recognises them by their order. The lint check reports a mistake as an error.

You can also write your own. `useVoice` in [`voice.ts`](../frontend/src/voice.ts) hides all the
microphone code and returns only `{ listening, heard, problem, toggle }`. It is like a small service
class. One difference from a Spring bean: each component that calls it gets its **own** state.

### Idea 5: types describe the JSON

Compare [`Card.java`](../src/main/java/com/zeeshan/policy/Card.java) with
[`types.ts`](../frontend/src/types.ts):

```java
sealed interface Card {
    record StatementForm(LocalDate earliest, LocalDate latest) implements Card {}
}
```

```ts
export type Card =
  | { type: 'balance'; /* … */ }
  | { type: 'statementForm'; earliest: string; latest: string }
```

`|` means "or". So a `Card` is one of these shapes, like a sealed interface. Jackson writes the
`type` field, and `ReplyCard.tsx` uses it in a `switch`. Inside `case 'loan'`, TypeScript knows that
only the loan fields exist.

Three differences from Java:

- **Types disappear when the code is built.** Nothing checks the JSON at run time. If Java renames a
  field, TypeScript does not notice. You must change both files.
- **A missing `case` is not an error here.** Java complains about a sealed `switch` that is not
  complete. This `switch` would silently show nothing.
- **Shape matters, not name.** Any object with the right fields fits the type. There is no
  `implements`.

---

## 5. App.tsx, piece by piece

`App.tsx` is the hardest file, because it holds the chat. Read it in this order.

### 5.1 One item of the chat

`Exchange` in `types.ts` is one question with its reply. It is always in one of three states:

```mermaid
stateDiagram-v2
  [*] --> waiting: the customer asks
  waiting --> answered: the server replied
  waiting --> failed: error or timeout
  failed --> waiting: Try again
```

Each state has its own fields. `message` exists only when it `failed`, and `answer` only when it is
`answered`. So you cannot read an answer that is not there yet.

### 5.2 The action: old chat in, new chat out

```tsx
async function askAction(chat: Exchange[], { spoken, ...message }: Ask): Promise<Exchange[]>
```

`Promise` is like `CompletableFuture`, and `await` waits for it without blocking the browser.
`{ spoken, ...message }` means: take `spoken` out, and put all other fields into `message`.

It returns a **new** list. It never changes the old one:

```tsx
return [...earlier, { ...message, status: 'answered', ...reply }]
```

`...` copies all items or fields. In Java: `new ArrayList<>(earlier)`, then `add`.

It also sends the last three **questions** to the server, so that "what is the fee?" makes sense.
It never sends the answers, because they contain account data.

### 5.3 The three lines that run the chat

```tsx
const [chat, runAsk, isPending] = useActionState(askAction, [])
```

| Name | Meaning |
|---|---|
| `chat` | The last result of `askAction`. It starts as `[]` |
| `runAsk` | Call this to start `askAction` |
| `isPending` | `true` while it runs. We use it to disable the Ask button |

React passes the old chat as the first parameter. Two calls run one after the other, never at the
same time.

```tsx
const [shownChat, addWaiting] = useOptimistic(chat, ...)
```

`chat` changes only when the server has answered. That can take seconds. `shownChat` is the same
chat **plus** the waiting question. When the action ends, React drops the temporary version.

```tsx
startTransition(() => {
  addWaiting(message)  // show it now
  runAsk(message)      // do the real work
})
```

`startTransition` tells React that these two belong together.

### 5.4 What is on the screen

```tsx
const isStart = shownChat.length === 0
```

One line decides between the start page and the chat. There is no router and no second page. When the
first question arrives, `isStart` becomes `false` and React swaps the content.

### 5.5 The two effects

```tsx
useEffect(() => {
  if (shownChat.length > 0) endRef.current?.scrollIntoView({ block: 'end' })
}, [shownChat])
```

The list at the end, `[shownChat]`, means "run this again when `shownChat` changes". An empty list
`[]` means "only once, at the start". `?.` means "only if it is not null".

The second effect reads links such as `/?ask=balance`. The presentation uses them.

---

## 6. How React and Spring Boot run together

**While you develop, there are two servers:**

```mermaid
flowchart LR
  B[Browser] -->|localhost:5173| V[Vite<br>sends the React code]
  V -->|"/ask, /requests, /statements"| S[Spring Boot<br>localhost:8080]
  S --> O[Ollama]
```

`vite.config.ts` forwards those three paths to Spring Boot. The browser sees only one address, so you
need no CORS setup. If you see `ECONNREFUSED` in the Vite window, Spring Boot is not running.

**Online there is only one server.** The [`Dockerfile`](../Dockerfile) builds React into plain HTML,
CSS and JavaScript and copies them into `src/main/resources/static`. Spring Boot serves them.
There is no Node on the server.

| Command, in `frontend/` | Like |
|---|---|
| `npm install` | Downloading the Maven dependencies |
| `npm run dev` | `spring-boot:run` with instant reload |
| `npm run build` | `mvn package`. It checks the types first |
| `npm run lint` | A static check such as SonarLint |

**Where to look when something is wrong**

| Problem | Look here |
|---|---|
| Wrong data | Browser, F12, **Network**, `ask`: what did the server send? |
| Right data, wrong screen | The component. Add `console.log(card)` or a breakpoint in **Sources** |
| Which component is this? | The browser extension **React Developer Tools** |

---

## 7. Mistakes Java developers make

**1. Changing an object instead of making a new one**

```tsx
chat.push(item)              // wrong: the same list, so React sees no change
setChat([...chat, item])     // right: a new list
```

React compares with `Object.is`, which for objects is like `==` in Java. The same reference means
"nothing changed".

**2. Expecting the new value at once**

```tsx
setAmount(60000)
console.log(amount)          // still the old value
```

`amount` is a constant of **this** render. The next render gets the new value.

**3. Calling the function instead of passing it**

```tsx
onClick={clear()}            // wrong: runs while drawing the page
onClick={clear}              // right: like this::clear
onClick={() => ask('Hi')}    // right: like () -> ask("Hi")
```

**4. Putting everything into state.** If you can calculate it, do not store it. See `payment` in
`LoanCard`.

**5. Using `useEffect` for everything.** A click belongs in an event handler. Use an effect only for
things outside React, such as scrolling or the microphone.

**6. Being surprised that things run twice.** In development, `StrictMode` renders components twice
and starts effects twice, to show hidden bugs. It does not happen online.

**7. Trusting the browser.** Everyone can read and change frontend code. Limits and security checks
must be in Java too. That is why the 300-character limit is in `Composer.tsx` **and** in
`PolicyController.java`.

---

## 8. Practice

Reading is not enough. Do these in order, with `npm run dev` running. Try each one before you open
the solution.

### Task 1: see a render (5 minutes)

Add `console.log('LoanCard', amount)` as the first line after the `useState` calls in `LoanCard.tsx`.
Ask "How much loan can I get?", open F12, and move the slider.

*Question:* does `App` also render again? Put a `console.log` there too and check.

<details>
<summary>Answer</summary>

No. The state is inside `LoanCard`, so only `LoanCard` and its children render again. You see each
line twice, because of `StrictMode`.
</details>

### Task 2: add a calculated value (10 minutes)

Show the **total interest** in `LoanCard`: everything you repay, minus the amount.

*Hint:* do you need `useState` for it?

<details>
<summary>Solution</summary>

No state is needed. It can be calculated:

```tsx
const interest = payment * months - amount
```

Then add `Interest: {formatMoney(interest)}.` inside `<p className="note">`.
</details>

### Task 3: add your own state (10 minutes)

Add a **Reset** button to `LoanCard` that puts both sliders back.

*Hint:* where are the first values? Give the button `type="button"`.

<details>
<summary>Solution</summary>

```tsx
<button
  type="button"
  className="button quiet"
  onClick={() => {
    setAmount(card.amount)
    setMonths(card.months)
  }}
>
  Reset
</button>
```

React combines both changes into one render.
</details>

### Task 4: a Clear chat button (30 minutes)

This is a real next step of the project. Add a button that empties the chat without reloading the
page.

*Hint 1:* `useActionState` gives you no `setChat`. Only `askAction` can make a new chat. What could
you send it that means "clear"?

*Hint 2:* `runAsk` must be called inside `startTransition`.

<details>
<summary>Solution</summary>

In `App.tsx`, let the action accept `null`:

```tsx
async function askAction(chat: Exchange[], ask: Ask | null): Promise<Exchange[]> {
  if (!ask) return [] // the Clear button
  const { spoken, ...message } = ask
  // the rest stays the same
```

Add this function next to `ask`:

```tsx
function clear() {
  stopSpeaking()
  startTransition(() => runAsk(null))
}
```

And show the button above `<div ref={endRef} />`:

```tsx
{!isPending && (
  <button type="button" className="button quiet" onClick={clear}>
    Clear chat
  </button>
)}
```

The chat is empty, so `isStart` becomes `true` and the start page comes back by itself. You did not
write any code for that. This is `screen = component(state)`.
</details>

### Task 5: a new card from Java to React (1 hour)

Add a card for exchange rates, from the Java record to the screen.

*Hint:* you need five places. Two are in `Card.java`.

<details>
<summary>The five places</summary>

1. `Card.java`: a new record, with invented rates.
2. `Card.java`: its name in `@JsonSubTypes`.
3. `types.ts`: the same shape in the `Card` type.
4. `ReplyCard.tsx`: a new `case`.
5. `BankingDesk.java`, `Intent.java` and `IntentMatcher.java`: return the card for a question.

After this task you can add any feature to this project.
</details>

---

## 9. Cheat sheet

| Java | TypeScript and React |
|---|---|
| `final var x = 1;` | `const x = 1` |
| `record Row(String label) {}` | `type Row = { label: string }` |
| `List<Row>` | `Row[]` |
| `Map<String, String>` | `Record<string, string>` |
| `sealed interface` | `A \| B` |
| `@Nullable String` | `string \| null` |
| An optional parameter | `label?: string` |
| `Consumer<String>` | `(text: string) => void` |
| `x -> x + 1` | `(x) => x + 1` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `list.stream().filter(f).toList()` | `list.filter(f)` |
| `"Hi " + name` | `` `Hi ${name}` `` |
| `a.equals(b)` for strings | `a === b` |
| `CompletableFuture<T>` | `Promise<T>` |
| `a != null ? a : b` | `a ?? b` |
| `a != null ? a.b() : null` | `a?.b()` |
| `(String) value` | `value as string`, but without any check |
| "I know it is not null" | `value!` |

**How to read any React file in one minute**

1. Read the **props**: what goes in?
2. Find the **hooks** at the top: what does it remember?
3. Read the **return**: what does it show?
4. Follow each **`on…`**: what happens on a click, and which parent handles it?

**The order for this project**

`main.tsx` → `types.ts` → `api.ts` → `Rows.tsx` → `LoanCard.tsx` → `RequestButton.tsx` →
`ReplyCard.tsx` → `ExchangeView.tsx` → `Composer.tsx` → `App.tsx` → `voice.ts`

It goes from easy to hard, so do not start with `App.tsx`.

---

## 10. Explain it to someone else

If you can say this without looking, you understand it:

> "It is a single-page app in React and TypeScript. `App` owns the chat state. When you ask a
> question, the text box calls a function that `App` gave it. `App` shows the question immediately
> and calls `POST /ask` in Spring Boot. The JSON contains the answer and an optional card with a
> `type` field. `ReplyCard` uses that type to choose the right component, like a switch over a sealed
> interface. The state changes, so React draws the screen again. Online, the built files sit inside
> the Spring Boot jar, so there is only one server."

**Questions people may ask you**

<details>
<summary>Why is there no Redux or other state library?</summary>

Only `App` needs the chat, and it passes the data down one or two levels. A library helps when many
distant components need the same data.
</details>

<details>
<summary>Why is there no router?</summary>

The app has one screen with two looks. The learning page is a separate HTML file with a normal link.
</details>

<details>
<summary>Is the text box controlled by React?</summary>

No. It is "uncontrolled": the browser keeps the text, and the form gives it to us on submit. So
typing causes no renders. The loan sliders are "controlled": React holds the value, because the
payment must change while you move them.
</details>

<details>
<summary>What happens if the server is down?</summary>

`askAssistant` throws an error. `askAction` catches it and returns the question with the status
`failed`. The customer sees a message and a "Try again" button. The rest of the chat stays.
</details>

<details>
<summary>Is it safe to show account data like this?</summary>

Only because the customer is invented. There is no login. A real bank needs one, and the checks must
be in Java, not in React.
</details>

**To go further**, read [Thinking in React](https://react.dev/learn/thinking-in-react) and
[You Might Not Need an Effect](https://react.dev/learn/you-might-not-need-an-effect). Both are in the
official documentation.
