---
name: 클래스 다이어그램과 도메인 모델 (Mermaid)
category: tooling
difficulty: JUNIOR
reference: https://docs.github.com/en/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams
ncs: 2001020222_23v6, 2001020113_19v5
prereq: 인터페이스와 다형성
---

## summary

클래스 다이어그램은 시스템에 어떤 개념(클래스)이 있고 서로 어떻게 연결되는지를 보이는 정적 모델이다. 문제 영역의 개념과 관계를 먼저 그린 것이 도메인 모델이며, Mermaid로 적으면 GitHub Markdown에서 그림으로 보인다.

## body

## 핵심
- 클래스 하나는 이름, 속성, 메서드 세 칸으로 그린다. 속성·메서드 앞의 기호는 공개 범위다. `+` public, `-` private, `#` protected, `~` package다.
- 도메인 모델은 DB 테이블보다 먼저, 문제 영역의 말(회원, 분석, 개념 카드, 퀴즈)로 개념과 관계를 정리한 그림이다. 구현 세부보다 "무엇이 무엇을 가지는가"에 집중한다.
- Mermaid의 관계 표기: `-->` 연관(알고 있다), `<|--` 상속(일종이다), `..|>` 실현(인터페이스를 구현한다), `*--` 합성(전체가 사라지면 부분도 사라진다), `o--` 집약(부분이 따로 존재할 수 있다), `..>` 의존(잠깐 쓴다).
- 관계 양 끝에 `"1"`, `"*"`, `"1..*"` 같은 다중성을 따옴표로 적고, `:` 뒤에 관계 이름을 붙인다.
- GitHub는 언어 표시가 `mermaid`인 펜스 코드 블록을 이슈, PR, 위키, Markdown 파일에서 그림으로 그린다.

## 주의
- 클래스 다이어그램은 ERD가 아니다. ERD는 테이블·컬럼·외래 키를, 클래스 다이어그램은 객체의 책임·관계·상속을 그린다. N:M 연결 테이블이나 `user_id` 같은 외래 키 컬럼은 도메인 모델에 굳이 그리지 않는다.
- 모든 필드와 getter를 다 적으면 관계가 묻힌다. 설명하려는 관계에 필요한 것만 남기는 편이 좋다.
- GitHub가 쓰는 Mermaid 버전에 따라 지원 문법이 다르다. 블록에 `info`만 적어 버전을 확인할 수 있다.

## summary-beginner

클래스 다이어그램은 프로그램에 나오는 등장인물(회원, 분석, 퀴즈)과 그 관계를 그린 지도예요. 누가 무엇을 가지고 있는지 한눈에 보여 줘요.

## summary-junior

`classDiagram` 블록에 클래스와 속성·메서드를 적고, 연관 `-->`, 상속 `<|--`, 실현 `..|>`, 합성 `*--`, 집약 `o--`, 의존 `..>`로 잇는다. 양 끝 다중성(`"1"`, `"*"`)과 관계 이름을 붙이면 도메인 모델을 글로 리뷰할 수 있다.

## summary-senior

도메인 모델을 테이블보다 먼저 그리면 저장 구조가 아니라 업무 개념에서 설계를 시작하게 된다. 합성과 집약의 구분은 생명주기(삭제 정책)를, 다중성은 제약을 미리 드러내므로 ERD와 코드의 결정 근거가 된다.

## body-beginner

학교 반 편성표를 떠올려 보세요. 학생, 선생님, 반이 있고 "한 반에는 학생이 여러 명", "반마다 담임 선생님은 한 명" 같은 관계가 있지요. 이렇게 등장인물과 관계를 상자와 선으로 그린 것이 클래스 다이어그램이에요.

왜이코드로 바꾸면 회원, 분석, 개념 카드, 퀴즈, 퀴즈 문항이 등장인물이에요. 회원 한 명은 분석을 여러 번 요청할 수 있고, 퀴즈 하나에는 문항이 여러 개 들어 있어요. 퀴즈를 지우면 그 문항도 함께 사라지지만, 분석을 지워도 개념 카드는 남아 있어요. 이런 차이를 선 모양으로 구분해요.

이 그림을 Mermaid라는 글 형식으로 적으면 GitHub가 README나 PR 안에서 그림으로 바꿔 보여 줘요.

## 용어
- **클래스**: 같은 성질을 가진 것들의 틀이에요. 예: 회원(User).
- **속성·메서드**: 클래스가 가진 값과 할 수 있는 일이에요.
- **정적 모델**: 시간 흐름 없이 "무엇이 있고 어떻게 연결됐나"만 보이는 그림이에요.
- **도메인 모델**: 만들려는 서비스의 업무 개념을 그린 클래스 다이어그램이에요.
- **다중성**: 관계 양쪽에 몇 개가 올 수 있는지예요. `1`은 하나, `*`는 여러 개예요.
- **인터페이스**: "이 기능을 꼭 갖춰라"라는 약속이에요. 구현하는 클래스가 그 약속을 지켜요.

## 언제 보게 되나요
- 새 기능을 만들기 전에 어떤 클래스가 필요한지 팀과 맞춰 볼 때요.
- 설계 문서나 발표 자료에서 서비스의 핵심 개념을 소개할 때요.

상자 서너 개와 선 몇 개로 시작해 보세요. 관계가 보이면 테이블과 코드는 훨씬 쉽게 따라와요.

## body-junior

