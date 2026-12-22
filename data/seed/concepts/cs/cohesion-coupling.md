---
name: 응집도와 결합도
category: cs
difficulty: JUNIOR
reference: https://refactoring.guru/refactoring/smells/couplers
ncs: 2001020221_23v6, 2001020217_23v6, 2001020228_23v6
prereq: 객체지향 4대 특성 (캡슐화·상속·추상화·다형성)
---

## summary

응집도는 한 클래스·모듈 안의 코드가 같은 목적으로 모여 함께 바뀌는 정도이고, 결합도는 클래스·모듈끼리 서로의 내부를 알고 기대는 정도다. 응집도는 높이고 결합도는 낮출수록 한 가지 변경이 한 곳에서 끝난다.

## body

## 핵심
- 함께 바뀌는 데이터와 그 데이터를 쓰는 코드는 같은 곳에 둔다. 이것이 응집도를 높이는 기본 방향이다.
- 클래스끼리는 서로에 대해 되도록 적게 알아야 한다. 다른 클래스의 내부 필드·메서드에 기대면 결합도가 높아진다.
- 결합도가 지나치다는 신호(Refactoring.Guru의 Couplers 묶음): 다른 객체의 데이터를 더 많이 쓰는 메서드(Feature Envy), 다른 클래스의 내부에 기대는 클래스(Inappropriate Intimacy), 긴 호출 사슬(Message Chains), 일을 넘기기만 하는 클래스(Middle Man).
- 응집도가 낮다는 신호: 서로 관계없는 이유로 한 클래스를 자꾸 고친다(Divergent Change). 반대로 한 가지 변경에 여러 클래스를 조금씩 고쳐야 하면 한 책임이 여러 곳에 흩어진 것이다(Shotgun Surgery).

## 주의
- 응집도를 높이려고 클래스를 너무 잘게 쪼개면 한 변경이 여러 클래스로 흩어져 Shotgun Surgery가 된다.
- 결합도를 없애려고 위임만 하는 중간 클래스를 늘리면 Middle Man이 된다.

## summary-beginner

응집도는 "한 서랍에 관련 있는 물건만 들어 있나", 결합도는 "서랍끼리 서로 얽혀 있나"를 보는 말이에요. 양말 서랍에 양말만 있고, 다른 서랍을 열지 않아도 양말을 꺼낼 수 있으면 좋은 구조예요.

## summary-junior

메서드가 자기 필드보다 다른 객체의 필드를 더 많이 꺼내 쓰면 그 메서드를 데이터가 있는 클래스로 옮긴다(Move Method). 한 클래스가 여러 이유로 바뀌면 Extract Class로 나누고, 한 변경이 여러 클래스에 퍼지면 Move Method·Move Field로 모은다.

## summary-senior

응집도와 결합도는 "변경이 어디까지 퍼지는가"를 재는 두 축이다. 나누기(Extract Class)와 모으기(Move Method·Inline Class)는 서로 반대 방향의 과잉을 낳으므로, 실제로 함께 바뀌는 단위를 기준으로 경계를 정한다.

## body-beginner

방 정리를 떠올려 봐요. 양말·셔츠·충전기를 한 서랍에 섞어 두면, 충전기를 찾을 때마다 옷을 뒤져야 해요. 이 서랍은 응집도가 낮아요. 반대로 양말을 꺼내려면 옆 서랍의 열쇠가 있어야 한다면, 두 서랍은 결합도가 높아요.

코드에서도 같아요. 주문 금액을 계산하는 코드가 주문 클래스가 아니라 엉뚱한 클래스에 있으면, 주문 규칙이 바뀔 때 두 곳을 같이 고쳐야 해요.

## 용어
- **응집도**: 한 클래스(또는 모듈) 안의 코드가 하나의 목적으로 잘 모여 있는 정도예요.
- **결합도**: 서로 다른 클래스가 상대의 속사정을 얼마나 알고 기대는지의 정도예요.
- **모듈**: 함께 묶어 다루는 코드 덩어리예요. 클래스, 패키지가 모두 모듈이 될 수 있어요.
- **리팩터링**: 동작은 그대로 두고 코드 구조만 고치는 일이에요.

## 언제 보게 되나
- 작은 기능 하나 고치는데 파일을 여러 개 열어야 할 때예요.
- 코드 리뷰에서 "이 로직은 저 클래스에 있어야 하지 않나요?"라는 말을 들을 때예요.

## body-junior

## 신호와 고치는 방법
- **Feature Envy**: 메서드가 자기 데이터보다 다른 객체의 데이터를 더 많이 쓴다. 필드를 데이터 클래스로 옮기면서 그 필드를 다루는 연산은 남겨 둔 뒤에 생기기 쉽다. 메서드 전체가 남의 데이터를 쓰면 그 클래스로 옮기고(Move Method), 일부만 그렇다면 그 부분을 떼어(Extract Method) 옮긴다.
- **Inappropriate Intimacy**: 한 클래스가 다른 클래스의 내부 필드·메서드를 쓴다. 필요 없는 필드·메서드는 쓰는 쪽으로 옮기고, 꼭 주고받아야 하면 별도 클래스나 감춘 위임(Hide Delegate)으로 연결을 정식으로 만든다. 서로를 양방향으로 참조하면 한 방향으로 줄인다.
- **Divergent Change**: 새 상품 종류를 하나 추가하는데 조회·표시·주문 메서드를 모두 고쳐야 한다. 서로 다른 행동 묶음을 Extract Class로 떼어 낸다.
- **Shotgun Surgery**: 작은 변경 하나에 여러 클래스를 조금씩 고친다. Move Method·Move Field로 한 클래스에 모으고, 비게 된 클래스는 Inline Class로 없앤다.

