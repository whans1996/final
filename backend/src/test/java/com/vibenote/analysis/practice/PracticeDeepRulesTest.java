package com.vibenote.analysis.practice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.vibenote.analysis.practice.PracticeRules.Finding;
import com.vibenote.analysis.practice.PracticeRules.Rule;
import com.vibenote.analysis.practice.PracticeRules.Source;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AS-1 AC3 점검 규칙 세 가지. 규칙마다 걸려야 하는 예와 걸리면 안 되는 예를 함께 본다. */
class PracticeDeepRulesTest {

    private static List<Integer> lines(Rule rule, String path, String content) {
        return PracticeRules.scan(new Source(1, path, content)).stream()
                .filter(f -> f.rule() == rule)
                .map(Finding::startLine)
                .toList();
    }

    // ── MyBatis ${} ──

    @Test
    void AS1_AC3_매퍼_XML의_달러_표현을_줄_번호와_함께_잡는다() {
        String xml =
                """
                <mapper namespace="com.example.TodoMapper">
                  <!-- ORDER BY ${old} -->
                  <sql id="cols">${alias}.id, ${alias}.title</sql>
                  <select id="find" resultType="Todo">
                    SELECT <include refid="cols"><property name="alias" value="t"/></include>
                    FROM todos t WHERE t.id = #{id}
                    ORDER BY ${sort}
                  </select>
                </mapper>
                """;
        // 주석과 <property>로 채우는 고정 값(alias)은 사용자 값이 아니다
        assertThat(lines(Rule.MYBATIS_RAW_PARAM, "src/main/resources/mapper/TodoMapper.xml", xml))
                .containsExactly(7);
    }

    @Test
    void AS1_AC3_include로_넘긴_값은_그_SQL_조각에서만_고정_값이다() {
        String xml =
                """
                <mapper namespace="com.example.TodoMapper">
                  <sql id="col">${alias}.id</sql>
                  <sql id="cols"><include refid="com.example.TodoMapper.col"/>, ${alias}.title</sql>
                  <sql id="order">ORDER BY ${alias}</sql>
                  <select id="find" resultType="Todo">
                    SELECT <include refid="cols"><property name="alias" value="t"/></include>
                    FROM todos t
                  </select>
                  <select id="sorted" resultType="Todo">
                    SELECT id FROM todos <include refid="order"/>
                    , ${alias}
                  </select>
                </mapper>
                """;
        // cols와 cols가 다시 부른 col만 고정 값이다. 다른 조각(4)과 다른 문장(11)은 요청 값일 수 있다
        assertThat(lines(Rule.MYBATIS_RAW_PARAM, "src/main/resources/mapper/TodoMapper.xml", xml))
                .containsExactly(4, 11);
    }

    @Test
    void AS1_AC3_애너테이션_SQL의_달러_표현도_잡고_Value는_건너뛴다() {
        String java =
                """
                import org.apache.ibatis.annotations.Select;
                interface TodoMapper {
                    @Select("SELECT id FROM todos ORDER BY ${sort}")
                    List<Todo> find(String sort);

                    @Select(\"""
                            SELECT id FROM todos
                            WHERE title LIKE '%${q}%'
                            \""")
                    List<Todo> search(String q);

                    @Select("SELECT id FROM todos WHERE id = #{id}")
                    Todo one(long id);
                }
                class Config {
                    @Value("${app.name}") String name;
                }
                """;
        assertThat(lines(Rule.MYBATIS_RAW_PARAM, "src/main/java/TodoMapper.java", java))
                .containsExactly(3, 8);
    }

    @Test
    void AS1_AC3_매퍼가_아닌_XML과_설정의_달러_표현은_건너뛴다() {
        assertThat(
                        lines(
                                Rule.MYBATIS_RAW_PARAM,
                                "pom.xml",
                                "<project><version>${java.version}</version></project>"))
                .isEmpty();
        assertThat(
                        lines(
                                Rule.MYBATIS_RAW_PARAM,
                                "src/main/resources/application.yml",
                                "url: ${DB_URL}"))
                .isEmpty();
    }

    // ── @Transactional 자기 호출 ──

