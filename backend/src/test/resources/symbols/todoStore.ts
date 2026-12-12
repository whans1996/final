import { defineStore } from 'pinia'

interface Todo {
  id: number
  title: string
}

export function total(items: Todo[]): { count: number } {
  return { count: items.length }
}

export const findById = (items: Todo[], id: number): Todo | undefined => {
  return items.find((t) => t.id === id)
}

export class TodoCache {
  private items: Todo[] = []

  public add(todo: Todo): void {
    this.items.push(todo)
  }
}
