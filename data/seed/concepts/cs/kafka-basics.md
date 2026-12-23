---
name: Kafka 핵심 (토픽·파티션·컨슈머 그룹)
category: cs
difficulty: JUNIOR
reference: https://kafka.apache.org/intro
ncs: 2001020212_23v6, 2001020218_23v6
prereq: 메시지 큐와 비동기 연동
---

## summary

Kafka는 이벤트를 토픽에 기록해 두고 여러 소비자가 각자 읽게 하는 이벤트 스트리밍 플랫폼이다. 토픽은 파티션으로 나뉘어 여러 브로커에 퍼지고, 같은 키의 이벤트는 같은 파티션에 순서대로 쌓인다. 같은 컨슈머 그룹의 소비자들은 파티션을 나눠 맡아 병렬로 처리한다.

## body

## 핵심
- **이벤트**: 키, 값, 시각(타임스탬프), 선택적인 헤더로 이루어진 기록 한 건이다.
- **토픽**: 이벤트를 모아 두는 폴더 같은 단위다. 여러 생산자가 쓰고 여러 소비자가 읽는다. 읽어도 지워지지 않고, 토픽마다 정한 보관 기간이 지나야 지워진다.
- **파티션**: 토픽을 나눈 조각이며 여러 브로커(서버)에 흩어져 있어 읽기·쓰기를 병렬로 할 수 있다. 같은 키의 이벤트는 같은 파티션에 들어가고, 한 파티션 안에서는 쓴 순서대로 읽힌다. 토픽 전체의 순서는 보장하지 않는다.
- **오프셋**: 파티션 안 이벤트의 번호이자 소비자가 어디까지 읽었는지를 나타내는 위치다. 소비자는 다시 시작하면 마지막으로 저장(커밋)한 오프셋부터 읽는다.
- **컨슈머 그룹**: 같은 `group.id`를 쓰는 소비자 묶음이다. 그룹 안에서 파티션 하나는 소비자 하나에게만 배정된다. 서로 다른 그룹은 같은 이벤트를 각자 모두 받는다.

## 주의
- 파티션 하나는 그룹 안 소비자 하나만 읽으므로, 그룹의 소비자를 파티션 수보다 많이 두어도 병렬도는 늘지 않는다.
- 순서가 중요한 이벤트(예: 같은 주문의 상태 변화)는 같은 키를 써서 같은 파티션에 넣어야 순서가 지켜진다.
- 기본 전달 보장은 최소 한 번이다. 소비자 처리는 같은 이벤트를 두 번 받아도 안전하게 만든다.

## summary-beginner

Kafka는 계속 쌓이는 일기장 묶음 같아요. 주제(토픽)별 일기장이 있고, 일기장은 여러 권(파티션)으로 나뉘어 여러 책장(서버)에 꽂혀 있어요. 읽는 사람은 책갈피(오프셋)로 어디까지 읽었는지 표시하고, 한 팀(컨슈머 그룹)은 일기장 권을 나눠 맡아 함께 읽어요.

## summary-junior

생산자는 `ProducerRecord`에 토픽·키·값을 담아 보내고, 키의 해시로 파티션이 정해진다. 소비자는 `group.id`를 정하고 `subscribe` 뒤 `poll`로 가져와 처리한 다음 오프셋을 커밋한다. 그룹에 소비자가 들어오거나 나가면 파티션 배정이 다시 이루어진다(리밸런스).

## summary-senior

Kafka는 소비해도 지우지 않는 파티션 로그와 그룹 단위 배정으로 큐(작업 분배)와 발행-구독(여러 그룹 브로드캐스트)을 한 모델에 담는다. 순서는 파티션 안에서만 보장되므로, 키 설계가 순서·병렬도·부하 분포를 함께 결정한다.

## body-beginner

주문 앱에서 "주문 완료"가 생길 때마다 기록을 남긴다고 해 봐요. 배송팀, 정산팀, 통계팀이 모두 이 기록을 봐야 해요.

