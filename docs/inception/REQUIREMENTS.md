# SMS 포워딩 앱 - 요구사항 정의서 (Requirements Specification)

## 1. 개요
본 문서는 SMSToEmail 앱의 기능적 및 비기능적 요구사항을 정의합니다. 본 프로젝트는 AI-DLC(AI-Driven Development Life Cycle) 방법론을 기반으로 개발 및 유지보수됩니다.

---

## 2. 기능적 요구사항 (Functional Requirements)

### 2.1. SMS 수신 및 감지 (SMS Reception & Monitoring)
- **FR-01 (표준 수신)**: 시스템 브로드캐스트(`Telephony.Sms.Intents.SMS_RECEIVED_ACTION`)를 통해 실시간으로 수신되는 SMS를 감지합니다.
- **FR-02 (대체 수신 / 폴링)**: 해시코드가 부착되어 있거나 시스템 브로드캐스트가 누락되는 SMS에 대응하기 위해, 알람(Alarm) 또는 주기적 작업(WorkManager / Content Provider 쿼리)을 통한 SMS 수신함 파싱 기능(`SmsPollingWorker`)을 지원해야 합니다.
- **FR-03 (알림 리스너 수신)**: `NotificationListenerService`를 통해 수신된 SMS 알림을 감지하여 포워딩 대상으로 처리할 수 있어야 합니다.
- **FR-04 (중복 처리 방지)**: 동일한 SMS가 여러 수신 경로를 통해 중복 처리되는 것을 방지하기 위한 캐싱 메커니즘을 제공합니다.

### 2.2. 키워드 및 규칙 관리 (Rule Management)
- **FR-05 (키워드 설정)**: 사용자가 지정한 키워드가 SMS 본문에 포함되어 있는지 검사하는 필터링 규칙을 관리할 수 있습니다.
- **FR-06 (수신자(Email) 관리)**: 규칙별로 매칭될 이메일 수신처(Recipient)를 등록, 수정, 삭제할 수 있습니다.
- **FR-07 (내보내기 및 불러오기 - Export & Import)**: 사용자가 설정한 규칙, 키워드, 수신자 이메일 데이터를 JSON 파일 형태로 백업(Export)하거나 복원(Import)할 수 있어야 합니다.

### 2.3. 이메일 전송 (Email Forwarding - Only Gmail API)
- **FR-08 (이메일 전용 포워딩)**: 키워드 조건에 일치하는 SMS 수신 시, 해당 내용을 지정된 이메일 주소로 전송합니다 (`Only Email`).
- **FR-09 (Gmail API 전용 연동)**: 이메일 전송은 SMTP(앱 비밀번호) 방식을 배제하고, **오직 Gmail API (OAuth 인증)** 방식만을 사용하여 안전하게 전송합니다.
- **FR-10 (WorkManager 연동)**: 네트워크 상태 및 재시도 정책(`BackoffPolicy`)을 고려하여 안정적인 백그라운드 이메일 전송을 수행합니다.

### 2.4. UI 및 사용자 편의성 (UI & Usability)
- **FR-11 (앱 버전 노출)**: Main 화면(`MainFragment`)에 현재 앱 버전(`BuildConfig.VERSION_NAME`)을 직관적으로 노출해야 합니다.

### 2.5. 이력 및 디버그 로깅 (History & Debugging)
- **FR-12 (전송 이력 저장)**: SMS 포워딩 성공 및 실패 이력을 로컬 데이터베이스(Room)에 기록하고 조회할 수 있습니다.
- **FR-13 (디버그 콘솔)**: 앱 동작 상태와 수신/필터링/전송 과정을 모니터링할 수 있는 디버그 로그 뷰어를 제공합니다.

---

## 3. 비기능적 요구사항 (Non-Functional Requirements)

- **NFR-01 (안정성)**: 백그라운드 환경에서도 WorkManager 및 포그라운드 서비스를 통해 안정적으로 작동해야 합니다.
- **NFR-02 (보안성)**: Google OAuth 계정 인증 및 Gmail API를 통해 보안성을 강화하고 안전하게 이메일을 전송합니다.
- **NFR-03 (유지보수성)**: AI-DLC 방법론에 맞추어 명확한 문서화(`README.md`, `VISION.md`, `REQUIREMENTS.md`, `IMPLEMENTATION_PLAN.md`)와 모듈화된 구조를 유지합니다.
