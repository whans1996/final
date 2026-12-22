# K-4 카드 목록 (414장)

> 12-22 조사로 뽑은 새 카드 후보다. 기준은 [K-4 spec](K-4-card-expansion.md), 순서는 [실행 계획](K-4-overnight-plan.md).
> 출처 칸: **등록** = DS-01에 있음, **신규** = 쓰기 전에 등록해야 함, **수동** = 자동 접속을 금지한 사이트라 자동으로 열지 않음.
> 분류 칸은 조사 때의 이름이다. 이번에는 새 분류를 열지 않으므로 K-4 spec 3절의 표로 바꿔 넣는다.

## 1차 (77장)

| ID | 분류 | 난이도 | 카드 | 출처 |
|---|---|---|---|---|
| CS16 | cs | JUNIOR | TCP 3-way·4-way 핸드셰이크 (TIME_WAIT) | 등록 · <https://www.rfc-editor.org/rfc/rfc9293.html> |
| CS17 | cs | JUNIOR | HTTP/1.1·HTTP/2·HTTP/3 비교 (HOL 블로킹·QUIC) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Evolution_of_HTTP> |
| CS18 | cs | BEGINNER | 주소창에 URL을 입력하면 일어나는 일 | 등록 · <https://developer.mozilla.org/en-US/docs/Learn_web_development/Getting_started/Web_standards/How_the_web_works> |
| CS4 | cs | JUNIOR | 멀티 프로세스와 멀티 스레드 비교 | 등록 · <https://docs.oracle.com/javase/tutorial/essential/concurrency/procthread.html> |
| FE12 | css | BEGINNER | position과 쌓임 맥락 (z-index) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_positioned_layout/Stacking_context> |
| DB1 | database | JUNIOR | B+Tree 인덱스 구조 | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-physical-structure.html> |
| DB12 | database | JUNIOR | 낙관적 락과 비관적 락 | 등록 · <https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html> |
| DB2 | database | JUNIOR | 클러스터형 인덱스와 보조 인덱스 | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-index-types.html> |
| DB4 | database | JUNIOR | 인덱스를 못 타는 조건 (함수·형 변환·낮은 선택도) | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html> |
| DB7 | database | JUNIOR | 슬로우 쿼리 로그로 병목 찾기 | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/slow-query-log.html> |
| DB8 | database | JUNIOR | MVCC (다중 버전 동시성 제어) | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-multi-versioning.html> |
| CS27 | design | BEGINNER | MVC·MVVM 패턴 | 등록 · <https://developer.mozilla.org/en-US/docs/Glossary/MVC> |
| OPS18 | devops | BEGINNER | 지속적 통합·전달·배포 (CI와 CD의 차이) | 등록 · <https://docs.github.com/en/actions/get-started/continuous-deployment> |
| BE1 | java | JUNIOR | 가비지 컬렉션 (GC) | 등록 · <https://docs.oracle.com/en/java/javase/21/gctuning/introduction-garbage-collection-tuning.html> |
| BE2 | java | JUNIOR | 자바 실행 과정 (바이트코드·클래스 로딩·JIT) | 등록 · <https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-5.html> |
| BE3 | java | JUNIOR | synchronized와 volatile | 등록 · <https://docs.oracle.com/javase/tutorial/essential/concurrency/sync.html> |
| BE4 | java | JUNIOR | 스레드 풀 (ExecutorService·ThreadPoolExecutor) | 등록 · <https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ThreadPoolExecutor.html> |
| BE5 | java | JUNIOR | 불변 객체와 방어적 복사 (얕은·깊은 복사) | 등록 · <https://docs.oracle.com/javase/tutorial/essential/concurrency/immutable.html> |
| FE1 | javascript | JUNIOR | 실행 컨텍스트와 스코프 체인 | 등록 · <https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Execution_model> |
| FE2 | javascript | BEGINNER | 호이스팅과 TDZ (var·let·const) | 등록 · <https://developer.mozilla.org/en-US/docs/Glossary/Hoisting> |
| FE3 | javascript | JUNIOR | 프로토타입과 프로토타입 체인 | 등록 · <https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Inheritance_and_the_prototype_chain> |
| FE4 | javascript | JUNIOR | 이벤트 전파와 이벤트 위임 (버블링·캡처링) | 등록 · <https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Scripting/Event_bubbling> |
| FE5 | javascript | BEGINNER | 얕은 복사와 깊은 복사 (참조 값) | 등록 · <https://developer.mozilla.org/en-US/docs/Glossary/Deep_copy> |
| FE6 | javascript | JUNIOR | 디바운스와 스로틀 | 등록 · <https://developer.mozilla.org/en-US/docs/Glossary/Debounce> |
| FE33 | react | JUNIOR | 가상 DOM과 렌더·커밋 단계 | 등록 · <https://react.dev/learn/render-and-commit> |
| FE36 | react | BEGINNER | 상태 불변성 (객체·배열 상태 바꾸기) | 등록 · <https://react.dev/learn/updating-objects-in-state> |
| BE7 | spring | SENIOR | 프록시와 자기 호출 문제 (JDK 동적 프록시·CGLIB) | 등록 · <https://docs.spring.io/spring-framework/reference/core/aop/proxying.html> |
| BE20 | web | JUNIOR | 멱등성과 멱등 키 (중복 요청 방지) | 등록 · <https://www.rfc-editor.org/rfc/rfc9110.html> |
| BE21 | web | JUNIOR | 외부 호출 타임아웃 (연결·읽기) | 등록 · <https://docs.spring.io/spring-boot/reference/io/rest-client.html> |
| AI1 | ai | BEGINNER | LLM이 답을 만드는 방식 (다음 토큰 예측) | 신규 · <https://developers.google.com/machine-learning/crash-course/llm/transformers> |
| AI10 | ai | JUNIOR | 구조화 출력 (JSON Schema로 형식 강제) | 신규 · <https://platform.claude.com/docs/en/build-with-claude/structured-outputs> |
| AI11 | ai | JUNIOR | 도구 호출 (Function Calling) | 신규 · <https://platform.claude.com/docs/en/agents-and-tools/tool-use/overview> |
| AI18 | ai | JUNIOR | 임베딩과 코사인 유사도 | 신규 · <https://developers.google.com/machine-learning/crash-course/embeddings> |
| AI19 | ai | JUNIOR | 벡터 DB와 유사도 검색 (pgvector) | 신규 · <https://github.com/pgvector/pgvector> |
| AI2 | ai | BEGINNER | 토큰과 토큰화 | 신규 · <https://huggingface.co/docs/transformers/tokenizer_summary> |
| AI21 | ai | JUNIOR | RAG (검색 증강 생성) | 신규 · <https://arxiv.org/abs/2005.11401> |
| AI28 | ai | JUNIOR | AI 에이전트 루프 (생각·도구 실행·관찰) | 신규 · <https://arxiv.org/abs/2210.03629> |
| AI3 | ai | BEGINNER | 컨텍스트 윈도우와 한도 관리 | 신규 · <https://platform.claude.com/docs/en/build-with-claude/context-windows> |
| AI31 | ai | JUNIOR | MCP (모델과 도구를 잇는 표준) | 신규 · <https://modelcontextprotocol.io/docs/learn/architecture> |
| AI34 | ai | JUNIOR | LLM 평가셋 만들기 (골든셋·성공 기준) | 신규 · <https://platform.claude.com/docs/en/test-and-evaluate/develop-tests> |
| AI5 | ai | BEGINNER | 환각 (그럴듯한 오답)과 줄이는 방법 | 신규 · <https://platform.claude.com/docs/en/test-and-evaluate/strengthen-guardrails/reduce-hallucinations> |
| AI6 | ai | BEGINNER | LLM API 호출 구조 (역할별 메시지·무상태) | 신규 · <https://platform.claude.com/docs/en/build-with-claude/working-with-messages> |
| AI8 | ai | BEGINNER | 프롬프트 작성 기본 (지시·맥락·예시·형식) | 신규 · <https://platform.claude.com/docs/en/build-with-claude/prompt-engineering/overview> |
| CS1 | cs | JUNIOR | CPU 스케줄링 (FCFS·SJF·라운드 로빈·MLFQ) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-sched.pdf> |
| CS11 | cs | JUNIOR | 페이지 교체 알고리즘 (FIFO·LRU·LFU)과 스레싱 | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/vm-beyondphys-policy.pdf> |
| CS13 | cs | JUNIOR | 캐시 메모리와 참조 지역성 (메모리 계층) | 신규 · <https://diveintosystems.org/book/C11-MemHierarchy/index.html> |
| CS2 | cs | JUNIOR | 컨텍스트 스위칭과 PCB | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-mechanisms.pdf> |
| CS23 | cs | BEGINNER | 완전 탐색 (브루트 포스·순열·조합) | 신규 · <https://docs.python.org/3/library/itertools.html> |
| CS3 | cs | JUNIOR | 뮤텍스와 세마포어 (임계 구역) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/threads-sema.pdf> |
| CS6 | cs | JUNIOR | 동기·비동기와 블로킹·논블로킹 | 신규 · <https://nodejs.org/learn/asynchronous-work/overview-of-blocking-vs-non-blocking> |
| CS7 | cs | JUNIOR | 시스템 콜과 커널 모드·유저 모드 | 신규 · <https://man7.org/linux/man-pages/man2/syscalls.2.html> |
| CS9 | cs | JUNIOR | 가상 메모리와 요구 페이징 (페이지 폴트) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/vm-beyondphys.pdf> |
| BE14 | database | JUNIOR | 캐싱 전략 (Cache-Aside·Write-Through·무효화) | 신규 · <https://learn.microsoft.com/en-us/azure/architecture/patterns/cache-aside> |
| DB22 | database | JUNIOR | 윈도우 함수 (ROW_NUMBER·RANK·LAG) | 신규 · <https://www.postgresql.org/docs/current/tutorial-window.html> |
| BE18 | design | JUNIOR | 메시지 큐와 비동기 연동 | 신규 · <https://www.rabbitmq.com/tutorials> |
| BE19 | design | JUNIOR | Kafka 핵심 (토픽·파티션·컨슈머 그룹) | 신규 · <https://kafka.apache.org/documentation/> |
| CS24 | design | JUNIOR | SOLID 원칙 | 신규 · <https://blog.cleancoder.com/uncle-bob/2020/10/18/Solid-Relevance.html> |
| CS25 | design | JUNIOR | 응집도와 결합도 | 신규 · <https://swebokwiki.org/Chapter_2:_Software_Design> |
| CS63 | design | JUNIOR | 모놀리식과 마이크로서비스 (MSA) | 신규 · <https://martinfowler.com/articles/microservices.html> |
| OPS20 | devops | JUNIOR | 관측 가능성 (메트릭·로그·트레이스) | 신규 · <https://opentelemetry.io/docs/concepts/observability-primer/> |
| FE37 | react | JUNIOR | 서버 상태 관리 (TanStack Query 캐시·무효화) | 신규 · <https://tanstack.com/query/latest/docs/framework/react/overview> |
| AI40 | security | JUNIOR | 프롬프트 인젝션 (직접·간접) | 신규 · <https://genai.owasp.org/llmrisk/llm01-prompt-injection/> |
| OPS24 | security | BEGINNER | OWASP Top 10으로 보는 웹 위험 | 신규 · <https://top10.owasp.org/2025/> |
| OPS25 | security | JUNIOR | 접근 제어 취약점과 객체 권한 확인 (IDOR) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Insecure_Direct_Object_Reference_Prevention_Cheat_Sheet.html> |
| OPS26 | security | JUNIOR | 입력 검증과 인젝션 방어 원리 (명령어·경로·쿼리) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Injection_Prevention_Cheat_Sheet.html> |
| OPS28 | security | JUNIOR | 대칭키와 비대칭키 암호화 | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html> |
| BE8 | spring | JUNIOR | 서블릿 컨테이너와 톰캣 요청 스레드 (WAS·웹 서버) | 신규 · <https://tomcat.apache.org/tomcat-10.1-doc/config/http.html> |
| CS28 | testing | JUNIOR | 테스트 주도 개발 (TDD: Red·Green·Refactor) | 신규 · <https://martinfowler.com/bliki/TestDrivenDevelopment.html> |
| AI57 | tooling | JUNIOR | 코딩 에이전트에게 맥락 주기 (컨텍스트 엔지니어링·규칙 파일) | 신규 · <https://agents.md/> |
| AI58 | tooling | JUNIOR | 스펙 먼저 쓰고 AI에게 맡기기 (작업 나누기·완료 기준) | 신규 · <https://github.com/github/spec-kit> |
| FE21 | web | JUNIOR | Core Web Vitals (LCP·INP·CLS) | 신규 · <https://web.dev/articles/vitals> |
| FE22 | web | JUNIOR | 렌더링 방식 비교 (CSR·SSR·SSG·ISR) | 신규 · <https://web.dev/articles/rendering-on-the-web> |
| OPS7 | web | BEGINNER | 웹 서버와 WAS의 차이 | 신규 · <https://tomcat.apache.org/tomcat-11.0-doc/proxy-howto.html> |
| BE15 | database | SENIOR | 캐시 스탬피드·관통·핫키 | 수동 · <https://aws.amazon.com/builders-library/caching-challenges-and-strategies/> |
| DB30 | database | BEGINNER | NoSQL 종류와 RDB 선택 기준 | 수동 · <https://aws.amazon.com/nosql/> |
| DB36 | database | JUNIOR | Redis 자료구조 (Hash·Set·Sorted Set) | 수동 · <https://redis.io/docs/latest/develop/data-types/> |
| BE28 | design | JUNIOR | 기술 선택 근거 남기기 (트레이드오프·ADR) | 수동 · <https://docs.aws.amazon.com/prescriptive-guidance/latest/architectural-decision-records/adr-process.html> |

