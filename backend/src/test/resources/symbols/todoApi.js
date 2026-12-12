import axios from 'axios'

// function fetchTodos() { 주석 }
const pattern = /fetchTodos\(\) {/g

export function fetchTodos(params) {
  return axios.get('/api/todos', { params })
}

export const createTodo = async (body) => {
  const res = await axios.post('/api/todos', body)
  return res.data
}

export const removeTodo = id => {
  return axios.delete(`/api/todos/${id}`)
}

export class TodoClient {
  async update(id, body) {
    return axios.patch(`/api/todos/${id}`, body)
  }
}
