# 🧮 세일 & 환율 계산기 (SaleRateCalc)

할인과 환율을 한 화면에서 바로 계산하는 가벼운 Android 계산기입니다.
**v1.1.0 (versionCode 2)** · 패키지 `com.jihoon.saleratecalc` · **최강 완전체 v2** 스택.

- 앱 이름: 한국어 **세일 & 환율** · 日本語 **割引 & 為替** · English **Sale & FX**
- 아이콘: 계산기 디스플레이에 **%**, 키에 **₩** 와 **$** 가 크게 보이는 네온 계산기 아이콘 (`downloads/saleratecalc-icon.png` 미리보기)

## 다운로드

| 항목 | 주소 |
|---|---|
| APK (v1.1.0) | https://github.com/reachman08/SaleRateCalc/raw/main/releases/SaleRateCalc-v1.1.0.apk |
| 업데이트 정보 | https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/update.json |
| 전체 통화 목록 (166개) | https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/currencies.json |

- APK 크기 **10,580,810 bytes** · SHA-256 `ea3f19b63cff152639c75f5a37a0d75dc26b33fab32d0d812ec5172aedbb9eb2`
- 서명: 로컬 디버그 키스토어 (`CN=Android Debug`) 인증서 SHA-256 `c9d343f03c6e3cedc580acb1ea4761026368fd5eb97e4aa7f78268c9e80313ca` (v1.0.0·SafeMemo 와 같은 키 — 덮어쓰기 설치 호환, 설정·기록 유지)

## 기능

### 1) 계산 탭 — 내장 4×4 키패드 할인 계산기
- **소프트 키보드가 뜨지 않는** 내장 4×4 숫자 키패드 (환율 탭과 같은 공용 컴포넌트):
  `7 8 9 ⌫` · `4 5 6 ⇄` · `1 2 3 ＋－×÷＝` · `0 00 . C`
- **통화 버튼**(깃발 + 현지 이름) → 세계 통화 166개 검색 선택 창. **원래 가격 상자**는 탭하면 활성 테두리로 강조.
- **할인율 상자** + 빠른 칩(10·20·30·50%) + `+추가할인` 토글 + 세금 알약(없음/8%/10%)이 모두 왼쪽.
- `⇄` 키: 원래 가격 → 할인율 → (추가 할인율) 입력 칸을 차례로 바꿔 입력 (22.5% 같은 소수도 가능).
- `＋－×÷＝` 키: 작은 연산 기호 줄(+ − × ÷ =)을 펼쳐 `1200+800=2000` 처럼 여러 상품 가격을 합산 (0으로 나누면 안전하게 안내).
- **결과 스트립**: 최종 금액(크게·굵게) · 아낀 금액 · 총 할인율 · 세금 줄 · **환산가**(`환산: ₩81,900 · $57.20`) · 왼쪽 `💾 저장` 1탭 저장.
- **중복 할인**: 20% → 추가 10% 처럼 순서대로 곱해 할인 (총 할인율 28%).

### 2) 환율 탭 — 참고 화면과 같은 내장 키패드 환율 변환기
- 윗줄: `환율 변환` 제목 + 오른쪽 `↻` 환율 새로고침 버튼.
- **보내는 통화 / 받는 통화** 두 줄: 각각 `[통화 버튼]` + `[숫자 상자]` (탭하면 입력 방향이 바뀌고 활성 테두리 강조, 소프트 키보드 없음).
- 정보 줄(오른쪽 정렬): `기준 시각: 2026.12.29 13:46` (오프라인이면 `● 오프라인` 표시) + `* 1 JPY = 8.19 KRW` 실시간 환율.
- 큰 4×4 키패드: `⌫` 지우기 · `⇅` 통화 맞바꾸기 · `＋－×÷＝` 연산 줄 · `C` 전체 지우기 · `.` 는 소수 없는 통화(KRW·JPY)에서는 흐리게 비활성.
- 환율 출처: `https://open.er-api.com/v6/latest/USD` (무료, API 키 없음) — **166개 통화 환율을 모두 저장**. DataStore 에 캐시해 오프라인에서도 마지막 환율로 동작.

