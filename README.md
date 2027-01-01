# pickup-order-kit

**2015년에 1인 외주로 수행한 매장 픽업 주문 시스템 프로젝트를, 원본과 같은 스택(Java 7, Spring 3.2, Spring Data JPA 1.6, Hibernate 4.2, JSP, Maven)으로 다시 구현한 재구성 저장소입니다.**

원본 프로젝트명과 고객사는 계약상 밝힐 수 없고, 원본 소스도 공개할 수 없습니다. 대신 당시 제가 맡았던 구조와 판단을 고객 정보 없이 일반적인 패턴으로 다시 구현했습니다. 어떤 기준으로 빼고 바꿨는지는 [출처와 권리](문서/출처와_권리.md)와 [재구성 메모](문서/재구성_메모.md)에 적어 두었습니다.

솔직히 지금 다시 보면 손볼 곳이 한둘이 아닙니다. 그래도 2015년에 이 스택으로 어디까지 직접 설계하고 부딪혀 봤는지 확인하는 용도로는 쓸 만하다고 생각합니다.

## 들어 있는 것

- [`modules/web-guard`](modules/web-guard/사용법.md): 인터셉터 기반 CSRF, HMAC 서명 토큰, PBKDF2 비밀번호 해시, 로그인 실패 잠금, 슬라이딩 윈도 레이트리밋
- [`modules/idempotency-spring`](modules/idempotency-spring/사용법.md): `Idempotency-Key` 기반 중복 요청 차단과 응답 재생 (인메모리/JDBC 저장소)
- [`modules/payment-state-kit`](modules/payment-state-kit/사용법.md): 결제 게이트웨이 SPI, 승인/취소(환불) 상태 전이, 환불 금액 예약과 실패 복구, 가짜 PG
- [`modules/delta-sync`](modules/delta-sync/사용법.md): `utime`+`id` 복합 커서 기반 증분 동기화, tombstone, JPA Criteria 소스
- [`modules/otp-verification-kit`](modules/otp-verification-kit/사용법.md): 인증번호 발급/검증, 만료, 시도 제한, 재발송 쿨다운, XML-RPC 발송 어댑터
- [`modules/order-flow`](modules/order-flow/사용법.md): 주문 상태 전이와 행위자 가드, 멱등 커맨드, 상태 변경 이벤트
- [`modules/point-ledger`](modules/point-ledger/사용법.md): 참조키 멱등 적립/사용, append-only 이력, 낙관적 락 재시도
- [`modules/notification-kit`](modules/notification-kit/사용법.md): 푸시 발송 SPI, HTTP 전송 추상화, 레거시 GCM 어댑터, 기록용 가짜 발송기
- [`modules/korean-format-utils`](modules/korean-format-utils/사용법.md): 전화번호 정규화·검증·마스킹, 영업시간 파싱
- [`modules/safe-image-upload`](modules/safe-image-upload/사용법.md): 업로드 이미지 검증(확장자·실제 포맷·픽셀 한도)과 경로 조작 방어 로컬 저장소
- [`samples/pickup-order-sample`](samples/pickup-order-sample/사용법.md): 관리자 JSP와 앱용 REST API를 함께 붙인 최소 조립 예제(war)

## 스택

- Java 1.7, Maven 멀티모듈
- Spring 3.2.11 (MVC, Java Config, Servlet 3.0 초기화)
- Spring Data JPA 1.6.4, Hibernate 4.2.15
- Servlet 3.1, JSP/JSTL 1.2, Jackson 2.6.1, commons-io 2.4
- Apache XML-RPC 3.1.3, `HttpURLConnection` 기반 HTTP 전송 추상화
- slf4j 1.7.10, logback 1.1.3
- JUnit 4.12, Spring Test, H2 1.4.188

원본 스택과의 호환을 위해 부모 `pom.xml`의 의존성 관리에만 버전을 고정해 둔 것들도 있습니다. Hibernate Validator 4.3.2, validation-api 1.1.0, MySQL Connector 5.1.36, commons-dbcp2 2.1, commons-fileupload 1.3.1, Mockito 1.10.19가 그렇고, 실제 모듈에서는 쓰지 않습니다.

## 실행

JDK 8이 필요합니다(소스/타깃 1.7).

```
mvn test
```

모듈 하나만 돌리려면:

```
mvn -pl modules/web-guard test
mvn -pl modules/payment-state-kit test
```

샘플 애플리케이션 빌드와 실행:

```
mvn clean install
mvn -pl samples/pickup-order-sample tomcat7:run
```

war 파일만 필요하면 `mvn -pl samples/pickup-order-sample -am clean package`로 빌드합니다. 샘플 실행 방법과 데모 계정은 [샘플 사용법](samples/pickup-order-sample/사용법.md)에 있습니다.

## 문서

- [출처와 권리](문서/출처와_권리.md)
- [재구성 메모](문서/재구성_메모.md)
- [아키텍처](문서/아키텍처.md)
- 설계 결정: [01 웹 보안 가드](문서/설계_결정/01_웹_보안_가드.md), [02 멱등 요청 처리](문서/설계_결정/02_멱등_요청_처리.md), [03 결제 상태 전이](문서/설계_결정/03_결제_상태_전이.md), [04 증분 동기화와 커서](문서/설계_결정/04_증분_동기화_커서.md), [05 포인트 원장과 동시성](문서/설계_결정/05_포인트_원장_동시성.md)

## 참고

- 2015년 기준 스택이라 운영 환경에 그대로 쓰기에는 오래됐습니다. 당시 구현을 다시 확인해 보려고 남겨 둔 코드입니다.
- 외부 연동 어댑터는 로컬 가짜 서버로만 검증했고, 실제 운영 자격증명은 넣지 않았습니다. 샘플은 H2와 데모용 설정값만 사용합니다.

## 라이선스

[MIT License](LICENSE)
