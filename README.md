# 🧮 세일 & 환율 계산기 (SaleRateCalc)

할인과 환율을 한 화면에서 바로 계산하는 가벼운 Android 계산기입니다.
**v1.0.0 (versionCode 1)** · 패키지 `com.jihoon.saleratecalc` · **최강 완전체 v2** 스택.

- 앱 이름: 한국어 **세일 & 환율** · 日本語 **割引 & 為替** · English **Sale & FX**
- 아이콘: 계산기 디스플레이에 **%**, 키에 **₩** 와 **$** 가 크게 보이는 네온 계산기 아이콘 (`downloads/saleratecalc-icon.png` 미리보기)

## 다운로드

| 항목 | 주소 |
|---|---|
| APK (v1.0.0) | https://github.com/reachman08/SaleRateCalc/raw/main/releases/SaleRateCalc-v1.0.0.apk |
| 업데이트 정보 | https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/update.json |
| 추가 통화 목록 | https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/currencies.json |

- APK 크기 **10,499,654 bytes** · SHA-256 `49d69021ab0616f1c1969179569d500d73083cfabd1b14512b3a65ca0d408c21`
- 서명: 로컬 디버그 키스토어 (`CN=Android Debug`) 인증서 SHA-256 `c9d343f03c6e3cedc580acb1ea4761026368fd5eb97e4aa7f78268c9e80313ca` (SafeMemo 와 같은 키 — 덮어쓰기 설치 호환)

## 기능

### 1) 계산 탭 — 할인 + 환율 한눈에
- 왼손 엄지 구역 우선 배치: 통화 알약(₩·$·¥ …), 빠른 할인 칩(5/10/15/20/30/50%), `+ 추가 할인` 토글, 세금 알약(세금 없음 / 8% / 10%)이 모두 **왼쪽**에 있습니다.
- 가격은 통화에 맞는 숫자 키보드로 입력(¥·₩ 는 정수, $ 는 소수 둘째 자리). 할인율은 직접 입력(소수 1자리) + 슬라이더.
- **중복 할인**: 20% → 추가 10% 처럼 순서대로 곱해 할인 (총 할인율 28% 표시). 실제 총 할인율도 함께 표시.
- **큰 결과 카드**: 최종 금액 · 아낀 금액 · 세금 금액(세금 모드가 8%·10% 일 때). 통화 표준 표기 `₩10,000`, `$10.00`, `¥1,000`. 세금은 입력한 가격(할인 후 금액)에 더해집니다.
- **다른 통화로 보면**: 최종 금액을 활성 통화로 즉시 환산해 보여줍니다 (실시간 환율).
- **1탭 저장**: 왼쪽 정렬 `💾 저장` 버튼. 메모 입력은 선택이며 비워 두고 눌러도 자동 라벨로 바로 저장됩니다 (팝업 없음).

### 2) 환율 탭 — 양방향 환율 계산기
- 활성 통화 사이를 양쪽 금액 입력칸으로 자유롭게 변환 (위를 고치면 아래, 아래를 고치면 위).
- 왼쪽 `⇅ 방향 바꾸기`, `↻ 환율 새로고침` 버튼.
- `100엔 = ₩819`, `1달러 = ₩1,432` 같은 기준 환율과 최근 받은 시각, **온라인 / 오프라인(저장된 환율)** 배지.
- 환율 출처: `https://open.er-api.com/v6/latest/USD` (무료, API 키 없음). DataStore 에 캐시해 오프라인에서도 마지막 환율로 동작.

### 3) 기록 탭 — Room DB 계산 기록
- 저장한 계산 카드: 메모(또는 자동 라벨), 시각, 원래 가격, 할인 %, 추가 할인, 세금, 최종 금액, 아낀 금액, 다른 통화 환산.
- 카드마다 **1탭 삭제**, 목록 위 `전체 삭제`는 한 번 더 눌러 확인(인라인 확인, 별도 팝업 없음).

### 4) 설정 탭
- **언어**: 한국어 / 日本語 / English — `values/`, `values-ja/`, `values-en/` 문자열을 100% 동기화(하드코딩 없음). 바꾸면 화면이 즉시 다시 열립니다.
- **기본 세금 모드**: 세금 없음 / 8% / 10% (DataStore 저장).
- **사용할 통화**: 내장 KRW·USD·JPY + GitHub 에서 받은 추가 통화를 켜고 끔 (최소 2개).
- **`↻ 통화 목록 업데이트 (GitHub)`**: `releases/currencies.json` 을 받아 EUR·GBP·CNY·TWD·THB·VND·CAD·AUD 8종을 추가. 실패하면 내장 3종으로 안전하게 대체.
- **`↻ 환율 새로고침`** + 최근 환율 시각.
- **오류 로그**: `files/last_crash.txt` 보기 / 📋 1탭 복사 / 📤 파일 내보내기(FileProvider + `ACTION_SEND`) / 지우기. 잡지 못한 예외는 시간·버전·기기·스레드·스택을 로컬 파일에만 기록합니다.
- **버전** `v1.0.0 (빌드 1)` + **`GitHub 업데이트 확인`**: `releases/update.json` 확인 → 새 버전이면 노트 표시 → 다운로드(진행률) → SHA-256 검증 → 시스템 설치기로 전달.

## 스택 — 최강 완전체 v2

