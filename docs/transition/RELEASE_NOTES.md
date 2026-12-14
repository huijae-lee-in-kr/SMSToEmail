# SMSToEmail 앱 릴리즈 및 전환 보고서 (Transition & Release Notes)

본 문서는 AI-DLC(AI-Driven Development Life Cycle) 방법론의 최종 단계인 **Transition (전환 및 배포)** 단계의 결과물과 릴리즈 정보를 기록합니다.

---

## 1. 릴리즈 개요 (Release Overview)
- **앱 이름**: SMSToEmail (SMS Forwarder)
- **버전**: v0.0.5 (Release Build)
- **주요 변경 사항**:
  - **Gmail API 단일화**: SMTP(앱 비밀번호) 방식을 제거하고 오직 Gmail API (OAuth) 기반의 안전한 이메일 전송 체계 확립
  - **Only Email 정책**: 미사용 Slack 전송 레거시 코드 및 관련 설정 전면 정리
  - **SMS 수신 안정성 강화**: 해시코드 및 브로드캐스트 누락 SMS에 대비한 Content Provider 기반 폴링 워커(`SmsPollingWorker`) 구현
  - **AI-DLC 아티팩트 완비**: `docs/inception/`, `docs/execution/`, `docs/verification/`, `docs/transition/` 문서 체계 구축

## 2. 빌드 및 배포 산출물 (Build Artifacts)
- **Release APK**: `app/build/outputs/apk/release/app-release.apk`
- **Build Status**: 정상 빌드 성공 (`app:assembleRelease` Pass)

## 3. 배포 및 운영 가이드 (Deployment & Operation Guide)
1. **구글 계정 로그인**: 앱 실행 후 Google 계정(OAuth)을 연동하여 Gmail API 전송 권한을 승인합니다.
2. **권한 허용**: SMS 수신 및 읽기(`RECEIVE_SMS`, `READ_SMS`), 알림 액세스 권한을 허용합니다.
3. **규칙 설정**: 포워딩할 키워드와 수신할 이메일 주소를 등록합니다.
4. **백그라운드 작동**: WorkManager 및 `SmsPollingWorker`를 통해 백그라운드 및 절전 모드에서도 안정적으로 SMS를 감지하여 이메일로 포워딩합니다.
