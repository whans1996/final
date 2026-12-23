type Mapper = <T>(value: T) => T

export function identity(value: number): number {
  return value
}

export const wrap = <T = string>(value: T): T[] => {
  return [value]
}

export function Badge({ label }: { label: string }) {
  return <p className="badge">Don't miss {label} {'}'}</p>
}