- **언어/UI**: Kotlin 2.0.21 + Jetpack Compose + Material 3 (다크/라이트 자동, 큰 글씨 타이포그래피)
- **아키텍처**: StateFlow 기반 단방향 데이터 흐름(UDF) — `UiState` + `UiEvent` + `MainViewModel` + `Repository`
- **저장소 분리**: Room DB(= 계산 기록 전용) / Preferences DataStore(= 설정·캐시: language, defaultTaxMode, activeCurrencies, cachedFx, extraCurrencies)
- **내비게이션**: Type-safe Compose Navigation 2.8.5 (`@Serializable` 경로 객체, `kotlinx.serialization`)
- **DI**: 가벼운 수동 `AppContainer` + `ViewModelProvider.Factory` (Hilt 미사용)
- **빌드 고정**: Version Catalog(`gradle/libs.versions.toml`) + Compose BOM `2024.12.01` + KSP `2.0.21-1.0.28` + Gradle Wrapper `8.10.2` 고정
- **release 설정**: `isMinifyEnabled = true` + `isShrinkResources = true` + `proguard-rules.pro` (Room/serialization/Navigation/JSON/Compose 규칙). 기본 배포 빌드는 디버그 키 서명 `assembleDebug`.
- **네트워크**: `HttpURLConnection` (HTTPS, `Dispatchers.IO`) — 환율 open.er-api.com, 통화·업데이트 목록 GitHub raw
- **제외**: ktlint/Detekt, LeakCanary/StrictMode, Crashlytics, 멀티 모듈, Baseline Profile, 무거운 UI 테스트

## 권한

| 권한 | 용도 |
|---|---|
| `INTERNET` | 환율(open.er-api.com)과 통화·업데이트 목록(GitHub) 받기 |
| `ACCESS_NETWORK_STATE` | 네트워크가 없을 때 저장된 환율로 빠르게 대체 |
| `REQUEST_INSTALL_PACKAGES` | 설정의 GitHub 업데이트로 내려받은 APK를 시스템 설치기에 넘기기 |

금액·메모·기록은 휴대폰 안에만 저장되며 어떤 서버로도 보내지 않습니다.

## 검증 결과 (v1.0.0)

- **단위 테스트** `testDebugUnitTest`: **58개 전부 통과** (실패 0 · 오류 0 · 건너뜀 0)
  - `CalcEngineTest` 12 · `MoneyFormatTest` 9 · `FxEngineTest` 13 · `CurrencyJsonTest` 8 · `UpdateSecurityTest` 6 · `InputSanitizerTest` 5 · `CrashLogFormatTest` 2 · `ConversionCodecTest` 3
- **`lintDebug`**: **0 errors, 44 warnings** (의존성 업데이트 알림·사용 안 하는 문자열 몇 개 등 경고만)
- **`assembleDebug`**: 성공 → `releases/SaleRateCalc-v1.0.0.apk`, `downloads/SaleRateCalc-v1.0.0.apk` (바이트 동일 `cmp`)
- **실주소 확인**: `update.json`·`currencies.json`·APK 모두 GitHub raw HTTP 200 및 로컬 파일과 `cmp` 완전 일치

### 빌드 명령 (메모리 4GB 환경)
```bash
export JAVA_HOME=/workspace/.toolchain/jdk
export ANDROID_HOME=/workspace/.toolchain/sdk
export GRADLE_USER_HOME=/workspace/.toolchain/gradle-home
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew lintDebug
```
> 한 번에 세 작업을 동시에 돌리면 Gradle 데몬 메모리가 부족해 질 수 있어(4GB RAM), `gradle.properties` 에서 `-Xmx1280m` · `--max-workers=1` · `in-process` Kotlin 컴파일로 낮추고 작업 단위로 실행했습니다.

## 폴더 구조

```
saleratecalc/
├─ gradle/libs.versions.toml            # Version Catalog
├─ gradle/wrapper/ · gradlew            # Gradle Wrapper 8.10.2 고정
├─ app/build.gradle.kts                 # AGP 8.7.3 · Compose · KSP · R8 release
├─ app/proguard-rules.pro               # R8 규칙 (Room/serialization/Navigation/JSON/Compose)
├─ app/src/main/java/com/jihoon/saleratecalc/
│  ├─ MainActivity.kt · SaleRateApp.kt · CrashLogger.kt
│  ├─ core/        # 순수 Kotlin 로직 (단위 테스트 대상)
│  │   CalcEngine · MoneyFormat · FxEngine · Currency · CurrencyJson · InputSanitizer
│  │   ConversionCodec · CrashLogFormat · UpdateSecurity
│  ├─ data/        # SettingsRepository(DataStore) · History(Room) · Network(FxApi/GithubSync)
│  ├─ update/      # AppUpdateManager · UpdateFileProvider
│  └─ ui/          # MainViewModel(UiState/Event) · AppContainer(AppContainer.kt) · AppNav
│     MainScreen · CalcTab · FxTab · HistoryTab · SettingsTab · Theme
├─ app/src/main/res/                    # values / values-ja / values-en · mipmap(adaptive + PNG)
├─ app/src/test/java/.../core/          # JUnit 단위 테스트 8개 파일 (58개)
├─ tools/make_icon.py                   # 런처 아이콘 생성 스크립트
└─ releases/                            # APK · update.json · currencies.json
```

## 버전 기록

| 버전 | 날짜 | 내용 |
|---|---|---|
| 1.0.0 (1) | 2026-12-29 | 첫 출시 — 할인·세금·환율 계산, Room 기록, DataStore 설정, 타입 안전 내비게이션, 아이콘 %,₩,$, 로컬 오류 로그, GitHub 통화·업데이트 |
