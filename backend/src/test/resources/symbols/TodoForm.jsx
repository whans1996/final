import { useState } from 'react'

export default function TodoForm({ onAdd }) {
  const [title, setTitle] = useState('')
  function submit(e) {
    e.preventDefault()
    onAdd(title)
  }
  return (
    <form onSubmit={submit}>
      <label>What's next? {`{`}</label>
      <input value={title} onChange={(e) => setTitle(e.target.value)} />
    </form>
  )
}

export const Empty = () => <p>Nothing's here</p>

export function reset(form) {
  form.title = ''
}