    @Test
    void AS1_AC3_같은_클래스에서_부른_Transactional_메서드를_잡는다() {
        String java =
                """
                @Service
                class OrderService {
                    public void order() {
                        save();
                        this.pay(1L);
                    }

                    @Transactional
                    public void save() {}

                    @Transactional
                    public void pay(long id) {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .containsExactly(4, 5);
    }

    @Test
    void AS1_AC3_트랜잭션이_이어지거나_다른_객체를_부르면_잡지_않는다() {
        String java =
                """
                @Service
                class OrderService {
                    private final OrderService self;
                    private final Repo repo;

                    @Transactional
                    public void order() {
                        save();
                    }

                    public void other() {
                        repo.save();
                        self.save();
                        save("overload");
                        new Repo() {
                            void run() { save(); }
                            void save() {}
                        };
                    }

                    @Transactional
                    public void save() {}

                    void save(String name) {}
                }

                @Transactional
                class ItemService {
                    public void all() { one(); }

                    @Transactional
                    public void one() {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .isEmpty();
    }

    @Test
    void AS1_AC3_트랜잭션_안에서도_새_트랜잭션을_기대한_자기_호출은_잡는다() {
        String java =
                """
                class OrderService {
                    @Transactional
                    public void order() {
                        log();
                    }

                    @Transactional(propagation = Propagation.REQUIRES_NEW)
                    public void log() {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .containsExactly(4);
    }

    @Test
    void AS1_AC3_일반_실행기에서_부른_자기_호출은_잡고_트랜잭션_안이면_잡지_않는다() {
        String java =
                """
                class OrderService {
                    private final Executor worker;
                    private final TransactionTemplate template;

                    public void order(TransactionOperations ops) {
                        executor.execute(() -> save());
                        worker.execute(() -> save());
                        executeLater(() -> save());
                        template.execute(s -> done(save()));
                        ops.executeWithoutResult(s -> save());
                        new TransactionTemplate(manager).execute(s -> save());
                        txRunner.run(() -> save());
                        this.template.execute(s -> { worker.execute(() -> save()); return null; });
                        transactionLog.write(save());
                        inherited.execute(s -> save());
                    }

                    @Transactional
                    public int save() { return 1; }
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .containsExactly(6, 7, 8, 13, 14);
    }

    @Test
    void AS1_AC3_다른_매퍼가_부를_수_있는_SQL_조각의_달러_값은_잡지_않는다() {
        String xml =
                """
                <!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
                <mapper namespace="com.example.CommonMapper">
                  <sql id="cols">${alias}.id</sql>
                  <sql id="inner">${alias}.id</sql>
                  <sql id="outer"><include refid="inner"/></sql>
                  <select id="list">SELECT * FROM t ORDER BY ${sort}</select>
                </mapper>
                """;
        assertThat(lines(Rule.MYBATIS_RAW_PARAM, "src/main/resources/CommonMapper.xml", xml))
                .containsExactly(6);
    }

    @Test
    void AS1_AC3_트랜잭션_안에서도_실행기에_넘긴_자기_호출은_잡는다() {
        String java =
                """
                class OrderService {
                    private final ExecutorService pool;

                    @Transactional
                    public void order() {
                        save();
                        pool.submit(() -> save());
                        pool.submit(() -> { transactionTemplate.execute(s -> save()); });
                        items.forEach(i -> save());
                        executeLater(() -> save());
                    }

                    @Transactional
                    public int save() { return 1; }
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .containsExactly(7);
    }

    @Test
    void AS1_AC3_메서드_참조로_넘긴_자기_호출도_잡는다() {
        String java =
                """
                class OrderService {
                    public void order() {
                        items.forEach(this::save);
                        transactionTemplate.execute(this::save);
                        items.forEach(this::plain);
                        items.forEach(repo::save);
                    }

                    @Transactional
                    public void save(Item item) {}

                    public void plain(Item item) {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .containsExactly(3);
    }

    @Test
    void AS1_AC3_JSX가_있어도_렌더만_하는_테스트를_잡고_던져서_확인하면_잡지_않는다() {
        String js =
                """
                import { render } from '@testing-library/react'
                it('그린다', () => {
                  render(<Button label={text} />)
                })
                it('던진다', () => { if (add(1, 2) !== 3) throw new Error('합') })
                it('정규식', () => { split({ by: /\\)/ }) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/Button.test.jsx", js))
                .containsExactly(2, 6);
    }

    @Test
    void AS1_AC3_출력만_하는_MockMvc_테스트는_잡는다() {
        String java =
                """
                class ApiTest {
                    @Test void 출력만() throws Exception { mockMvc.perform(get("/x")).andDo(print()); }
                }
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/ApiTest.java", java))
                .containsExactly(2);
    }

    @Test
    void AS1_AC3_이미_새_트랜잭션인_메서드가_같은_설정의_오버로드를_부르면_잡지_않는다() {
        String java =
                """
                class FlowService {
                    @Transactional(propagation = Propagation.REQUIRES_NEW)
                    public void markFailed(long id) {
                        markFailed(id, null);
                    }

                    @Transactional(propagation = Propagation.REQUIRES_NEW)
                    public void markFailed(long id, Integer attempt) {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/FlowService.java", java))
                .isEmpty();
    }

    @Test
    void AS1_AC3_트랜잭션을_멈추는_메서드에서_부른_자기_호출을_잡는다_이슈623() {
        String java =
                """
                @Transactional
                class OrderService {
                    @Transactional(propagation = Propagation.NOT_SUPPORTED)
                    public void report() {
                        save();
                        load();
                    }

                    @Transactional(propagation = Propagation.NEVER)
                    public void export() {
                        save();
                    }

                    @Transactional(propagation = Propagation.SUPPORTS)
                    public void read() {
                        save();
                    }

                    @Transactional(propagation = Propagation.NOT_SUPPORTED)
                    public void none() {
                        read();
                    }

                    public void order() {
                        save();
                        load();
                    }

                    @Transactional
                    public void save() {}

                    @Transactional(propagation = Propagation.NOT_SUPPORTED)
                    public void load() {}
                }
                """;
        // load()는 트랜잭션 없이 돌기를 바란 것이라 report()에서는 잃는 것이 없고, order()에서는 트랜잭션 안에서 돈다
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .containsExactly(5, 11, 26);
    }

    @Test
    void AS1_AC3_트랜잭션_없이_부른_멈추는_설정의_메서드는_잃는_것이_없다_이슈623() {
        String java =
                """
                class OrderService {
                    public void order() {
                        load();
                        executor.execute(() -> load());
                    }

                    @Transactional(propagation = Propagation.NOT_SUPPORTED)
                    public void load() {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .isEmpty();
    }

    // ── 확인 없는 테스트 ──

    @Test
    void AS1_AC3_결과를_확인하지_않는_JUnit_테스트를_잡는다() {
        String java =
                """
                import static org.mockito.BDDMockito.given;
                class TodoServiceTest {
                    @Test
                    void 저장한다() {
                        given(repo.find()).willReturn(todo);
                        service.save(todo);
                    }

                    @Test
                    void 확인한다() {
                        assertThat(service.count()).isEqualTo(1);
                    }
                }
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/TodoServiceTest.java", java))
                .containsExactly(4);
    }

    @Test
    void AS1_AC3_확인을_다른_곳에서_하는_JUnit_테스트는_잡지_않는다() {
        String java =
                """
                class TodoServiceTest extends Support {
                    @Test
                    void contextLoads() {}

                    @Test
                    void 도우미가_확인한다() { submit(1); }

                    @Test
                    void 상속한_도우미() { inherited(); }

                    @Test
                    void 화면_요청() { mvc.perform(get("/")).andExpect(status().isOk()); }

                    @Test
                    void 불렀는지() { service.run(); verify(repo).save(todo); }

                    @Test(expected = IllegalStateException.class)
                    public void 예외() { service.fail(); }

                    @Disabled
                    @Test
                    void 꺼둔_것() { service.run(); }

                    void helper() { service.run(); }

                    private void submit(int n) { check(n); }

                    private void check(int n) { assert n > 0; }
                }
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/TodoServiceTest.java", java))
                .isEmpty();
    }

    @Test
    void AS1_AC3_expect가_없는_JS_테스트를_잡는다() {
        String js =
                """
                import { add } from '../add'
                it('더한다 (괄호 ) 포함)', () => {
                  add(1, 2)
                })
                test("확인한다", () => {
                  expect(add(1, 2)).toBe(3)
                })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/add.spec.js", js))
                .containsExactly(2);
    }

    @Test
    void AS1_AC3_확인처럼_보이는_변수를_선언만_한_JS_테스트를_잡는다_이슈622() {
        String js =
                """
                it('sum', () => { const expected = 3; const result = add(1, 2) })
                it('case', () => { const data = { expected: 3 }; add(data) })
                it('let', () => { let shouldPass = true; add(1) })
                it('문자열', () => { const expected = 'a'; const o = { expected: "b", n: 1 }; add(1) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/sum.spec.js", js))
                .containsExactly(1, 2, 3, 4);
    }

    @Test
    void AS1_AC3_확인처럼_보이는_변수를_쓰면_비교일_수_있어_잡지_않는다_이슈622() {
        String js =
                """
                it('넘긴다', () => { const expected = 3; same(add(1, 2), expected) })
                it('속성', () => { const c = { expected: 3 }; same(add(1, 2), c.expected) })
                it('함수', () => { const checkSum = (n) => same(n, 3); checkSum(add(1, 2)) })
                it('콜백', () => add(1, 2).then(assertOk))
                it('삼항', () => { const f = strict ? expect : same; f(add(1, 2)) })
                it('설정 객체', () => { run({ expect: { status: 200 } }) })
                it('넘긴 함수', () => { run({ assert: (r) => r.ok }) })
                it('넘긴 도우미', () => { run({ getByText: q }) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/sum.spec.js", js)).isEmpty();
    }

    @Test
    void AS1_AC3_도우미나_화면_조회로_확인하는_JS_테스트는_잡지_않는다() {
        String js =
                """
                function check(n) {
                  expect(n).toBe(3)
                }
                it('도우미', () => { check(add(1, 2)) })
                it('화면 조회', async () => { await screen.findByText('저장') })
                it('노드 assert', () => { assert.equal(add(1, 2), 3) })
                it.skip('건너뜀', () => { add(1, 2) })
                it.todo('나중에')
                for (const [why, test] of BANS) if (test(parsed)) hits.push(why)
                it('정규식', () => { const re = /\\)/; expect(re.test(')')).toBe(true) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/add.spec.js", js)).isEmpty();
    }

    // ── PR 2 리뷰: 잘못 짚던 코드 ──

    @Test
    void AS1_AC3_확인하지_않는_JS_도우미만_부르면_잡고_확인하는_도우미는_이어서_따라간다() {
        String js =
                """
                function prep() { return 1 }
                const load = async (id) => {
                  return prep() + id
                }
                const twice = n => n * 2
                function custom(n) { expect(n).toBe(3) }
                const outer = (n) => { custom(n) }
                const each = (list) => list.forEach(custom)
                test('준비만', () => { prep() })
                test('불러오기만', async () => { await load(1) })
                test('계산만', () => { twice(1) })
                test('도우미', () => { custom(3) })
                test('도우미의 도우미', () => { outer(3) })
                test('넘긴 도우미', () => { each([3]) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/a.spec.js", js))
                .containsExactly(9, 10, 11);
    }

    @Test
    void AS1_AC3_다른_파일에서_가져온_JS_도우미가_확인할_수_있으면_잡지_않는다() {
        String js =
                """
                import { mount } from '@vue/test-utils'
                import { add, sub as minus } from '../add'
                import { validateResult } from '../shared/rules'
                import * as kit from './testHelpers'
                const { must } = require('../shared/must')
                const viaLocal = (n) => { validateResult(n) }
                const load = () => add(1, 2)
                it('도우미', () => { validateResult(add(1, 2)) })
                it('나눠 부름', () => { const r = minus(3, 1); must(r) })
                it('도우미 파일', () => { kit.done(store.value) })
                it('같은 파일을 거침', () => { viaLocal(add(1, 2)) })
                it('대상만', () => { add(1, 2) })
                it('대상만 거침', () => { load() })
                it('화면만', () => { mount(minus) })
                it('모르는 전역', () => { page.goto('/') })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/a.spec.js", js))
                .containsExactly(12, 13, 14, 15);
    }

    @Test
    void AS1_AC3_끝난_뒤_훅이_가져온_것을_부르면_JS_테스트를_잡지_않는다() {
        String js =
                """
                import { validateResult } from '../shared/rules'
                afterEach(() => { validateResult(result) })
                it('더한다', () => { result = calc.add(1, 2) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/a.spec.js", js)).isEmpty();
    }

    @Test
    void AS1_AC3_다른_클래스의_정적_도우미에_결과를_넘기면_JUnit_테스트를_잡지_않는다() {
        String java =
                """
                class SumTest {
                    @Test void 도우미() { Results.three(calc.add(1, 2)); }
                    @Test void 기다리기만() { calc.add(1, 2); Thread.sleep(10); }
                    @Test void 부르기만() { int n = Calculator.add(1, 2); }
                }
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/SumTest.java", java))
                .containsExactly(3, 4);
    }

    @Test
    void AS1_AC3_끝난_뒤_훅이_확인하면_그_범위의_JS_테스트는_잡지_않는다() {
        String js =
                """
                describe('합', () => {
                  afterEach(() => { expect(result).toBe(3) })
                  it('더한다', () => { result = add(1, 2) })
                  describe('안쪽', () => {
                    it('또 더한다', () => { result = add(2, 1) })
                  })
                })
                describe('다른 묶음', () => {
                  beforeEach(() => { expect(ready).toBe(true) })
                  afterEach(() => { reset() })
                  it('부르기만', () => { add(1, 2) })
                })
                describe('개수를 정한 묶음', () => {
                  beforeEach(() => { expect.hasAssertions() })
                  it('부르기만', () => { add(1, 2) })
                })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/a.spec.js", js))
                .containsExactly(11);
    }

    @Test
    void AS1_AC3_AfterEach가_확인하면_그_클래스의_JUnit_테스트는_잡지_않는다() {
        String java =
                """
                class SumTest {
                    @AfterEach void 확인() { checkResult(); }
                    void checkResult() { assertThat(result).isEqualTo(3); }
                    @Test void 더한다() { result = calc.add(1, 2); }
                    @Nested class Inner { @Test void 또() { result = calc.add(2, 1); } }
                }
                class OtherTest {
                    @BeforeEach void 준비() { assertThat(ready).isTrue(); }
                    @AfterEach void 정리() { cleanUp(); }
                    @Test void 부르기만() { service.add(1, 2); }
                }
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/SumTest.java", java))
                .containsExactly(10);
    }

    @Test
    void AS1_AC3_MyBatis_설정_파일의_달러_값은_SQL이_아니다() {
        String xml =
                """
                <configuration>
                  <environments><dataSource><property name="driver" value="${jdbc.driver}"/></dataSource></environments>
                  <mappers><mapper resource="TodoMapper.xml"/></mappers>
                </configuration>
                """;
        assertThat(lines(Rule.MYBATIS_RAW_PARAM, "src/main/resources/mybatis-config.xml", xml))
                .isEmpty();
    }

    @Test
    void AS1_AC3_트랜잭션_템플릿_안이나_private_도우미의_자기_호출은_잡지_않는다() {
        String java =
                """
                class OrderService {
                    public void order() {
                        transactionTemplate.executeWithoutResult(s -> save());
                    }

                    private void helper() { save(); }

                    @Transactional
                    public void save() {}
                }
                """;
        assertThat(lines(Rule.TRANSACTIONAL_SELF_CALL, "src/main/java/OrderService.java", java))
                .isEmpty();
    }

    @Test
    void AS1_AC3_다른_이름으로_확인하는_테스트는_잡지_않는다() {
        String js =
                """
                import { strictEqual } from 'node:assert'
                it('이름만 가져온 assert', () => { strictEqual(add(1, 2), 3) })
                test('ava', (t) => { t.is(add(1, 2), 3) })
                it('가져온 도우미', () => { checkTodo(add(1, 2)) })
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/__tests__/add.spec.js", js)).isEmpty();
        String java =
                """
                import static com.example.Steps.주문_성공;
                class OrderTest {
                    @Test
                    void 기다린다() { await().until(() -> repo.count() == 1); }

                    @Test
                    void 가져온_도우미() { 주문_성공(1); }
                }
                """;
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/OrderTest.java", java)).isEmpty();
    }

    @Test
    void AS1_AC3_분석이_테스트로_보는_폴더의_파일에는_일반_규칙을_쓰지_않는다() {
        assertThat(
                        PracticeRules.scan(
                                new Source(
                                        1,
                                        "tests/fixtures/user.js",
                                        "export const user = { password: 'test1234!' }\n"
                                                + "console.log(user)")))
                .isEmpty();
        assertThat(
                        PracticeRules.scan(
                                new Source(
                                        2,
                                        "src/integrationTest/java/OrderIT.java",
                                        "class OrderIT {\n  @Autowired\n  OrderService s;\n}")))
                .isEmpty();
    }

    // ── PR 2 리뷰: 올린 코드로 계산을 붙잡지 못하게 ──

    private static String fill(String head, String piece) {
        return head + piece.repeat((PracticeCodeScan.MAX_CHARS - head.length()) / piece.length());
    }

    /** 값이 많은 조각 하나를 여러 조각이 부른다. */
    private static String manyIncludes(String mapper) {
        StringBuilder xml = new StringBuilder(mapper + "<sql id=\"a\">");
        for (int i = 0; xml.length() < PracticeCodeScan.MAX_CHARS / 2; i++) {
            xml.append("${v").append(i).append("}");
        }
        xml.append("</sql>");
        for (int i = 0; xml.length() < PracticeCodeScan.MAX_CHARS - 100; i++) {
            xml.append("<sql id=\"s").append(i).append("\"><include refid=\"a\"/></sql>");
        }
        return xml.toString();
    }

    /** 조각이 조각을 길게 이어 부른다. */
    private static String includeChain(String mapper) {
        StringBuilder xml = new StringBuilder(mapper);
        for (int i = 0; xml.length() < PracticeCodeScan.MAX_CHARS - 100; i++) {
            xml.append("<sql id=\"s").append(i + 1).append("\">${v}<include refid=\"s");
            xml.append(i).append("\"/></sql>");
        }
        return xml.toString();
    }

    @Test
    void AS1_AC3_일부러_만든_코드도_금방_끝난다() {
        String mapper = "<mapper namespace=\"x\">\n";
        StringBuilder chain = new StringBuilder("class ATest {\n@Test void t() { a0(); }\n");
        int last = 0;
        for (int i = 0; chain.length() < PracticeCodeScan.MAX_CHARS - 100; i++) {
            chain.append("void a").append(i).append("(){a").append(i + 1).append("();}\n");
            last = i + 1;
        }
        chain.append("void a").append(last).append("(){}\n}");
        List<Source> hostile =
                List.of(
                        new Source(1, "a.xml", fill(mapper, "${")),
                        new Source(2, "b.xml", fill(mapper + "${a}", "<!--")),
                        new Source(3, "c.xml", fill(mapper + "${a}", "<property ")),
                        new Source(4, "d.xml", fill(mapper, "${a}")),
                        new Source(5, "e.xml", fill("${a}", "<mapper ")),
                        new Source(6, "a.spec.js", fill("", "it('a'")),
                        new Source(7, "b.spec.js", fill("", "it('a',")),
                        new Source(
                                8,
                                "c.spec.js",
                                fill("function f() { expect(1) }\n", "it('a', g())\n")),
                        new Source(9, "src/test/java/ATest.java", chain.toString()),
                        new Source(10, "f.xml", mapper + "${a}".repeat(400_000)),
                        new Source(11, "g.xml", manyIncludes(mapper)),
                        new Source(12, "h.xml", includeChain(mapper)),
                        new Source(13, "d.spec.js", fill("expect(1)\n", "const a = b => ")),
                        new Source(14, "e.spec.js", fill("expect(1)\n", "function a() { ")),
                        new Source(15, "f.spec.js", fill("expect(1)\n", "function a(")),
                        new Source(16, "g.spec.js", fill("", "afterEach(")),
                        new Source(
                                17,
                                "h.spec.js",
                                fill("", "afterEach(() => {expect(1)})\nit('a',b)\n")),
                        new Source(18, "i.spec.js", fill("", "{afterEach(expect);")),
                        new Source(19, "j.spec.js", fill("", "import a ")),
                        new Source(20, "k.spec.js", fill("", "import a from './a'\n")),
                        new Source(21, "l.spec.js", fill("", "const a = ")));
        for (Source source : hostile) {
            assertTimeoutPreemptively(
                    Duration.ofSeconds(15), () -> PracticeRules.scan(source), source.path());
        }
        // 도우미가 길게 이어져도 끝까지 따라가 확인이 없음을 안다
        assertThat(lines(Rule.TEST_WITHOUT_ASSERT, "src/test/java/ATest.java", chain.toString()))
                .containsExactly(2);
    }

    // ── 공통 ──

    @Test
    void AS1_AC3_테스트_파일은_확인_없는_테스트_규칙만_보고_깨진_코드는_조용히_넘어간다() {
        List<Finding> found =
                PracticeRules.select(
                        List.of(
                                new Source(
                                        1,
                                        "src/test/java/ATest.java",
                                        "class ATest { @Test void a() { System.out.println(1); }"
                                                + " }"),
                                new Source(
                                        2,
                                        "src/main/java/B.java",
                                        "class B { @Transactional void a( {{{")),
                        PracticeRules.MAX_TASKS);
        assertThat(found).extracting(Finding::rule).containsExactly(Rule.TEST_WITHOUT_ASSERT);
    }
}