## 핵심
- 예제에서 `User "1" --> "*" Analysis`는 회원 한 명이 분석을 여러 개 가진다는 연관이다. 코드에서는 예제 record처럼 `Analysis`가 `userId`로 회원을 가리키거나, 객체 참조로 가질 수 있다. 어느 쪽이든 그림의 관계는 같다.
- `Quiz "1" *-- "1..*" QuizQuestion`은 합성이다. 문항은 퀴즈 밖에서 따로 존재하지 않으므로, 퀴즈가 지워지면 문항도 지워진다. 마름모는 전체(`Quiz`) 쪽에 붙는다.
- `Analysis "*" o-- "*" Concept`은 집약이다. 개념 카드는 여러 분석이 함께 쓰고 분석이 지워져도 남는다.
- `QuizQuestion ..|> Gradable`은 실현이다. 문항이 `Gradable` 인터페이스의 `grade()`를 구현한다는 뜻이고, 코드에서는 `implements`로 나타난다. 상속(`<|--`)은 클래스가 다른 클래스를 `extends`할 때 쓴다.
- `QuizGrader ..> QuizQuestion`은 의존이다. 채점기가 메서드 안에서 문항을 잠깐 받아 쓰지만 필드로 들고 있지는 않다.
- 인터페이스는 클래스 안에 `<<interface>>`를 적어 표시한다.

## 순서
1. 요구사항 문장에서 명사(회원, 분석, 카드, 퀴즈, 문항)를 뽑아 클래스 후보로 적는다.
2. 동사로 관계를 잇는다(요청한다, 담는다, 다룬다).
3. 관계마다 다중성과 생명주기(합성·집약)를 정한다.
4. 마지막에 꼭 필요한 속성과 메서드만 채운다.
관계와 생명주기를 먼저 정해야 ERD의 외래 키와 삭제 정책(`ON DELETE CASCADE` 여부)을 근거를 가지고 고를 수 있다.

## 주의
- Mermaid에서 화살표 방향은 기호 모양을 따른다. `A <|-- B`는 B가 A를 상속한다는 뜻이고 `B --|> A`로 써도 같다. 방향을 헷갈리면 그림이 정반대 뜻이 된다.
- 합성으로 그렸다면 코드와 DB도 그 생명주기를 따르는지 확인하는 편이 좋다. 그림은 합성인데 문항이 퀴즈 없이 남는 구조라면 둘 중 하나가 틀렸다.

## body-senior

## 설계 의도
- 도메인 모델을 먼저 두는 이유는 테이블 구조가 업무 개념을 정하지 않게 하려는 것이다. 연결 테이블이나 외래 키 컬럼 같은 저장 세부는 ERD 단계로 미루고, 여기서는 책임과 생명주기만 합의한다.
- 합성·집약 구분은 사실상 삭제 정책 결정이다. 그림에서 정해 두면 ERD의 참조 동작과 서비스의 삭제 코드가 같은 근거를 공유한다.

## 다른 선택지
- ERD만 그리기: CRUD 위주로 객체 행동이 거의 없는 서비스라면 충분하다. 인터페이스·상속처럼 행동의 다형성이 있다면 클래스 다이어그램이 더 잘 드러낸다.
- 코드에서 자동 생성한 다이어그램: 실제와 어긋나지 않지만 모든 필드가 나와 설계 의도가 묻힌다. 기준은 "설명용인가, 기록용인가"다.
- 그림 도구 이미지: 배치를 세밀하게 다듬을 수 있지만 PR에서 무엇이 바뀌었는지 diff로 보이지 않는다.

## 위험
- 그림과 코드는 자동으로 맞춰지지 않는다. 다중성을 `"1"`로 그렸는데 코드가 `null`을 허용하면, 그림을 믿고 쓴 코드가 운영에서 깨진다.
- 렌더러 버전에 따라 일부 문법(제네릭 `~T~`, 주석 등)이 다르게 그려질 수 있으니 여러 도구에서 보여야 한다면 기본 문법만 쓰기를 권한다.

## example

```text
classDiagram
    class User {
        -Long id
        +String nickname
    }
    class Analysis {
        -AnalysisStatus status
        +isDone() boolean
    }
    class Concept {
        +String name
    }
    class Quiz {
        +questions() List~QuizQuestion~
    }
    class QuizQuestion {
        -String answer
        +grade(String submitted) boolean
    }
    class Gradable {
        <<interface>>
        +grade(String submitted) boolean
    }
    User "1" --> "*" Analysis : 요청한다
    Analysis "*" o-- "*" Concept : 추출한다
    Analysis "1" --> "*" Quiz : 만든다
    Quiz "1" *-- "1..*" QuizQuestion : 담는다
    QuizQuestion "*" --> "1" Concept : 다룬다
    QuizQuestion ..|> Gradable
    QuizGrader ..> QuizQuestion
```

```java
enum AnalysisStatus { QUEUED, FETCHING, DONE, FAILED }

record User(Long id, String nickname) {}

record Analysis(Long id, Long userId, AnalysisStatus status) {
    boolean isDone() { return status == AnalysisStatus.DONE; }
}

interface Gradable {
    boolean grade(String submitted);
}

record QuizQuestion(Long conceptId, String answer) implements Gradable {
    @Override
    public boolean grade(String submitted) { return answer.equals(submitted.strip()); }
}

record Quiz(Long id, Long analysisId, List<QuizQuestion> questions) {
    Quiz { questions = List.copyOf(questions); }
}

class QuizGrader {
    long score(Quiz quiz, List<String> answers) {
        return java.util.stream.IntStream.range(0, quiz.questions().size())
                .filter(i -> quiz.questions().get(i).grade(answers.get(i)))
                .count();
    }
}
```