## 왜 데이터 옆으로 옮기나
데이터와 그 데이터를 쓰는 코드는 대개 함께 바뀐다. 같은 클래스에 있으면 규칙이 바뀔 때 한 곳만 고치면 되고, 다른 클래스는 내부 필드 대신 메서드 결과만 알면 되므로 결합도도 같이 낮아진다.

## 일부러 떼어 두는 경우
전략(Strategy)·방문자(Visitor) 패턴처럼 실행 중에 동작을 바꿔 끼우려고 동작을 데이터와 일부러 떨어뜨리는 경우는 Feature Envy로 보지 않는다.

## body-senior

## 두 축의 긴장
Divergent Change와 Shotgun Surgery는 서로 반대 문제다. 앞의 것을 고치려고 과하게 나누면 뒤의 것이 생기고, 뒤의 것을 고치려고 과하게 모으면 앞의 것이 돌아온다. 그래서 기준은 "클래스 크기"가 아니라 "실제로 함께 바뀌는 코드가 함께 있는가"다.

## 결합을 줄이는 방법의 비용
- 위임으로 내부를 감추면 호출 쪽 결합은 줄지만, 일을 넘기기만 하는 클래스가 늘면 그 자체가 Middle Man 냄새가 된다.
- 새 클래스를 뽑아낼 때는 두 클래스가 한 방향으로만 기대게 만드는 편이 재사용에 유리하다.
- 이미 응집도가 높은 클래스에 구조를 나누는 패턴(예: Bridge)을 덧씌우면 코드만 복잡해질 수 있다.

## 신호를 찾는 곳
기능 하나를 고치는데 손댄 클래스가 여럿이면 Shotgun Surgery를, 서로 관계없는 변경마다 같은 클래스를 고치고 있으면 Divergent Change를 의심한다.

## diagram

flowchart LR
subgraph 결합도 높음
a1[ShippingCalculator] -->|필드를 직접 읽음| b1[Order 내부 필드]
end
subgraph 응집도 높음·결합도 낮음
a2[호출하는 쪽] -->|메서드만 부름| b2[Order.shippingFee]
end

## practice

- 메서드가 `other.getA()`, `other.getB()`처럼 한 객체의 게터를 여러 번 부르면 그 계산을 그 객체 안으로 옮길 수 있는지 본다.
- 기능 하나를 고친 PR에서 바뀐 파일이 여러 패키지에 흩어져 있으면 책임이 흩어졌는지 확인한다.
- 클래스를 나눈 뒤에는 두 클래스가 서로를 참조하지 않고 한 방향으로만 기대는지 확인한다.

## interview

- **Q. 응집도와 결합도를 설명해 보세요.**
  - 응집도는 한 모듈 안의 코드가 하나의 목적으로 모여 있는 정도, 결합도는 모듈끼리 서로의 내부에 기대는 정도다. 응집도는 높게, 결합도는 낮게 두면 변경이 한 곳에서 끝난다.
- **Q. 결합도가 높은 코드는 어떻게 알아볼 수 있나요?**
  - 다른 객체의 데이터를 더 많이 쓰는 메서드, 다른 클래스의 내부 필드를 직접 쓰는 클래스, 긴 호출 사슬이 대표적인 신호다.
- **Q. 클래스를 잘게 나누면 항상 좋은가요?**
  - 아니다. 과하게 나누면 작은 변경 하나에 여러 클래스를 고쳐야 하는 문제가 생긴다. 함께 바뀌는 코드끼리 묶는 것이 기준이다.

## example

```java
// 고치기 전: 배송비 계산이 Order의 데이터를 꺼내 쓰는 다른 클래스에 있다 (Feature Envy)
class OrderBefore {
    int totalPrice;
    boolean remoteArea;
}

class ShippingCalculator {
    int fee(OrderBefore o) {
        int base = o.totalPrice >= 50_000 ? 0 : 3_000;
        return o.remoteArea ? base + 3_000 : base;
    }
}

// 고친 뒤: 데이터와 그 데이터를 쓰는 계산이 한 클래스에 있다 (Move Method)
class Order {
    private final int totalPrice;
    private final boolean remoteArea;

    Order(int totalPrice, boolean remoteArea) {
        this.totalPrice = totalPrice;
        this.remoteArea = remoteArea;
    }

    int shippingFee() {                          // 밖에서는 결과만 안다
        int base = totalPrice >= 50_000 ? 0 : 3_000;
        return remoteArea ? base + 3_000 : base;
    }
}

class CohesionDemo {
    public static void main(String[] args) {
        OrderBefore old = new OrderBefore();
        old.totalPrice = 30_000;
        old.remoteArea = true;
        System.out.println(new ShippingCalculator().fee(old));        // 6000
        System.out.println(new Order(30_000, true).shippingFee());    // 6000
        System.out.println(new Order(60_000, false).shippingFee());   // 0
    }
}
```
