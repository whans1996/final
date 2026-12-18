import { describe, expect, it } from 'vitest'
import { foldableHeader, headerLength } from '@/utils/codeHeader'

describe('codeHeader (AU-1 AC31)', () => {
  it('AC31 라이선스 주석·package·import까지 세고 클래스부터는 세지 않는다', () => {
    const java = [
      '/*',
      ' * Copyright 2012-2024 the original author or authors.',
      ' * Licensed under the Apache License',
      ' */',
      '',
      'package demo.web;',
      '',
      'import java.util.List;',
      'import org.springframework.web.bind.annotation.GetMapping;',
      '',
      '/** 컨트롤러 */',
      'public class A {}',
    ]
    expect(headerLength(java)).toBe(9)
    expect(foldableHeader(java)).toBe(9)
  })

  it('AC31 여러 줄 JS import도 묶고, 5줄 이하는 접지 않는다', () => {
    const js = [
      'import {',
      '  ref,',
      '  computed,',
      "} from 'vue'",
      "import http from '@/api/http'",
      "import x from './x'",
      '',
      'export function a() {}',
    ]
    expect(headerLength(js)).toBe(6)
    expect(foldableHeader(js)).toBe(6)
    expect(foldableHeader(["import a from 'a'", 'const b = 1'])).toBe(0)
    expect(headerLength(['public class A {}'])).toBe(0)
  })
})