### 3) 세계 통화 166개 — 검색 선택 창
- 머리글: `보내는 통화` / `받는 통화` / `통화` (KO·JA·EN) + `?` 도움말.
- **검색창**: 현지 이름(KO/JA/EN)·ISO 코드(`JPY`, `KRW`, `AFN`…)·기호로 즉시 거르기.
- **목록**: 깃발 + 이름 + ISO 코드 + 오른쪽 라디오 버튼. 맨 위 **즐겨찾기**(기본 KRW·USD·JPY) → **모든 통화** 이름순(콜레이터 정렬).
- 아래 두 버튼 **`목록 편집` | `취소`**: 목록 편집을 누르면 체크박스 모드로 바뀌어 즐겨찾기를 고정/해제(최소 2개). 완료를 누르면 다시 라디오 모드.
- 데이터: `releases/currencies.json` = `open.er-api.com` 이 주는 **ISO 4217 166개 통화** 전체(code·symbol·nameKo·nameJa·nameEn·decimals·flag), 같은 파일을 `app/src/main/assets/currencies.json` 에도 내장해 **오프라인 첫 실행부터 모든 통화 선택 가능**. 설정의 `↻ 통화 목록 업데이트 (GitHub)` 로 최신 목록을 다시 받음.

### 4) 기록 탭 — Room DB 계산 기록
- 저장한 계산 카드: 자동 라벨, 시각, 원래 가격, 할인 %, 추가 할인, 세금, 최종 금액, 아낀 금액, 즐겨찾기 통화 환산.
- 카드마다 **1탭 삭제**, 목록 위 `전체 삭제`는 한 번 더 눌러 확인.

### 5) 설정 탭
- **언어**: 한국어 / 日本語 / English — `values/`, `values-ja/`, `values-en/` 문자열 100% 동기화(108키 동일). 바꾸면 화면이 즉시 다시 열립니다.
- **기본 세금 모드**: 세금 없음 / 8% / 10% (DataStore 저장).
- **즐겨찾기 통화**: 고정된 통화 칩(탭하면 해제, 최소 2개) + 전체/즐겨찾기 개수 표시. 고정/해제는 통화 선택 창의 ‘목록 편집’에서도 가능.
- **`↻ 통화 목록 업데이트 (GitHub)`**: `releases/currencies.json` 최신 목록 받기. 실패하면 내장 166개 목록으로 안전하게 대체.
- **`↻ 환율 새로고침`** + 최근 환율 시각.
- **오류 로그**: `files/last_crash.txt` 보기 / 📋 1탭 복사 / 📤 파일 내보내기(FileProvider + `ACTION_SEND`) / 지우기. 잡지 못한 예외는 시간·버전·기기·스레드·스택을 로컬 파일에만 기록합니다.
- **버전** `v1.1.0 (빌드 2)` + **`GitHub 업데이트 확인`**: `releases/update.json` 확인 → 새 버전이면 노트 표시 → 다운로드(진행률) → SHA-256 검증 → 시스템 설치기로 전달.

## 스택 — 최강 완전체 v2

- **언어/UI**: Kotlin 2.0.21 + Jetpack Compose + Material 3 (다크/라이트 자동, 큰 글씨 타이포그래피)
- **아키텍처**: StateFlow 기반 단방향 데이터 흐름(UDF) — `UiState` + `UiEvent` + `MainViewModel` + `Repository`
- **저장소 분리**: Room DB(= 계산 기록 전용) / Preferences DataStore(= 설정·캐시: language, defaultTaxMode, activeCurrencies, cachedFx, extraCurrencies) / assets `currencies.json`(내장 전체 통화)
- **내비게이션**: Type-safe Compose Navigation 2.8.5 (`@Serializable` 경로 객체, `kotlinx.serialization`)
- **DI**: 가벼운 수동 `AppContainer` + `ViewModelProvider.Factory` (Hilt 미사용)
- **빌드 고정**: Version Catalog(`gradle/libs.versions.toml`) + Compose BOM `2024.12.01` + KSP `2.0.21-1.0.28` + Gradle Wrapper `8.10.2` 고정
- **release 설정**: `isMinifyEnabled = true` + `isShrinkResources = true` + `proguard-rules.pro`. 기본 배포 빌드는 디버그 키 서명 `assembleDebug`.
- **네트워크**: `HttpURLConnection` (HTTPS, `Dispatchers.IO`) — 환율 open.er-api.com, 통화·업데이트 목록 GitHub raw
- **제외**: ktlint/Detekt, LeakCanary/StrictMode, Crashlytics, 멀티 모듈, Baseline Profile, 무거운 UI 테스트

