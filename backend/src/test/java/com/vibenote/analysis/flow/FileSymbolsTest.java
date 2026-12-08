package com.vibenote.analysis.flow;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.flow.FileSymbol.Kind;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-5 AC16 파일 선언 목록. 입력은 테스트 코드로 만든 합성 파일이다. */
class FileSymbolsTest {

    @Test
    void WP5_AC16_Java는_메서드와_생성자를_줄_순서로() {
        String code =
                """
                package a;

                public class TodoService {
                    private final Repo repo;

                    public TodoService(Repo repo) {
                        this.repo = repo;
                    }

                    public Todo create(String title) {
                        if (title == null) {
                            throw new IllegalArgumentException();
                        }
                        return repo.save(new Todo(title));
                    }

                    interface Repo {
                        Todo save(Todo todo);
                    }
                }
                """;

        assertThat(FileSymbols.list(code, "src/main/java/a/TodoService.java"))
                .containsExactly(
                        new FileSymbol("TodoService", Kind.CONSTRUCTOR, 6, 8),
                        new FileSymbol("create", Kind.METHOD, 10, 15),
                        new FileSymbol("save", Kind.METHOD, 18, 18));
    }

    @Test
    void WP5_AC16_Java_record_compact_생성자도_생성자다() {
        // Codex #438: compact 생성자는 JavaParser에서 CallableDeclaration이 아니다
        String code =
                """
                package a;

                public record UpdateRequest(String name) {
                    public UpdateRequest {
                        name = name == null ? "" : name.strip();
                    }

                    String upper() {
                        return name.toUpperCase();
                    }
                }
                """;

        assertThat(FileSymbols.list(code, "UpdateRequest.java"))
                .containsExactly(
                        new FileSymbol("UpdateRequest", Kind.CONSTRUCTOR, 4, 6),
                        new FileSymbol("upper", Kind.METHOD, 8, 10));
    }

    @Test
    void WP5_AC16_Java_파싱이_실패하면_규칙으로_찾는다() {
        String code =
                """
                public class Broken {
                    void ok() {
                        if (x) { y(); }
                    }
                    void half( {
                """;

        assertThat(FileSymbols.list(code, "Broken.java"))
                .extracting(FileSymbol::name)
                .containsExactly("ok");
    }

    @Test
    void WP5_AC16_JS는_함수_선언_화살표_클래스_메서드이고_제어문과_호출은_뺀다() {
        String code =
                """
                import axios from 'axios';

                export function list() {
                  return axios.get('/api/todos');
                }

                export const create = async (title) => {
                  if (!title) { return null; }
                  for (const t of [1]) { console.log(t); }
                  return axios.post('/api/todos', { title });
                };

                class Store {
                  constructor() {
                    this.items = [];
                  }
                  add(item) {
                    this.items.push(item);
                  }
                }
                """;

        assertThat(FileSymbols.list(code, "src/api/todo.js"))
                .containsExactly(
                        new FileSymbol("list", Kind.FUNCTION, 3, 5),
                        new FileSymbol("create", Kind.FUNCTION, 7, 11),
                        new FileSymbol("constructor", Kind.CONSTRUCTOR, 14, 16),
                        new FileSymbol("add", Kind.METHOD, 17, 19));
    }

    @Test
    void WP5_AC16_JSX_TSX도_함수를_찾고_JSX_태그의_슬래시가_뒤_선언을_가리지_않는다() {
        // Codex #438 P1: React 파일도 메서드 단계에서 함수 목록이 나와야 한다
        String code =
                """
                import { useState } from 'react';

                export function TodoList({ items }) {
                  const [open, setOpen] = useState(false);
                  return (
                    <ul className="list">
                      {items.map((t) => <li key={t.id}>{t.title}</li>)}
                      <br />
                    </ul>
                  );
                }

                const handleClick = (event) => {
                  return <a href="/a/b">링크</a>;
                };

                export default function App() {
                  return <TodoList items={[]} />;
                }
                """;

        List<FileSymbol> expected =
                List.of(
                        new FileSymbol("TodoList", Kind.FUNCTION, 3, 11),
                        new FileSymbol("handleClick", Kind.FUNCTION, 13, 15),
                        new FileSymbol("App", Kind.FUNCTION, 17, 19));
        assertThat(FileSymbols.list(code, "src/components/TodoList.jsx"))
                .containsExactlyElementsOf(expected);
        assertThat(FileSymbols.list(code, "src/components/TodoList.tsx"))
                .containsExactlyElementsOf(expected);
    }

    @Test
    void WP5_AC16_Vue는_script_안만_보고_XML_SQL은_빈_목록() {
        String vue =
                """
                <template>
                  <button @click="save()">저장</button>
                </template>
                <script setup>
                function save() {
                  emit('save');
                }
                </script>
                """;

        assertThat(FileSymbols.list(vue, "src/views/TodoView.vue"))
                .containsExactly(new FileSymbol("save", Kind.FUNCTION, 5, 7));
        assertThat(FileSymbols.list("<mapper><select id=\"x\"/></mapper>", "TodoMapper.xml"))
                .isEmpty();
        assertThat(FileSymbols.list("SELECT 1;", "schema.sql")).isEmpty();
        assertThat(FileSymbols.list(null, "a.js")).isEmpty();
    }

    @Test
    void WP5_AC16_최대_200개() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 250; i++) {
            code.append("function f").append(i).append("() {}\n");
        }

        List<FileSymbol> symbols = FileSymbols.list(code.toString(), "many.js");

        assertThat(symbols).hasSize(200);
        assertThat(symbols.getLast().name()).isEqualTo("f199");
    }
}