## 2차 (91장)

| ID | 분류 | 난이도 | 카드 | 출처 |
|---|---|---|---|---|
| CS5 | cs | JUNIOR | 스레드 안전 (thread-safe)과 재진입성 | 등록 · <https://docs.oracle.com/javase/tutorial/essential/concurrency/syncmeth.html> |
| OPS4 | cs | JUNIOR | IP 주소와 서브넷 (CIDR) | 등록 · <https://www.rfc-editor.org/info/rfc4632/> |
| FE13 | css | BEGINNER | CSS 단위 (px·em·rem·%) | 등록 · <https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Values_and_units> |
| DB11 | database | SENIOR | InnoDB 락의 범위 (레코드·갭·넥스트 키·의도 락) | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-locking.html> |
| DB15 | database | JUNIOR | 복제와 읽기 분산 (복제 지연) | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/replication.html> |
| OPS12 | devops | BEGINNER | 가상 머신과 컨테이너의 차이 | 등록 · <https://docs.docker.com/learn/content/what-is-a-container/> |
| BE35 | java | BEGINNER | 값에 의한 호출 (자바의 인자 전달) | 등록 · <https://docs.oracle.com/javase/tutorial/java/javaOO/arguments.html> |
| FE23 | react | JUNIOR | 하이드레이션과 불일치 오류 | 등록 · <https://react.dev/reference/react-dom/client/hydrateRoot> |
| FE34 | react | JUNIOR | 리렌더링이 일어나는 조건과 React.memo | 등록 · <https://react.dev/reference/react/memo> |
| FE35 | react | JUNIOR | 상태 스냅샷과 배칭 (setState가 바로 안 바뀌는 이유) | 등록 · <https://react.dev/learn/state-as-a-snapshot> |
| OPS29 | security | JUNIOR | 인증서와 인증 기관 (신뢰 사슬·만료) | 등록 · <https://www.rfc-editor.org/info/rfc5280/> |
| FE24 | web | BEGINNER | SPA와 클라이언트 라우팅 (History API) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/API/History_API> |
| AI13 | ai | JUNIOR | 모델 고르기 (품질·비용·속도 비교) | 신규 · <https://platform.claude.com/docs/en/about-claude/models/choosing-a-model> |
| AI14 | ai | JUNIOR | LLM 비용 계산과 줄이기 | 신규 · <https://platform.claude.com/docs/en/build-with-claude/token-counting> |
| AI45 | ai | JUNIOR | 파인튜닝·RAG·프롬프트 중 고르기 | 신규 · <https://huggingface.co/docs/transformers/training> |
| AI51 | ai | BEGINNER | 학습·검증·테스트 데이터 나누기와 누수 | 신규 · <https://developers.google.com/machine-learning/crash-course/overfitting/dividing-datasets> |
| AI52 | ai | BEGINNER | 과적합과 정칙화 (L1·L2·조기 종료) | 신규 · <https://developers.google.com/machine-learning/crash-course/overfitting/overfitting> |
| AI53 | ai | BEGINNER | 정밀도·재현율·F1 | 신규 · <https://developers.google.com/machine-learning/crash-course/classification/accuracy-precision-recall> |
| CS10 | cs | JUNIOR | 페이징과 세그멘테이션 | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/vm-paging.pdf> |
| CS12 | cs | JUNIOR | 메모리 단편화와 연속 할당 (최초·최적·최악 적합) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/vm-freespace.pdf> |
| CS21 | cs | JUNIOR | 힙과 우선순위 큐 | 신규 · <https://xlinux.nist.gov/dads/HTML/heap.html> |
| CS8 | cs | JUNIOR | 인터럽트 (하드웨어·소프트웨어) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/file-devices.pdf> |
| FE15 | css | BEGINNER | 유틸리티 우선 CSS (Tailwind) | 신규 · <https://tailwindcss.com/docs/styling-with-utility-classes> |
| FE16 | css | JUNIOR | 스타일 범위 나누기 (CSS 모듈·CSS-in-JS) | 신규 · <https://nextjs.org/docs/app/getting-started/css> |
| FE45 | css | JUNIOR | 디자인 시스템과 헤드리스 컴포넌트 (토큰·Storybook) | 신규 · <https://storybook.js.org/docs> |
| DB43 | data | BEGINNER | ETL과 ELT | 신규 · <https://learn.microsoft.com/en-us/azure/architecture/data-guide/relational-data/etl> |
| DB44 | data | JUNIOR | 배치 처리와 스트리밍 처리 | 신규 · <https://spark.apache.org/docs/latest/structured-streaming-programming-guide.html> |
| DB45 | data | JUNIOR | 워크플로 오케스트레이션과 DAG (Airflow) | 신규 · <https://airflow.apache.org/docs/apache-airflow/stable/core-concepts/dags.html> |
| DB46 | data | JUNIOR | 멱등한 파이프라인과 백필 | 신규 · <https://airflow.apache.org/docs/apache-airflow/stable/core-concepts/backfill.html> |
| DB47 | data | JUNIOR | 데이터 웨어하우스·레이크·레이크하우스 | 신규 · <https://cloud.google.com/learn/what-is-a-data-lakehouse> |
| DB48 | data | JUNIOR | 차원 모델링 (팩트·차원·스타 스키마) | 신규 · <https://learn.microsoft.com/en-us/power-bi/guidance/star-schema> |
| DB51 | data | JUNIOR | 변경 데이터 캡처 (CDC) | 신규 · <https://debezium.io/documentation/reference/stable/> |
| DB54 | data | JUNIOR | Spark 지연 실행과 파티션 | 신규 · <https://spark.apache.org/docs/latest/rdd-programming-guide.html> |
| DB58 | data | JUNIOR | 데이터 품질 검증 (정합성·완전성·최신성) | 신규 · <https://docs.getdbt.com/docs/build/data-tests> |
| DB62 | data | BEGINNER | pandas DataFrame 기초 | 신규 · <https://pandas.pydata.org/docs/user_guide/dsintro.html> |
| DB64 | data | BEGINNER | 기술 통계 (평균·중앙값·분산) | 신규 · <https://www.itl.nist.gov/div898/handbook/eda/section3/eda351.htm> |
| DB65 | data | JUNIOR | 가설 검정과 p-value | 신규 · <https://www.itl.nist.gov/div898/handbook/prc/section1/prc131.htm> |
| DB66 | data | JUNIOR | A/B 테스트 설계 (표본 크기·검정력) | 신규 · <https://www.itl.nist.gov/div898/handbook/prc/section2/prc242.htm> |
| DB67 | data | JUNIOR | 제품 지표 설계 (KPI·가드레일) | 신규 · <https://docs.getdbt.com/docs/build/about-metricflow> |
| DB71 | data | BEGINNER | 대시보드와 차트 고르기 | 신규 · <https://matplotlib.org/stable/users/explain/quick_start.html> |
| DB17 | database | JUNIOR | 테이블 파티셔닝과 프루닝 | 신규 · <https://www.postgresql.org/docs/current/ddl-partitioning.html> |
| DB19 | database | JUNIOR | 백업과 시점 복구 (PITR·RPO·RTO) | 신규 · <https://www.postgresql.org/docs/current/continuous-archiving.html> |
| DB23 | database | JUNIOR | CTE와 재귀 쿼리 (WITH) | 신규 · <https://www.postgresql.org/docs/current/queries-with.html> |
| DB24 | database | BEGINNER | NULL과 3값 논리 | 신규 · <https://www.postgresql.org/docs/current/functions-comparison.html> |
| DB29 | database | JUNIOR | OLTP와 OLAP (행 저장·열 저장) | 신규 · <https://learn.microsoft.com/en-us/azure/architecture/data-guide/relational-data/online-analytical-processing> |
| DB5 | database | JUNIOR | 옵티마이저와 통계 정보 (비용·카디널리티) | 신규 · <https://www.postgresql.org/docs/current/planner-stats.html> |
| CS26 | design | JUNIOR | 함수형 프로그래밍과 순수 함수 (OOP와 비교) | 신규 · <https://docs.python.org/3/howto/functional.html> |
| OPS1 | devops | BEGINNER | 리눅스 파일 권한과 소유자 (chmod·chown) | 신규 · <https://man7.org/linux/man-pages/man1/chmod.1.html> |
| OPS13 | devops | JUNIOR | 쿠버네티스 구조 (컨트롤 플레인·노드) | 신규 · <https://kubernetes.io/docs/concepts/overview/components/> |
| OPS14 | devops | JUNIOR | 파드와 디플로이먼트 (레플리카·롤링 업데이트) | 신규 · <https://kubernetes.io/docs/concepts/workloads/controllers/deployment/> |
| OPS15 | devops | JUNIOR | 쿠버네티스 서비스와 인그레스 | 신규 · <https://kubernetes.io/docs/concepts/services-networking/service/> |
| OPS16 | devops | JUNIOR | 코드형 인프라 (IaC)와 선언형 설정 | 신규 · <https://developer.hashicorp.com/terraform/intro> |
| OPS17 | devops | JUNIOR | Terraform 상태 파일과 plan·apply | 신규 · <https://developer.hashicorp.com/terraform/language/state> |
| OPS19 | devops | JUNIOR | GitOps (Git을 배포 기준으로) | 신규 · <https://opengitops.dev/> |
| OPS2 | devops | JUNIOR | 리눅스 서비스와 로그 보기 (systemd·journalctl) | 신규 · <https://www.freedesktop.org/software/systemd/man/latest/systemctl.html> |
| OPS21 | devops | JUNIOR | Prometheus 메트릭 종류 (카운터·게이지·히스토그램) | 신규 · <https://prometheus.io/docs/concepts/metric_types/> |
| OPS23 | devops | JUNIOR | 장애 대응과 포스트모템 (MTTR·근본 원인) | 신규 · <https://sre.google/sre-book/postmortem-culture/> |
| OPS3 | devops | JUNIOR | 셸 스크립트 자동화 (변수·종료 코드·파이프) | 신규 · <https://man7.org/linux/man-pages/man1/bash.1.html> |
| OPS9 | devops | BEGINNER | IaaS·PaaS·SaaS (클라우드 서비스 모델) | 신규 · <https://csrc.nist.gov/pubs/sp/800/145/final> |
| BE30 | javascript | JUNIOR | Node.js 서버와 미들웨어 (Express) | 신규 · <https://expressjs.com/en/guide/using-middleware.html> |
| FE38 | react | JUNIOR | 전역 상태 관리와 단방향 흐름 (Redux·Zustand) | 신규 · <https://redux.js.org/tutorials/fundamentals/part-1-overview> |
| FE42 | react | JUNIOR | Next.js App Router (파일 기반 라우팅·레이아웃) | 신규 · <https://nextjs.org/docs/app/getting-started/layouts-and-pages> |
| OPS27 | security | JUNIOR | 보안 설정 오류와 클라우드 설정 점검 (CSPM) | 신규 · <https://top10.owasp.org/2025/A02_2025-Security_Misconfiguration/> |
| OPS30 | security | JUNIOR | 취약점 관리 (CVE·CVSS·조치 우선순위) | 신규 · <https://www.first.org/cvss/v4.0/specification-document> |
| OPS31 | security | JUNIOR | SAST·DAST·SCA (개발 단계 보안 검사) | 신규 · <https://owasp.org/projects/devsecops-guideline> |
| OPS32 | security | JUNIOR | 방화벽·IDS·IPS·WAF의 차이 | 신규 · <https://csrc.nist.gov/pubs/sp/800/94/final> |
| OPS33 | security | JUNIOR | SIEM과 보안 이벤트 분석 (탐지 규칙·오탐) | 신규 · <https://csrc.nist.gov/pubs/sp/800/92/final> |
| OPS34 | security | JUNIOR | 보안 로그와 감사 로그 (무엇을 남기고 가릴지) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html> |
| OPS35 | security | BEGINNER | 개인정보 보호법 기초 (동의·최소 수집·파기) | 신규 · <https://www.law.go.kr/법령/개인정보보호법> |
| OPS36 | security | JUNIOR | 개인정보 안전성 확보 조치 (접근 권한·접속 기록·암호화) | 신규 · <https://www.law.go.kr/행정규칙/개인정보의안전성확보조치기준> |
| OPS37 | security | JUNIOR | ISMS-P 인증 (관리 체계와 증적) | 신규 · <https://isms.kisa.or.kr/> |
| BE22 | spring | SENIOR | 서킷 브레이커와 장애 격리 (폴백) | 신규 · <https://resilience4j.readme.io/docs/circuitbreaker> |
| CS29 | testing | BEGINNER | 회귀 테스트와 확인 테스트 | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| CS30 | testing | BEGINNER | 테스트 케이스 설계 (전제·단계·기대 결과·추적성) | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| CS31 | testing | JUNIOR | API 테스트 자동화 (상태 코드·스키마·시나리오) | 신규 · <https://playwright.dev/docs/api-testing> |
| FE19 | tooling | JUNIOR | 프론트엔드 컴포넌트 테스트 (Testing Library) | 신규 · <https://testing-library.com/docs/guiding-principles> |
| FE25 | tooling | JUNIOR | 번들러와 트리 셰이킹 | 신규 · <https://webpack.js.org/guides/tree-shaking/> |
| FE28 | tooling | JUNIOR | 프론트엔드 에러 모니터링 (Sentry·소스맵) | 신규 · <https://docs.sentry.io/platforms/javascript/guides/react/> |
| BE29 | web | JUNIOR | FastAPI 기본 (타입 힌트·Pydantic·의존성) | 신규 · <https://fastapi.tiangolo.com/tutorial/dependencies/> |
| FE20 | web | JUNIOR | 리플로우와 리페인트 줄이기 | 신규 · <https://web.dev/articles/avoid-large-complex-layouts-and-layout-thrashing> |
| FE27 | web | JUNIOR | 이미지 최적화 (크기·포맷·지연 로딩) | 신규 · <https://web.dev/learn/performance/image-performance> |
| FE29 | web | JUNIOR | 검색 엔진 최적화 (사이트맵·robots·구조화 데이터) | 신규 · <https://developers.google.com/search/docs/fundamentals/seo-starter-guide> |
| DB41 | database | JUNIOR | 역색인과 전문 검색 (Elasticsearch) | 수동 · <https://www.elastic.co/docs/solutions/search/full-text> |
| BE25 | design | JUNIOR | 확장성 (스케일 업·아웃, 무상태, 단일 장애 지점) | 수동 · <https://docs.aws.amazon.com/wellarchitected/latest/reliability-pillar/welcome.html> |
| OPS10 | devops | BEGINNER | 클라우드 공동 책임 모델 | 수동 · <https://aws.amazon.com/compliance/shared-responsibility-model/> |
| OPS11 | devops | JUNIOR | IAM 사용자·역할·정책 (최소 권한) | 수동 · <https://docs.aws.amazon.com/IAM/latest/UserGuide/access_policies.html> |
| OPS22 | devops | JUNIOR | 중앙 로그 수집 (ELK·Loki) | 수동 · <https://grafana.com/docs/loki/latest/get-started/overview/> |
| OPS5 | devops | JUNIOR | VPC와 퍼블릭·프라이빗 서브넷 | 수동 · <https://docs.aws.amazon.com/vpc/latest/userguide/configure-subnets.html> |
| OPS6 | devops | JUNIOR | 보안 그룹과 방화벽 규칙 (인바운드·아웃바운드) | 수동 · <https://docs.aws.amazon.com/vpc/latest/userguide/vpc-security-groups.html> |
| OPS8 | devops | BEGINNER | 객체 스토리지 (S3·버킷·키) | 수동 · <https://docs.aws.amazon.com/AmazonS3/latest/userguide/Welcome.html> |
| CS32 | testing | JUNIOR | 성능 테스트 종류 (부하·스트레스·스파이크·내구) | 수동 · <https://grafana.com/docs/k6/latest/testing-guides/test-types/> |

