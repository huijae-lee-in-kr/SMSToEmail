# SMSToEmail (SMS 포워딩 앱)

## 📌 프로젝트 소개
SMSToEmail은 특정 키워드가 포함된 SMS 수신 시 해당 메시지를 지정된 구글 계정(Gmail API)을 통해 이메일로 자동 전달하는 안드로이드 애플리케이션입니다.

> [!IMPORTANT]
> 본 프로젝트는 **AI-DLC (AI-Driven Development Life Cycle)** 개발 방법론을 엄격히 준수하여 요구사항 정의, 인셉션, 아키텍처 설계, TDD 유닛 테스트 검증, 실행 및 배포 전환까지 모든 단계가 체계적으로 수행 및 문서화되었습니다.

---

## 🏛️ AI-DLC 아티팩트 및 문서 구조 (`docs/`)
- **인셉션 단계 (`docs/inception/`)**
  - [VISION.md](docs/inception/VISION.md): 비전 및 주의사항 (해시코드/브로드캐스트 누락 SMS 파싱 대응)
  - [REQUIREMENTS.md](docs/inception/REQUIREMENTS.md): 기능적/비기능적 요구사항 정의서 (Gmail API 단일화, 규칙 내보내기/불러오기, 앱 버전 노출)
  - [IMPLEMENTATION_PLAN.md](docs/inception/IMPLEMENTATION_PLAN.md): 구현 계획서
- **실행 단계 (`docs/execution/`)**
  - [EXECUTION_REPORT.md](docs/execution/EXECUTION_REPORT.md): 실행 및 리팩토링 구현 보고서
- **검증 단계 (`docs/verification/`)**
  - [VERIFICATION_REPORT.md](docs/verification/VERIFICATION_REPORT.md): JUnit 5 (JUnit Jupiter) 기반 API 에러 코드 및 예외 처리 검증 명세 (100% Green, 20 passed)
- **전환 단계 (`docs/transition/`)**
  - [RELEASE_NOTES.md](docs/transition/RELEASE_NOTES.md): v0.0.7 릴리즈 노트 및 배포/운영 가이드

---

## 🚀 주요 기능
1. **Gmail API 전용 이메일 포워딩**: Google OAuth 인증 및 Gmail API를 활용한 안전한 전송 (`Only Email`)
2. **SMS 수신 안정성 강화**: `SmsReceiver`, `NotificationListenerService` 및 `SmsPollingWorker`(Content Provider 폴링)를 통한 미수신/해시코드 SMS 감지
3. **규칙 데이터 백업 및 복원**: 규칙, 키워드, 수신자 이메일 데이터를 JSON 포맷으로 내보내기(Export) 및 불러오기(Import)
4. **메인 화면 앱 버전 표시**: `MainFragment` 상에 현재 앱 버전(`v0.0.7`) 직관적 노출
5. **JUnit 5 Jupiter 유닛 테스트**: 20개 테스트 케이스 100% 통과 및 90%+ 커버리지 달성

---

## 🛠️ 빌드 및 환경 설정 (Setup & Build)
`local.properties` 파일에 아래 환경 변수를 설정합니다:
```properties
google_client_web_id=[Google Cloud Web Application Client ID]
```

### 빌드 및 테스트 명령어
```bash
# 디버그 빌드
./gradlew assembleDebug

# 유닛 테스트 실행 (JUnit 5 Jupiter)
./gradlew testDebugUnitTest

# 프로덕션 릴리즈 빌드 (keystore.jks 서명)
./gradlew assembleRelease
```