## 권한

| 권한 | 용도 |
|---|---|
| `INTERNET` | 환율(open.er-api.com)과 통화·업데이트 목록(GitHub) 받기 |
| `ACCESS_NETWORK_STATE` | 네트워크가 없을 때 저장된 환율로 빠르게 대체 |
| `REQUEST_INSTALL_PACKAGES` | 설정의 GitHub 업데이트로 내려받은 APK를 시스템 설치기에 넘기기 |

금액·메모·기록은 휴대폰 안에만 저장되며 어떤 서버로도 보내지 않습니다.

## 검증 결과 (v1.1.0)

- **단위 테스트** `testDebugUnitTest`: **95개 전부 통과** (실패 0 · 오류 0 · 건너뜀 0)
  - `KeypadExpressionTest` 36 · `FxEngineTest` 13 · `CalcEngineTest` 12 · `MoneyFormatTest` 10 · `CurrencyJsonTest` 8 · `UpdateSecurityTest` 6 · `InputSanitizerTest` 5 · `ConversionCodecTest` 3 · `CrashLogFormatTest` 2
- **`lintDebug`**: **0 errors, 43 warnings** (의존성 업데이트 알림·미사용 리소스 3건 등 경고만)
- **`assembleDebug`**: 성공 → `releases/SaleRateCalc-v1.1.0.apk`, `downloads/SaleRateCalc-v1.1.0.apk` (바이트 동일 `cmp`)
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
> 한 번에 세 작업을 동시에 돌리면 Gradle 데몬 메모리가 부족해 질 수 있어(4GB RAM), `gradle.properties` 에서 `-Xmx1280m` · `--workers.max=1` · `in-process` Kotlin 컴파일로 낮추고 작업 단위로 실행했습니다.

## 폴더 구조

```
saleratecalc/
├─ gradle/libs.versions.toml            # Version Catalog
├─ gradle/wrapper/ · gradlew            # Gradle Wrapper 8.10.2 고정
├─ app/build.gradle.kts                 # AGP 8.7.3 · Compose · KSP · R8 release
├─ app/proguard-rules.pro               # R8 규칙 (Room/serialization/Navigation/JSON/Compose)
├─ app/src/main/assets/currencies.json  # 세계 통화 166개 내장 목록 (오프라인 대비)
├─ app/src/main/java/com/jihoon/saleratecalc/
│  ├─ MainActivity.kt · SaleRateApp.kt · CrashLogger.kt
│  ├─ core/        # 순수 Kotlin 로직 (단위 테스트 대상)
│  │   CalcEngine · MoneyFormat · FxEngine · Currency · CurrencyJson · InputSanitizer
│  │   KeypadExpression · ConversionCodec · CrashLogFormat · UpdateSecurity
│  ├─ data/        # SettingsRepository(DataStore) · History(Room) · Network(FxApi/GithubSync)
│  ├─ update/      # AppUpdateManager · UpdateFileProvider
│  └─ ui/          # MainViewModel(UiState/Event) · AppContainer · AppNav · MainScreen
│     Keypad(공용 4×4 키패드·통화 선택 창) · CalcTab · FxTab · HistoryTab · SettingsTab · Theme
├─ app/src/main/res/                    # values / values-ja / values-en · mipmap(adaptive + PNG)
├─ app/src/test/java/.../core/          # JUnit 단위 테스트 9개 파일 (95개)
├─ tools/make_icon.py                   # 런처 아이콘 생성 스크립트
└─ releases/                            # APK · update.json · currencies.json(166개)
```

## 버전 기록

| 버전 | 날짜 | 내용 |
|---|---|---|
| 1.0.0 (1) | 2026-12-29 | 첫 출시 — 할인·세금·환율 계산, Room 기록, DataStore 설정, 타입 안전 내비게이션, 아이콘 %,₩,$, 로컬 오류 로그, GitHub 통화·업데이트 |
| 1.1.0 (2) | 2026-12-29 | 환율 탭·계산 탭에 공용 4×4 내장 숫자 키패드(소프트 키보드 없음), ＋－×÷＝ 연산 줄, 세계 통화 166개 검색 선택 창(즐겨찾기·목록 편집), 전체 통화 목록 앱 내장, 환율 166개 전부 저장 |