## 3차 (163장)

| ID | 분류 | 난이도 | 카드 | 출처 |
|---|---|---|---|---|
| AI12 | ai | JUNIOR | 대화 기록과 메모리 (단기·장기) | 등록 · <https://docs.spring.io/spring-ai/reference/memory/chat-memory.html> |
| AI25 | ai | JUNIOR | 문서 파싱과 적재 파이프라인 (PDF·OCR·표) | 등록 · <https://docs.spring.io/spring-ai/reference/rag/etl/index.html> |
| AI39 | ai | JUNIOR | 가드레일 (입력·출력 검사) | 등록 · <https://docs.spring.io/spring-ai/reference/advisors/index.html> |
| CS42 | cs | SENIOR | TCP 흐름 제어와 혼잡 제어 (슬라이딩 윈도우) | 등록 · <https://www.rfc-editor.org/rfc/rfc5681.html> |
| CS43 | cs | BEGINNER | IP 주소 (공인·사설, IPv4·IPv6) | 등록 · <https://www.rfc-editor.org/rfc/rfc1918.html> |
| CS45 | cs | JUNIOR | MAC 주소와 ARP | 등록 · <https://www.rfc-editor.org/rfc/rfc826.html> |
| FE14 | css | JUNIOR | display와 블록 서식 맥락 (마진 겹침) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_display/Block_formatting_context> |
| FE17 | css | JUNIOR | CSS 트랜지션과 애니메이션 (transform) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_transitions/Using_CSS_transitions> |
| DB13 | database | SENIOR | DB 데드락 진단과 재시도 | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-deadlocks.html> |
| DB9 | database | SENIOR | Undo 로그와 Redo 로그 (WAL) | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-redo-log.html> |
| OPS45 | devops | JUNIOR | 컨테이너 이미지 레이어와 레지스트리 | 등록 · <https://docs.docker.com/learn/content/how-image-layers-and-the-build-cache-work/> |
| BE31 | java | SENIOR | ConcurrentHashMap과 원자 변수 (CAS) | 등록 · <https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html> |
| BE32 | java | SENIOR | ThreadLocal | 등록 · <https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/ThreadLocal.html> |
| BE33 | java | JUNIOR | 리플렉션 | 등록 · <https://docs.oracle.com/javase/tutorial/reflect/index.html> |
| BE34 | java | BEGINNER | 원시 타입과 래퍼 타입 (오토박싱) | 등록 · <https://docs.oracle.com/javase/tutorial/java/data/autoboxing.html> |
| BE36 | java | JUNIOR | 빌더 패턴 (@Builder) | 등록 · <https://projectlombok.org/features/Builder> |
| FE7 | javascript | JUNIOR | Promise 병렬 처리 (Promise.all·allSettled·race) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Promise/all> |
| FE8 | javascript | SENIOR | 가비지 컬렉션과 메모리 누수 (타이머·리스너 정리) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Memory_management> |
| BE42 | jpa | SENIOR | OSIV (Open Session In View) | 등록 · <https://docs.spring.io/spring-boot/reference/data/sql.html> |
| BE44 | jpa | JUNIOR | @Query·JPQL과 벌크 연산 | 등록 · <https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html> |
| BE45 | jpa | JUNIOR | QueryDSL (타입 안전 동적 쿼리) | 등록 · <https://docs.spring.io/spring-data/jpa/reference/repositories/core-extensions.html> |
| BE47 | jpa | BEGINNER | DTO와 엔티티 분리 | 등록 · <https://docs.spring.io/spring-data/jpa/reference/repositories/projections.html> |
| FE39 | react | JUNIOR | 낙관적 업데이트 (useOptimistic) | 등록 · <https://react.dev/reference/react/useOptimistic> |
| FE40 | react | JUNIOR | useLayoutEffect와 useEffect의 차이 | 등록 · <https://react.dev/reference/react/useLayoutEffect> |
| FE41 | react | JUNIOR | 에러 바운더리 (화면 일부만 실패시키기) | 등록 · <https://react.dev/reference/react/Component> |
| AI7 | spring | JUNIOR | Spring AI ChatClient로 LLM 붙이기 | 등록 · <https://docs.spring.io/spring-ai/reference/chatclient/index.html> |
| BE38 | spring | JUNIOR | 스프링 배치 (Job·Step·청크) | 등록 · <https://docs.spring.io/spring-batch/reference/> |
| BE39 | spring | JUNIOR | 세션 저장소 공유 (Spring Session·다중 서버) | 등록 · <https://docs.spring.io/spring-session/reference/> |
| BE40 | spring | SENIOR | API 게이트웨이 | 등록 · <https://docs.spring.io/spring-cloud-gateway/reference/> |
| BE41 | spring | JUNIOR | 테스트 격리 (롤백·데이터 초기화) | 등록 · <https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/tx.html> |
| BE57 | web | JUNIOR | 웹훅 받기와 서명 검증 | 등록 · <https://docs.github.com/en/webhooks/using-webhooks/validating-webhook-deliveries> |
| FE30 | web | JUNIOR | CDN과 정적 자원 배포 | 등록 · <https://developer.mozilla.org/en-US/docs/Glossary/CDN> |
| FE31 | web | JUNIOR | 무한 스크롤과 목록 가상화 (IntersectionObserver) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/API/Intersection_Observer_API> |
| FE66 | web | JUNIOR | 데이터 시각화 (SVG와 Canvas) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/API/Canvas_API> |
| AI15 | ai | JUNIOR | LLM 응답 지연 (첫 토큰 시간·전체 시간) | 신규 · <https://platform.claude.com/docs/en/test-and-evaluate/strengthen-guardrails/reduce-latency> |
| AI22 | ai | JUNIOR | 문서 청킹 (나누는 크기와 겹침) | 신규 · <https://www.anthropic.com/research/contextual-retrieval> |
| AI24 | ai | SENIOR | 리랭킹 (재순위) | 신규 · <https://www.sbert.net/examples/sentence_transformer/applications/retrieve_rerank/README.html> |
| AI26 | ai | JUNIOR | 근거 인용 (답변에 출처 붙이기) | 신규 · <https://platform.claude.com/docs/en/build-with-claude/citations> |
| AI29 | ai | JUNIOR | 워크플로와 에이전트 고르기 | 신규 · <https://www.anthropic.com/research/building-effective-agents> |
| AI32 | ai | JUNIOR | 사람 승인 단계 (Human-in-the-loop) | 신규 · <https://docs.langchain.com/oss/python/langchain/human-in-the-loop> |
| AI35 | ai | SENIOR | LLM 심판 평가 (LLM-as-a-judge)와 편향 | 신규 · <https://arxiv.org/abs/2306.05685> |
| AI36 | ai | SENIOR | RAG 평가 (검색 품질·충실도) | 신규 · <https://arxiv.org/abs/2309.15217> |
| AI37 | ai | JUNIOR | 프롬프트 버전 관리와 회귀 확인 | 신규 · <https://www.anthropic.com/research/demystifying-evals-for-ai-agents> |
| AI38 | ai | JUNIOR | LLM 호출 추적 (트레이싱·관측) | 신규 · <https://opentelemetry.io/docs/specs/semconv/gen-ai/> |
| AI4 | ai | BEGINNER | temperature와 top-p (출력 무작위성) | 신규 · <https://huggingface.co/docs/transformers/generation_strategies> |
| AI46 | ai | SENIOR | LoRA (적은 파라미터로 파인튜닝) | 신규 · <https://arxiv.org/abs/2106.09685> |
| AI48 | ai | SENIOR | 모델 서빙 (추론 서버·배치 처리) | 신규 · <https://docs.vllm.ai/en/latest/> |
| AI49 | ai | JUNIOR | 로컬 LLM과 온프레미스 (폐쇄망) | 신규 · <https://github.com/ollama/ollama> |
| AI50 | ai | JUNIOR | 멀티모달 입력 (이미지·문서 이해) | 신규 · <https://platform.claude.com/docs/en/build-with-claude/vision> |
| AI54 | ai | JUNIOR | 손실 함수와 경사하강법 | 신규 · <https://developers.google.com/machine-learning/crash-course/linear-regression/gradient-descent> |
| AI55 | ai | JUNIOR | 신경망·활성화 함수·역전파 | 신규 · <https://developers.google.com/machine-learning/crash-course/neural-networks/activation-functions> |
| AI56 | ai | SENIOR | 트랜스포머와 어텐션 | 신규 · <https://arxiv.org/abs/1706.03762> |
| CS33 | cs | BEGINNER | 프로세스 상태와 생명주기 (생성·준비·실행·대기·종료) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-intro.pdf> |
| CS34 | cs | BEGINNER | 프로세스 메모리 구조 (코드·데이터·힙·스택) | 신규 · <https://diveintosystems.org/book/C13-OS/processes.html> |
| CS36 | cs | BEGINNER | 동시성과 병렬성 | 신규 · <https://go.dev/blog/waza-talk> |
| CS37 | cs | JUNIOR | IPC 프로세스 간 통신 (파이프·공유 메모리·메시지 큐·소켓) | 신규 · <https://diveintosystems.org/book/C13-OS/ipc.html> |
| CS38 | cs | SENIOR | TLB와 논리·물리 주소 변환 (MMU) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/vm-tlbs.pdf> |
| CS39 | cs | JUNIOR | 파일 시스템과 inode | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/file-implementation.pdf> |
| CS40 | cs | BEGINNER | 컴파일러와 인터프리터 (JIT 포함) | 신규 · <https://craftinginterpreters.com/a-map-of-the-territory.html> |
| CS46 | cs | JUNIOR | 라우팅과 라우터 (라우팅 테이블) | 신규 · <https://book.systemsapproach.org/internetworking/routing.html> |
| CS47 | cs | JUNIOR | 포트와 소켓 (소켓 통신) | 신규 · <https://docs.python.org/3/howto/sockets.html> |
| CS49 | cs | SENIOR | 균형 이진 탐색 트리 (AVL·레드블랙) | 신규 · <https://xlinux.nist.gov/dads/HTML/redblack.html> |
| CS50 | cs | JUNIOR | 해시 충돌 해결 (체이닝·개방 주소법·리해싱) | 신규 · <https://opendatastructures.org/ods-java/5_Hash_Tables.html> |
| CS51 | cs | SENIOR | 트라이 (Trie) | 신규 · <https://xlinux.nist.gov/dads/HTML/trie.html> |
| CS52 | cs | BEGINNER | 트리 순회 (전위·중위·후위) | 신규 · <https://opendatastructures.org/ods-java/6_1_BinaryTree_Basic_Binary.html> |
| CS53 | cs | JUNIOR | 힙 정렬·계수 정렬과 안정 정렬 | 신규 · <https://xlinux.nist.gov/dads/HTML/stable.html> |
| CS54 | cs | JUNIOR | 백트래킹 (가지치기) | 신규 · <https://xlinux.nist.gov/dads/HTML/backtrack.html> |
| CS55 | cs | JUNIOR | 그리디 알고리즘 | 신규 · <https://xlinux.nist.gov/dads/HTML/greedyalgo.html> |
| CS56 | cs | JUNIOR | 분할 정복 | 신규 · <https://xlinux.nist.gov/dads/HTML/divideAndConquer.html> |
| CS57 | cs | SENIOR | 최단 경로 (다익스트라·벨만-포드·플로이드-워셜) | 신규 · <https://cp-algorithms.com/graph/dijkstra.html> |
| DB49 | data | JUNIOR | 데이터 마트와 메달리온 계층 | 신규 · <https://learn.microsoft.com/en-us/azure/databricks/lakehouse/medallion> |
| DB55 | data | SENIOR | Spark 셔플과 데이터 스큐 | 신규 · <https://spark.apache.org/docs/latest/sql-performance-tuning.html> |
| DB56 | data | JUNIOR | 열 지향 파일과 오픈 테이블 포맷 (Parquet·Iceberg) | 신규 · <https://iceberg.apache.org/docs/latest/evolution/> |
| DB57 | data | SENIOR | 데이터 레이크 파티셔닝과 작은 파일 병합 | 신규 · <https://iceberg.apache.org/docs/latest/maintenance/> |
| DB59 | data | JUNIOR | 데이터 카탈로그와 리니지 | 신규 · <https://openlineage.io/docs/> |
| DB60 | data | SENIOR | 스키마 변경과 데이터 계약 | 신규 · <https://docs.getdbt.com/docs/mesh/govern/model-contracts> |
| DB63 | data | BEGINNER | pandas groupby와 결측치 처리 | 신규 · <https://pandas.pydata.org/docs/user_guide/groupby.html> |
| DB68 | data | JUNIOR | 퍼널 분석과 전환율 | 신규 · <https://support.google.com/analytics/answer/9327974> |
| DB69 | data | JUNIOR | 코호트와 리텐션 분석 | 신규 · <https://support.google.com/analytics/answer/9670133> |
| DB70 | data | JUNIOR | 이벤트 로그 설계 | 신규 · <https://developers.google.com/analytics/devguides/collection/ga4/events> |
| BE53 | database | JUNIOR | PostgreSQL 특징 (MySQL과 비교) | 신규 · <https://www.postgresql.org/docs/current/mvcc-intro.html> |
| DB16 | database | SENIOR | 이중화와 장애 조치 (failover) | 신규 · <https://www.postgresql.org/docs/current/warm-standby.html> |
| DB25 | database | BEGINNER | CASE 조건 집계와 피벗 | 신규 · <https://www.postgresql.org/docs/current/functions-conditional.html> |
| DB26 | database | BEGINNER | SELECT 논리 처리 순서 (WHERE·HAVING) | 신규 · <https://www.postgresql.org/docs/current/sql-select.html> |
| DB27 | database | BEGINNER | 집합 연산자 (UNION·INTERSECT·EXCEPT) | 신규 · <https://www.postgresql.org/docs/current/queries-union.html> |
| DB28 | database | JUNIOR | 뷰와 머티리얼라이즈드 뷰 | 신규 · <https://www.postgresql.org/docs/current/rules-materializedviews.html> |
| DB3 | database | JUNIOR | 커버링 인덱스 (인덱스만으로 조회) | 신규 · <https://www.postgresql.org/docs/current/indexes-index-only-scans.html> |
| DB34 | database | SENIOR | PostgreSQL VACUUM과 죽은 튜플 | 신규 · <https://www.postgresql.org/docs/current/routine-vacuuming.html> |
| DB35 | database | JUNIOR | PostgreSQL JSONB와 GIN 인덱스 | 신규 · <https://www.postgresql.org/docs/current/datatype-json.html> |
| DB6 | database | SENIOR | 조인 알고리즘 (중첩 루프·해시·정렬 병합) | 신규 · <https://www.postgresql.org/docs/current/planner-optimizer.html> |
| BE55 | design | SENIOR | 메시지 중복·순서와 전달 보장 (at-least-once·DLQ) | 신규 · <https://docs.confluent.io/kafka/design/delivery-semantics.html> |
| BE56 | design | SENIOR | 트랜잭셔널 아웃박스 패턴 | 신규 · <https://debezium.io/documentation/reference/stable/transformations/outbox-event-router.html> |
| CS58 | design | JUNIOR | 상속보다 합성 (composition over inheritance) | 신규 · <https://martinfowler.com/bliki/DesignedInheritance.html> |
| CS59 | design | JUNIOR | 팩토리 패턴 (팩토리 메서드·추상 팩토리) | 신규 · <https://java-design-patterns.com/patterns/factory-method/> |
| CS60 | design | JUNIOR | 옵저버 패턴 | 신규 · <https://java-design-patterns.com/patterns/observer/> |
| CS61 | design | JUNIOR | 어댑터 패턴 | 신규 · <https://java-design-patterns.com/patterns/adapter/> |
| CS62 | design | JUNIOR | 리팩토링과 코드 스멜 (클린 코드) | 신규 · <https://martinfowler.com/bliki/CodeSmell.html> |
| CS66 | design | JUNIOR | 단일 장애점(SPOF)과 이중화·페일오버 | 신규 · <https://learn.microsoft.com/en-us/azure/well-architected/reliability/redundancy> |
| CS67 | design | BEGINNER | 애자일과 스크럼 (폭포수와 비교) | 신규 · <https://scrumguides.org/docs/scrumguide/v2020/2020-Scrum-Guide-Korean.pdf> |
| CS68 | design | JUNIOR | 처리량과 지연 시간 (TPS·p95·p99) | 신규 · <https://sre.google/sre-book/service-level-objectives/> |
| OPS38 | devops | BEGINNER | SSH 키 인증과 원격 접속 | 신규 · <https://man.openbsd.org/ssh-keygen> |
| OPS40 | devops | JUNIOR | Nginx 설정 읽기 (server·location·proxy_pass) | 신규 · <https://nginx.org/en/docs/beginners_guide.html> |
| OPS46 | devops | JUNIOR | 컨피그맵과 시크릿 (설정 분리) | 신규 · <https://kubernetes.io/docs/concepts/configuration/configmap/> |
| OPS47 | devops | JUNIOR | 쿠버네티스 프로브 (liveness·readiness·startup) | 신규 · <https://kubernetes.io/docs/concepts/workloads/pods/probes/> |
| OPS48 | devops | JUNIOR | 리소스 요청과 제한 (requests·limits) | 신규 · <https://kubernetes.io/docs/concepts/configuration/manage-resources-containers/> |
| OPS49 | devops | JUNIOR | 스케일 업·스케일 아웃과 오토스케일링 (HPA) | 신규 · <https://kubernetes.io/docs/concepts/workloads/autoscaling/horizontal-pod-autoscale/> |
| OPS50 | devops | JUNIOR | 헬름 차트 (템플릿·values) | 신규 · <https://helm.sh/docs/topics/charts/> |
| OPS51 | devops | JUNIOR | 구성 관리와 멱등성 (Ansible 플레이북) | 신규 · <https://docs.ansible.com/projects/ansible/latest/playbook_guide/playbooks_intro.html> |
| OPS52 | devops | JUNIOR | 카나리 배포와 점진적 전환 | 신규 · <https://argo-rollouts.readthedocs.io/en/stable/features/canary/> |
| OPS53 | devops | SENIOR | 롤백과 하위 호환 변경 (확장 후 축소) | 신규 · <https://martinfowler.com/bliki/ParallelChange.html> |
| OPS55 | devops | SENIOR | 분산 추적과 OpenTelemetry (trace·span) | 신규 · <https://opentelemetry.io/docs/concepts/signals/traces/> |
| OPS56 | devops | JUNIOR | 알림 설계 (증상 기준·알림 피로) | 신규 · <https://prometheus.io/docs/practices/alerting/> |
| OPS57 | devops | JUNIOR | 네 가지 골든 시그널 (지연·트래픽·오류·포화) | 신규 · <https://sre.google/sre-book/monitoring-distributed-systems/> |
| OPS58 | devops | JUNIOR | SLI·SLO와 오류 예산 | 신규 · <https://sre.google/sre-book/service-level-objectives/> |
| BE37 | java | JUNIOR | Kotlin 기본 (null 안전성·data class) | 신규 · <https://kotlinlang.org/docs/null-safety.html> |
| FE9 | javascript | JUNIOR | CommonJS와 ES 모듈의 차이 (require·import) | 신규 · <https://nodejs.org/api/esm.html> |
| BE43 | jpa | SENIOR | 컬렉션 fetch join과 페이징 (배치 크기) | 신규 · <https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html> |
| BE46 | jpa | JUNIOR | 소프트 삭제 (논리 삭제와 물리 삭제) | 신규 · <https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html> |
| FE44 | react | JUNIOR | 폼 상태와 스키마 검증 (React Hook Form·Zod) | 신규 · <https://zod.dev/> |
| FE70 | react | SENIOR | Next.js 캐싱과 재검증 | 신규 · <https://nextjs.org/docs/app/guides/incremental-static-regeneration> |
| AI41 | security | JUNIOR | LLM 출력을 믿지 않기 (출력 처리) | 신규 · <https://genai.owasp.org/llmrisk/llm052025-improper-output-handling/> |
| AI42 | security | JUNIOR | 에이전트의 과도한 권한 막기 | 신규 · <https://genai.owasp.org/llmrisk/llm062025-excessive-agency/> |
| AI43 | security | JUNIOR | LLM에 개인정보를 보내기 전에 (마스킹·동의) | 신규 · <https://genai.owasp.org/llmrisk/llm022025-sensitive-information-disclosure/> |
| AI59 | security | JUNIOR | 없는 패키지 추천 (패키지 환각·슬롭스쿼팅) | 신규 · <https://www.usenix.org/conference/usenixsecurity25/presentation/spracklen> |
| OPS61 | security | JUNIOR | SSRF (서버 측 요청 위조) 방어 | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Server_Side_Request_Forgery_Prevention_Cheat_Sheet.html> |
| OPS62 | security | JUNIOR | 오류 정보 노출과 안전한 실패 (fail closed) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Error_Handling_Cheat_Sheet.html> |
| OPS63 | security | JUNIOR | 소프트웨어 공급망 보안과 SBOM | 신규 · <https://top10.owasp.org/2025/A03_2025-Software_Supply_Chain_Failures/> |
| OPS64 | security | JUNIOR | 해시 함수와 무결성 확인 (SHA-256·체크섬) | 신규 · <https://csrc.nist.gov/pubs/fips/180-4/upd1/final> |
| OPS65 | security | JUNIOR | 디지털 서명 (서명과 검증) | 신규 · <https://csrc.nist.gov/pubs/fips/186-5/final> |
| OPS67 | security | JUNIOR | 컨테이너 이미지 보안 (스캔·비루트 실행) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Docker_Security_Cheat_Sheet.html> |
| OPS68 | security | JUNIOR | 침해 사고 대응 절차 | 신규 · <https://csrc.nist.gov/pubs/sp/800/61/r3/final> |
| OPS69 | security | JUNIOR | 다중 인증과 패스키 (MFA) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Multifactor_Authentication_Cheat_Sheet.html> |
| OPS70 | security | JUNIOR | 로그인 시도 제한과 계정 탈취 방어 | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Credential_Stuffing_Prevention_Cheat_Sheet.html> |
| OPS71 | security | JUNIOR | 역할 기반·속성 기반 권한 모델 (RBAC·ABAC) | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html> |
| OPS72 | security | JUNIOR | 개인정보 마스킹과 가명 처리 | 신규 · <https://www.law.go.kr/법령/개인정보보호법> |
| CS69 | testing | JUNIOR | 블랙박스와 화이트박스 테스트 (구문·분기 커버리지) | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| CS70 | testing | JUNIOR | 플레이키 테스트와 테스트 격리 | 신규 · <https://martinfowler.com/articles/nonDeterminism.html> |
| AI60 | tooling | JUNIOR | AI가 만든 코드와 오픈소스 라이선스 | 신규 · <https://choosealicense.com/> |
| FE26 | tooling | JUNIOR | 트랜스파일과 폴리필 (Babel) | 신규 · <https://babeljs.io/docs/> |
| FE32 | tooling | JUNIOR | 개발자 도구로 성능 병목 찾기 (Performance 패널) | 신규 · <https://developer.chrome.com/docs/devtools/performance> |
| FE46 | tooling | JUNIOR | 모노레포와 작업 캐시 (Turborepo) | 신규 · <https://turborepo.dev/docs> |
| FE63 | tooling | JUNIOR | API 모킹 (MSW) | 신규 · <https://mswjs.io/docs/> |
| OPS54 | tooling | JUNIOR | 브랜치 전략 (Git Flow·트렁크 기반) | 신규 · <https://trunkbaseddevelopment.com/> |
| FE68 | vue | JUNIOR | Options API와 Composition API | 신규 · <https://vuejs.org/guide/extras/composition-api-faq.html> |
| FE69 | vue | JUNIOR | nextTick과 DOM 갱신 시점 | 신규 · <https://vuejs.org/api/general.html> |
| BE58 | web | JUNIOR | gRPC와 Protocol Buffers | 신규 · <https://grpc.io/docs/what-is-grpc/core-concepts/> |
| FE64 | web | JUNIOR | 프론트엔드 폴더 구조 (기능 분할) | 신규 · <https://feature-sliced.design/docs/get-started/overview> |
| FE65 | web | JUNIOR | GraphQL 기초 (쿼리·오버페칭) | 신규 · <https://graphql.org/learn/> |
| FE67 | web | JUNIOR | 사용자 행동 이벤트 수집 (GA4) | 신규 · <https://developers.google.com/analytics/devguides/collection/ga4/events> |
| AI23 | ai | JUNIOR | 하이브리드 검색 (BM25 + 벡터) | 수동 · <https://www.elastic.co/docs/solutions/search/hybrid-search> |
| DB18 | database | SENIOR | 샤딩과 샤드 키 | 수동 · <https://www.mongodb.com/docs/manual/sharding/> |
| DB31 | database | SENIOR | CAP 이론과 최종 일관성 | 수동 · <https://docs.aws.amazon.com/whitepapers/latest/availability-and-beyond-improving-resilience/cap-theorem.html> |
| DB32 | database | JUNIOR | MongoDB 문서 모델링 (내장과 참조) | 수동 · <https://www.mongodb.com/docs/manual/data-modeling/concepts/embedding-vs-references/> |
| DB38 | database | JUNIOR | Redis 메모리 제거 정책 (maxmemory·LRU·LFU) | 수동 · <https://redis.io/docs/latest/develop/reference/eviction/> |
| DB39 | database | JUNIOR | Redis 영속성 (RDB·AOF) | 수동 · <https://redis.io/docs/latest/operate/oss_and_stack/management/persistence/> |
| DB40 | database | SENIOR | 분산 락 (Redis 락과 만료 위험) | 수동 · <https://redis.io/docs/latest/develop/clients/patterns/distributed-locks/> |
| DB42 | database | JUNIOR | 검색 분석기 (토크나이저·형태소 분석) | 수동 · <https://www.elastic.co/docs/manage-data/data-store/text-analysis> |
| OPS39 | devops | JUNIOR | 사설 IP와 NAT (NAT 게이트웨이) | 수동 · <https://docs.aws.amazon.com/vpc/latest/userguide/vpc-nat-gateway.html> |
| OPS41 | devops | JUNIOR | 리전·가용 영역과 고가용성 (이중화) | 수동 · <https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/using-regions-availability-zones.html> |
| OPS43 | devops | JUNIOR | 서버리스 함수 (Lambda·콜드 스타트) | 수동 · <https://docs.aws.amazon.com/lambda/latest/dg/welcome.html> |
| OPS44 | devops | JUNIOR | 클라우드 비용 최적화 (FinOps 기초) | 수동 · <https://docs.aws.amazon.com/wellarchitected/latest/framework/cost-optimization.html> |
| OPS66 | security | JUNIOR | 암호화 키 관리 (KMS·봉투 암호화·교체) | 수동 · <https://docs.aws.amazon.com/kms/latest/developerguide/overview.html> |
| BE59 | web | JUNIOR | 객체 저장소와 Presigned URL | 수동 · <https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html> |

