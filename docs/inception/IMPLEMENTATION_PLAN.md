# SMSToEmail 요구사항 변경 및 추가 기능 구현 계획 (AI-DLC 기반)

본 계획은 사용자가 요청한 신규 요구사항(**1. Main 화면 앱 버전 노출, 2. 아이템별(이메일, 키워드) 규칙 데이터 내보내기 및 불러오기**)을 반영하여 AI-DLC 방법론에 따라 구현 및 검증하기 위한 계획입니다.

## User Review Required

> [!IMPORTANT]
> - **프로젝트 내 문서화 (`docs/inception/`)**: 구현 계획서 및 요구사항 정의서 등 인셉션 단계 문서는 프로젝트 내 `docs/inception/` 하위에 위치하도록 동기화 및 관리합니다.
> - **Main 화면 앱 버전 노출**: `MainFragment` 화면에 현재 앱 버전(`BuildConfig.VERSION_NAME`)을 표시합니다.
> - **데이터 내보내기 및 불러오기 (Export & Import)**: 사용자가 설정한 규칙, 키워드, 수신자 이메일 데이터를 JSON 파일 형태로 백업(Export)하거나 복원(Import)할 수 있는 기능을 구현합니다.
> - **문서 동기화**: 계획이 수정됨에 따라 인셉션(`docs/inception/`) 및 실행(`docs/execution/`) 단계 문서들도 함께 업데이트됩니다.

## Open Questions

- 내보내기/불러오기 파일 포맷은 표준 JSON 형태를 사용하는 것으로 진행하면 될까요?

## Proposed Changes

### 1. 인셉션 문서 동기화 (`docs/inception/`)
- `docs/inception/REQUIREMENTS.md` 및 `docs/inception/IMPLEMENTATION_PLAN.md`에 신규 요구사항(버전 노출, 내보내기/불러오기) 반영

### 2. Main 화면 앱 버전 노출 구현
- `fragment_first.xml`에 버전 표시용 TextView 추가
- `MainFragment.kt`에서 `BuildConfig.VERSION_NAME` 바인딩

### 3. 규칙 데이터 내보내기 및 불러오기 (Export / Import) 구현
- 규칙 세트(RuleSet, Keyword, Recipient) 데이터를 JSON으로 직렬화/역직렬화하는 로직 구현
- 파일 저장/읽기 (Storage / Document Intent 또는 내부 저장소 공유) 처리
- UI 연동 (설정 화면 또는 메인 화면에 내보내기/불러오기 버튼 추가)

### 4. 실행 및 검증 보고서 업데이트 (`docs/execution/`)
- `docs/execution/EXECUTION_REPORT.md`에 신규 기능 구현 및 빌드/테스트 결과 기록

## Verification Plan

### Automated Tests
- 단위 테스트 실행 (`app:testDebugUnitTest`)

### Manual Verification
- Main 화면에 앱 버전 표시 확인
- 규칙 데이터 Export 후 JSON 파일 생성 확인 및 Import 후 DB 정상 복원 확인
