<template>
  <button @click="add()">추가 { add() }</button>
</template>

<script setup>
import { createTodo } from '@/api/todoApi'

function add() {
  createTodo({ title: 't' })
}

const reset = () => {
  title.value = ''
}
</script>