Kafka에서는 "주문" 토픽에 기록을 계속 덧붙여요. 기록은 읽었다고 지워지지 않아서 세 팀이 각자 자기 속도로 처음부터 읽을 수 있어요. 각 팀은 책갈피(오프셋)를 따로 가지고 있어요.

배송팀 안에서는 직원 셋이 일을 나눠요. 일기장이 세 권으로 나뉘어 있으면 한 사람이 한 권씩 맡아요. 같은 권을 두 사람이 동시에 읽지는 않아요.

## 용어
- **브로커**: Kafka 서버 한 대예요. 여러 대가 모여 클러스터가 돼요.
- **토픽**: 기록을 주제별로 모아 두는 이름 붙은 묶음이에요.
- **파티션**: 토픽을 나눈 조각이에요. 조각 안에서는 순서가 지켜져요.
- **오프셋**: 파티션 안 기록의 번호예요. "여기까지 읽었다" 표시로도 써요.
- **컨슈머 그룹**: 일을 나눠 하는 소비자 팀이에요.

## 언제 보게 되나
- 여러 서비스가 같은 사건을 각자 처리해야 할 때 만나요.
- 설정 파일에 `bootstrap.servers`, `group.id` 같은 값이 보이면 Kafka 클라이언트 설정이에요.

## body-junior

## 쓰는 쪽
1. 생산자는 이벤트를 파티션의 리더 브로커에 바로 보낸다. 어느 브로커가 리더인지는 클러스터에 물어 알아낸다.
2. 파티션은 클라이언트가 고른다. 키를 주면 키의 해시로 파티션이 정해져, 같은 키(예: 같은 사용자 ID)의 이벤트가 한 파티션에 모인다.
3. 데이터는 파티션 단위로 여러 브로커에 복제되어 장애에도 남는다.

## 읽는 쪽
1. 같은 `group.id`를 쓰는 소비자들이 한 그룹이 된다. 그룹은 토픽의 파티션을 나눠 갖는다.
2. 처음 `poll(Duration)`을 부를 때 그룹에 들어가고, 계속 `poll`을 불러야 그룹에 남는다. `max.poll.interval.ms` 안에 다음 `poll`이 없으면 그룹에서 빠지고 파티션이 다른 소비자에게 넘어간다.
3. 소비자는 브로커에서 가져오는(pull) 방식이다. 데이터가 없으면 도착할 때까지 기다리는 긴 폴링으로 헛도는 반복을 피한다.
4. 처리 뒤 `commitSync()`로 다음에 읽을 오프셋을 커밋한다. 커밋 전에 죽으면 다시 시작할 때 같은 이벤트를 또 받는다(최소 한 번).
5. `enable.auto.commit=true`면 `auto.commit.interval.ms` 간격으로 자동 커밋한다. 이때 최소 한 번이 되려면 한 번의 `poll`로 받은 이벤트를 다음 `poll` 전에 모두 처리해야 한다.

## 주의
- `KafkaConsumer`는 스레드 안전하지 않다. 한 인스턴스를 여러 스레드가 함께 쓰지 않는다.
- 오프셋을 되돌려 이미 읽은 이벤트를 다시 처리할 수 있다. 버그를 고친 뒤 재처리할 때 쓴다.

## body-senior

## 큐와 발행-구독을 한 모델로
전통적인 큐는 일을 나눌 수 있지만 여러 구독자를 둘 수 없고, 발행-구독은 여러 구독자를 둘 수 있지만 한 구독자의 처리를 나눌 수 없다. Kafka는 그룹 안에서는 파티션을 나눠 큐처럼, 그룹 사이에서는 모두가 받는 발행-구독처럼 동작해 둘을 함께 얻는다.

## 순서와 병렬도의 거래
전통적인 큐는 서버에 순서대로 두어도 여러 소비자에게 비동기로 나눠 주면 처리 순서가 섞이고, 이를 막으려 소비자를 하나로 두면 병렬성을 잃는다. Kafka는 파티션마다 소비자를 하나로 정해 파티션 안 순서와 그룹 전체의 병렬 처리를 함께 지킨다. 그 대가로 순서는 파티션 안에서만 보장되고, 병렬도의 상한은 파티션 수가 된다. 키가 한쪽에 몰리면 한 파티션만 바빠진다.