## 4차 (83장)

| ID | 분류 | 난이도 | 카드 | 출처 |
|---|---|---|---|---|
| CS81 | cs | JUNIOR | Keep-Alive와 연결 재사용 | 등록 · <https://www.rfc-editor.org/rfc/rfc9112.html> |
| CS83 | cs | BEGINNER | DHCP 주소 자동 할당 | 등록 · <https://www.rfc-editor.org/rfc/rfc2131.html> |
| CS84 | cs | BEGINNER | 원형 큐와 덱 (Deque) | 등록 · <https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayDeque.html> |
| FE61 | css | JUNIOR | 컨테이너 쿼리와 부모 기준 반응형 | 등록 · <https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_containment/Container_queries> |
| DB10 | database | SENIOR | InnoDB 버퍼 풀 | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-buffer-pool.html> |
| DB20 | database | SENIOR | 온라인 스키마 변경 (DDL 락) | 등록 · <https://dev.mysql.com/doc/refman/8.4/en/innodb-online-ddl.html> |
| BE73 | java | SENIOR | 스레드 덤프·힙 덤프로 원인 찾기 | 등록 · <https://docs.oracle.com/en/java/javase/21/troubleshoot/diagnostic-tools.html> |
| FE11 | javascript | JUNIOR | 이터러블과 제너레이터 | 등록 · <https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Iterators_and_generators> |
| FE73 | react | SENIOR | useTransition으로 급하지 않은 갱신 미루기 | 등록 · <https://react.dev/reference/react/useTransition> |
| FE74 | react | SENIOR | React Compiler (자동 메모이제이션) | 등록 · <https://react.dev/learn/react-compiler/introduction> |
| BE66 | spring | SENIOR | WebFlux와 리액티브 스트림 | 등록 · <https://docs.spring.io/spring-framework/reference/web/webflux.html> |
| BE70 | web | JUNIOR | API 버전 관리와 하위 호환 | 등록 · <https://docs.spring.io/spring-framework/reference/web/webmvc-versioning.html> |
| FE71 | web | JUNIOR | 다국어 처리 (Intl·i18n) | 등록 · <https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Intl> |
| AI16 | ai | JUNIOR | 프롬프트 캐싱 | 신규 · <https://platform.claude.com/docs/en/build-with-claude/prompt-caching> |
| AI20 | ai | SENIOR | 근사 최근접 탐색 인덱스 (HNSW) | 신규 · <https://arxiv.org/abs/1603.09320> |
| AI27 | ai | SENIOR | 지식 그래프와 GraphRAG | 신규 · <https://microsoft.github.io/graphrag/> |
| AI30 | ai | SENIOR | 멀티 에이전트 (역할 나누기·위임) | 신규 · <https://docs.langchain.com/oss/python/langgraph/overview> |
| AI33 | ai | SENIOR | 에이전트 상태 저장과 재개 (체크포인트) | 신규 · <https://docs.langchain.com/oss/python/langgraph/persistence> |
| AI44 | ai | BEGINNER | AI 기본법과 생성물 표시 의무 | 신규 · <https://www.law.go.kr/법령/인공지능발전과신뢰기반조성등에관한기본법> |
| AI47 | ai | SENIOR | 양자화 (모델 가볍게 만들기) | 신규 · <https://huggingface.co/docs/transformers/quantization/overview> |
| AI9 | ai | JUNIOR | 단계적 추론 (Chain-of-Thought) | 신규 · <https://arxiv.org/abs/2201.11903> |
| CS71 | cs | SENIOR | 모니터와 조건 변수 | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/threads-cv.pdf> |
| CS72 | cs | JUNIOR | 기아 상태와 에이징 | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-sched-mlfq.pdf> |
| CS73 | cs | SENIOR | 데드락 회피와 은행원 알고리즘 (예방·회피·탐지·복구) | 신규 · <https://pages.cs.wisc.edu/~remzi/OSTEP/threads-bugs.pdf> |
| CS75 | cs | SENIOR | I/O 멀티플렉싱 (select·poll·epoll) | 신규 · <https://man7.org/linux/man-pages/man7/epoll.7.html> |
| CS76 | cs | BEGINNER | CPU 구조와 명령어 사이클 (인출·해독·실행) | 신규 · <https://diveintosystems.org/book/C5-Arch/index.html> |
| CS77 | cs | SENIOR | 명령어 파이프라이닝과 해저드 | 신규 · <https://diveintosystems.org/book/C5-Arch/pipelining.html> |
| CS78 | cs | BEGINNER | 2의 보수와 정수 오버플로 | 신규 · <https://diveintosystems.org/book/C4-Binary/signed.html> |
| CS79 | cs | BEGINNER | 부동소수점과 0.1 + 0.2 오차 | 신규 · <https://docs.python.org/3/tutorial/floatingpoint.html> |
| CS80 | cs | JUNIOR | 컴파일 과정 (전처리·컴파일·어셈블·링크) | 신규 · <https://gcc.gnu.org/onlinedocs/gcc/Overall-Options.html> |
| CS85 | cs | JUNIOR | 투 포인터와 슬라이딩 윈도우 | 신규 · <https://usaco.guide/silver/two-pointers> |
| CS86 | cs | BEGINNER | 누적 합 (구간 합) | 신규 · <https://usaco.guide/silver/prefix-sums> |
| CS87 | cs | SENIOR | 최소 신장 트리와 유니온 파인드 (크루스칼) | 신규 · <https://cp-algorithms.com/graph/mst_kruskal.html> |
| CS88 | cs | JUNIOR | 위상 정렬 | 신규 · <https://cp-algorithms.com/graph/topological-sort.html> |
| FE18 | css | BEGINNER | Sass 전처리기 (중첩·변수·믹스인) | 신규 · <https://sass-lang.com/guide/> |
| DB50 | data | SENIOR | 천천히 변하는 차원 (SCD) | 신규 · <https://docs.getdbt.com/docs/build/snapshots> |
| DB14 | database | SENIOR | 갱신 손실과 쓰기 왜곡 | 신규 · <https://www.postgresql.org/docs/current/transaction-iso.html> |
| DB21 | database | JUNIOR | 분산 환경의 ID 설계 (UUIDv7·순차 ID) | 신규 · <https://www.postgresql.org/docs/current/datatype-uuid.html> |
| BE68 | design | SENIOR | 사가와 분산 트랜잭션 | 신규 · <https://learn.microsoft.com/en-us/azure/architecture/patterns/saga> |
| BE69 | design | SENIOR | CQRS와 읽기 모델 분리 | 신규 · <https://learn.microsoft.com/en-us/azure/architecture/patterns/cqrs> |
| CS89 | design | SENIOR | 데코레이터·프록시 패턴 | 신규 · <https://java-design-patterns.com/patterns/decorator/> |
| CS91 | design | SENIOR | 이벤트 기반 아키텍처 | 신규 · <https://martinfowler.com/articles/201701-event-driven.html> |
| CS93 | design | SENIOR | 도메인 주도 설계 기초 (엔티티·값 객체·바운디드 컨텍스트) | 신규 · <https://martinfowler.com/bliki/DomainDrivenDesign.html> |
| CS94 | design | SENIOR | 클린·헥사고날 아키텍처 (포트와 어댑터) | 신규 · <https://alistair.cockburn.us/hexagonal-architecture> |
| OPS75 | devops | SENIOR | 쿠버네티스 RBAC와 네임스페이스 | 신규 · <https://kubernetes.io/docs/reference/access-authn-authz/rbac/> |
| OPS76 | devops | SENIOR | 퍼시스턴트 볼륨과 스테이트풀셋 | 신규 · <https://kubernetes.io/docs/concepts/storage/persistent-volumes/> |
| OPS77 | devops | SENIOR | 서비스 메시 (사이드카·트래픽 제어) | 신규 · <https://istio.io/latest/about/service-mesh/> |
| OPS78 | devops | JUNIOR | 기능 플래그 (배포와 출시 분리) | 신규 · <https://openfeature.dev/docs/reference/intro/> |
| FE72 | html | JUNIOR | 모달 접근성 (포커스 가두기) | 신규 · <https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/> |
| BE75 | javascript | JUNIOR | NestJS 모듈·프로바이더·DI | 신규 · <https://docs.nestjs.com/> |
| BE67 | jpa | JUNIOR | 영속성 전이와 고아 객체 (cascade·orphanRemoval) | 신규 · <https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html> |
| FE47 | mobile | JUNIOR | 앱 생명주기 (포그라운드·백그라운드) | 신규 · <https://developer.android.com/guide/components/activities/activity-lifecycle> |
| FE48 | mobile | JUNIOR | 선언형 UI (Compose·SwiftUI의 상태와 재구성) | 신규 · <https://developer.android.com/develop/ui/compose/mental-model> |
| FE49 | mobile | JUNIOR | 코틀린 코루틴 (suspend·디스패처·구조적 동시성) | 신규 · <https://developer.android.com/kotlin/coroutines> |
| FE50 | mobile | JUNIOR | Flow로 데이터 흐름 받기 | 신규 · <https://developer.android.com/kotlin/flow> |
| FE51 | mobile | JUNIOR | Swift 동시성 (async/await·Actor) | 신규 · <https://docs.swift.org/swift-book/documentation/the-swift-programming-language/concurrency/> |
| FE52 | mobile | JUNIOR | ARC와 순환 참조 (weak·unowned) | 신규 · <https://docs.swift.org/swift-book/documentation/the-swift-programming-language/automaticreferencecounting/> |
| FE53 | mobile | JUNIOR | 앱 아키텍처 (MVVM·MVI·단방향 데이터 흐름) | 신규 · <https://developer.android.com/topic/architecture> |
| FE54 | mobile | JUNIOR | 앱 로컬 저장소와 오프라인 (Room) | 신규 · <https://developer.android.com/training/data-storage/room> |
| FE55 | mobile | JUNIOR | 푸시 알림 (FCM 토큰·메시지 수신) | 신규 · <https://firebase.google.com/docs/cloud-messaging> |
| FE56 | mobile | JUNIOR | 앱 서명과 스토어 출시 | 신규 · <https://developer.android.com/studio/publish/app-signing> |
| FE57 | mobile | JUNIOR | 딥링크와 앱 링크 | 신규 · <https://developer.android.com/training/app-links> |
| FE58 | mobile | JUNIOR | 웹뷰와 네이티브 브릿지 | 신규 · <https://developer.android.com/develop/ui/views/layout/webapps/webview> |
| FE59 | mobile | JUNIOR | React Native의 구조 (JS와 네이티브 연결) | 신규 · <https://reactnative.dev/architecture/landing-page> |
| FE60 | mobile | BEGINNER | Flutter 위젯과 상태 | 신규 · <https://docs.flutter.dev/ui> |
| FE75 | mobile | BEGINNER | 앱 권한 요청 | 신규 · <https://developer.android.com/training/permissions/requesting> |
| FE76 | mobile | JUNIOR | OTA 업데이트 | 신규 · <https://docs.expo.dev/eas-update/introduction/> |
| FE43 | react | JUNIOR | 서버 액션으로 데이터 바꾸기 | 신규 · <https://nextjs.org/docs/app/getting-started/mutating-data> |
| OPS79 | security | SENIOR | SSO와 OpenID Connect | 신규 · <https://openid.net/specs/openid-connect-core-1_0.html> |
| OPS80 | security | SENIOR | 제로 트러스트 | 신규 · <https://csrc.nist.gov/pubs/sp/800/207/final> |
| OPS81 | security | SENIOR | 안전하지 않은 역직렬화 | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Deserialization_Cheat_Sheet.html> |
| OPS82 | security | JUNIOR | 오픈 리다이렉트 방어 | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Unvalidated_Redirects_and_Forwards_Cheat_Sheet.html> |
| OPS83 | security | JUNIOR | 서비스 거부 공격 (DDoS) 대비 | 신규 · <https://cheatsheetseries.owasp.org/cheatsheets/Denial_of_Service_Cheat_Sheet.html> |
| CS100 | testing | SENIOR | 뮤테이션 테스트 (커버리지의 한계) | 신규 · <https://pitest.org/> |
| CS96 | testing | JUNIOR | 결정 테이블과 상태 전이 테스트 | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| CS97 | testing | JUNIOR | 탐색적 테스트와 오류 추정 | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| CS98 | testing | SENIOR | 위험 기반 테스트와 우선순위 | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| CS99 | testing | JUNIOR | 정적 테스트와 시프트 레프트 (리뷰·정적 분석) | 신규 · <https://istqb.org/wp-content/uploads/2024/11/ISTQB_CTFL_Syllabus_v4.0.1.pdf> |
| BE74 | web | SENIOR | 파이썬 asyncio와 GIL | 신규 · <https://docs.python.org/3/library/asyncio.html> |
| FE62 | web | JUNIOR | 웹 폰트 로딩 (font-display·프리로드) | 신규 · <https://web.dev/articles/font-best-practices> |
| AI17 | ai | SENIOR | 시맨틱 캐시 (비슷한 질문 재사용) | 수동 · <https://redis.io/docs/latest/develop/ai/redisvl/user_guide/how_to_guides/llmcache/> |
| DB33 | database | JUNIOR | MongoDB 집계 파이프라인 | 수동 · <https://www.mongodb.com/docs/manual/core/aggregation-pipeline/> |
| OPS73 | devops | JUNIOR | VPN과 사설망 연결 | 수동 · <https://docs.aws.amazon.com/vpn/latest/s2svpn/VPC_VPN.html> |
