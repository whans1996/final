import { useState } from 'react'

type Todo = { id: number; title: string }

export function TodoPanel({ items }: { items: Todo[] }) {
  const [open, setOpen] = useState(false)
  return (
    <section className="panel">
      <p>Don't forget {items.length} todos {'}'}</p>
      {items.map((t) => (
        <TodoRow key={t.id} todo={t} onClick={() => { setOpen(!open) }} />
      ))}
    </section>
  )
}

export const TodoRow = ({ todo }: { todo: Todo }) => {
  return <li title="it's">{todo.title}</li>
}

export const first = <T,>(items: T[]): T | undefined => {
  return items[0]
}

export function countDone(items: Todo[]): number {
  return items.length < 1 ? 0 : items.length
}