## 지우지 않는 로그가 주는 것
소비해도 지우지 않으므로 새 그룹이 과거 이벤트를 처음부터 읽을 수 있고, 오프셋을 되돌려 재처리할 수 있다. 소비자 상태는 파티션별 정수 하나(오프셋)라 가볍게 저장된다.

## 전달 보장
- 처리 전 커밋은 최대 한 번, 처리 뒤 커밋은 최소 한 번이다. 기본은 최소 한 번이다.
- 외부 저장소에 결과를 쓴다면 오프셋을 결과와 같은 곳에 함께 저장하면 2단계 커밋 없이 결과와 위치가 함께 반영되거나 함께 빠지게 할 수 있다. Kafka 안에서 읽고 다시 쓰는 흐름은 트랜잭션 생산자와 `isolation.level=read_committed` 소비자로 출력과 오프셋을 함께 반영한다.

## diagram

flowchart LR
p[생산자] -->|키 해시| t0[파티션 0]
p --> t1[파티션 1]
p --> t2[파티션 2]
subgraph 그룹 A 배송
a1[소비자 A1]
a2[소비자 A2]
end
subgraph 그룹 B 통계
b1[소비자 B1]
end
t0 --> a1
t1 --> a1
t2 --> a2
t0 --> b1
t1 --> b1
t2 --> b1

## practice

- 순서가 필요한 이벤트는 순서 단위(주문 ID 등)를 키로 정해 같은 파티션에 넣는다.
- 그룹의 소비자 수를 늘리기 전에 토픽의 파티션 수를 확인한다. 파티션보다 많은 소비자는 일을 받지 못한다.
- 처리 시간이 긴 소비자는 `max.poll.interval.ms`를 넘기지 않는지 확인한다. 넘기면 그룹에서 빠져 리밸런스가 반복된다.
- 소비자 처리를 같은 이벤트를 두 번 받아도 결과가 같도록 만든다.

## interview

- **Q. 토픽과 파티션은 어떤 관계인가요?**
  - 토픽은 이벤트를 모으는 이름 붙은 묶음이고, 파티션은 그 토픽을 나눈 조각이다. 파티션 덕분에 여러 브로커에서 병렬로 읽고 쓸 수 있고, 순서는 파티션 안에서만 보장된다.
- **Q. 컨슈머 그룹은 어떻게 일을 나누나요?**
  - 그룹 안에서 파티션 하나는 소비자 하나에게만 배정된다. 다른 그룹은 같은 이벤트를 각자 모두 받는다.
- **Q. 같은 메시지가 두 번 처리될 수 있는 경우는요?**
  - 처리 뒤 오프셋 커밋 전에 소비자가 죽으면, 다시 시작할 때 마지막 커밋 위치부터 읽어 같은 이벤트를 또 처리한다.

## example

```java
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;

class OrderEvents {

    static void produce(Properties props) {    // props: bootstrap.servers와 key·value serializer 설정
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            // 키(주문 ID)가 같으면 같은 파티션 → 이 주문의 이벤트 순서가 지켜진다
            producer.send(new ProducerRecord<>("orders", "order-42", "CREATED"));
            producer.send(new ProducerRecord<>("orders", "order-42", "PAID"));
        }
    }

    static void consume() {
        Properties props = new Properties();
        props.put("bootstrap.servers", "localhost:9092");
        props.put("group.id", "shipping");             // 같은 그룹끼리 파티션을 나눈다
        props.put("enable.auto.commit", "false");      // 처리 뒤 직접 커밋 = 최소 한 번
        props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of("orders"));
            while (true) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                for (ConsumerRecord<String, String> r : records) {
                    System.out.printf("partition=%d offset=%d %s=%s%n",
                            r.partition(), r.offset(), r.key(), r.value());
                }
                consumer.commitSync();                  // 처리 뒤 커밋: 그 전에 죽으면 다시 받는다
            }
        }
    }
}
```
