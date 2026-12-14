# SMSToEmail 앱 기능 완성 및 검증 계획 (AI-DLC 기반)

본 계획은 AI Essential 교육 과정의 AI-DLC(AI-Driven Development Life Cycle) 방법론 및 아티팩트 작성 규칙에 따라, `SMSToEmail` 프로젝트의 비전(`VISION.md`)과 요구사항(`REQUIREMENTS.md`)을 완벽히 구현하고 검증하기 위한 계획입니다.

## User Review Required

> [!IMPORTANT]
> - **문서 구조화 (`docs/inception/`)**: AI Essential 교육 과정 컨벤션에 따라, 프로젝트 인셉션 단계 문서(비전, 요구사항, 구현 계획 등)는 프로젝트 내 **`docs/inception/`** 폴더에 체계적으로 작성 및 위치하도록 관리합니다.
> - **역공학(Reverse Engineering) 단계 반영**: 기존에 구현된 레거시/현행 코드베이스의 구조, DB 스키마, 수신 및 포워딩 로직을 분석하는 역공학 작업을 첫 단계로 수행합니다.
> - **Only Email 정책**: 기존 구현에 잔재할 수 있는 Slack 포워딩 관련 코드를 정리하고, 오직 이메일 전송(`Only Email`)에만 집중하도록 구조를 명확히 합니다.
> - **브로드캐스트 누락 / 해시코드 SMS 대응**: 시스템 브로드캐스트가 누락되거나 해시코드가 포함된 SMS에 대비하여 Content Provider 기반 SMS 수신함 폴링 및 파싱 검토/보완을 진행합니다.

## Open Questions

- 실기기 테스트 환경(에뮬레이터 및 실제 기기)에서 SMS 수신 및 이메일 전송 테스트가 가능한 상태인가요?

## Proposed Changes

### 1. 인셉션 문서 구조화 (`docs/inception/` 폴더)
- 비전(`VISION.md`), 요구사항(`REQUIREMENTS.md`), 구현 계획 등 인셉션 단계 문서를 프로젝트 내 `docs/inception/` 디렉토리에 생성 및 정리

### 2. 역공학 (Reverse Engineering) 및 코드베이스 분석
- 기존 구현된 주요 컴포넌트(`SmsReceiver`, `NotificationService`, `ForwardingManager`, `EmailForwardWorker`) 및 Room DB 스키마 분석
- 현재 구현 상태와 `VISION.md`, `REQUIREMENTS.md` 간의 차이점 및 개선점 식별

### 3. 코드 정리 및 아키텍처 점검 (Only Email 준수)
- 불필요한 Slack 전송 워커 및 관련 설정 정리 (`SlackForwardWorker.kt`, `SlackSender.kt` 등 점검)
- `ForwardingManager.kt`에서 이메일 전송 로직만 남기도록 정돈

### 4. SMS 수신 안정성 보완 (VISION.md 주의사항 반영)
- 표준 `BroadcastReceiver`(`SmsReceiver.kt`) 및 `NotificationListenerService` 외에, 필요시 Content Provider를 통한 SMS 조회/파싱 로직 점검 및 보완

### 5. 검증 및 테스트
- Gradle 빌드 확인 (`app:assembleDebug`)
- 핵심 비즈니스 로직(규칙 매칭, 이메일 워커 생성) 검증

## Verification Plan

### Automated Tests
- Gradle 빌드 검증 (`gradle_build("app:assembleDebug")`)

### Manual Verification
- 에뮬레이터 또는 실기기에서 키워드 설정 후 SMS 수신 시 이메일 포워딩 작동 여부 확인
- 디버그 콘솔(`DebugConsoleFragment`)을 통한 로그 확인
