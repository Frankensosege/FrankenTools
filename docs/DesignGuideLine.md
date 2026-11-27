# Looking for Me — 프로젝트 개발 가이드라인

---

## 1. 프로젝트 개요
### 1-1. 개요
본 프로젝트는 Android 9(API 28) 이상 기기 내 로컬 저장소(On-device)에서 작동하는 고성능 측정 툴로 스마트폰의 카메라와 센서를 이용해 임의의 사물을 선택하고, 사물까지의 거리 및 실제 크기를 추정하는 하고, 별도 도구 기능으로 나침반과 수평계를 제공하여 선택한 사물을 중심으로 작업공간의 측정값을 저장하는 기능을 제공한다.
| 항목 | 내용 |
|------|------|
| 앱 이름 | 프랑켄툴즈(Franken Tools) |
| 패키지 | `com.frankensosege.frankentools` |
| 플랫폼 및 UI| Android (Kotlin + 100% Jetpack Compose, @Preview 포함, 가로/세로 양방향 지원) |
| 최소 SDK / 타겟 SDK / ABI | minSdk 28 (Android 9.0) / targetSdk 36 (Android 16) / arm64-v8a 필수 |
| 아키텍처 | MVVM (MutableStateFlow/StateFlow + collectAsStateWithLifecycle) + Kotlin Coroutines (Dispatchers.Default/IO) + Room DB|
| 센서 | Rotation Vector · Magnetic Field · Declination, Accelerometer · Gyroscope · Sensor Fusion · Pitch/Roll |
| 외부라브러리(AI)| Object Detection(EfficientDet-Lite0 INT8, 대안 YOLOX-Nano), Object Selection(Interactive Segmentation), Depth Primary(ARCore Raw Depth, optional), Depth Fallback(MiDaS v2.1 Small) |
| 스토어·광고·업데이트 | AdMob(배너·전면 + 테스트 기기 제한), Google Play In-App Update(FLEXIBLE 백그라운드 다운로드 후 재실행 안내) |
| 다국어 | Room DB 기반 동적 문자열 관리 (AppStrings) |
| 코드 품질 | Room DB(AppStrings) 기반 동적 문자열 관리(EN/KO/JA/ZH 4종), Slack Compose Lint 규칙 전면 준수  |


### 1-2. 목적 및 기능

| 기능 | 주요 기능 | 구현 기반 |
|---|---|---|
| 오브젝트 측정 | 카메라 화면에서 대상 선택, 대상 분할, 거리·가로·세로·깊이 추정 | Camera / ARCore Depth / AI Segmentation / 3D Geometry |
| | 카메라 프리뷰에서 대상 선택 | 자동 감지 박스 선택 및 터치 기반 Interactive Segmentation Mask |
| | (대표/표면/중심) 및 가로·세로·깊이 추정,측정 품질(양호/주의/측정 불가) 표시 | ARCore Raw Depth + 3D Geometry(Point Cloud, Outlier 제거, Plane Fitting, PCA/OBB)|
| | [미리보기] 진입 및 합성 이미지 저장 연계. | |
| 나침반 | 방위각 0~359.9°, N·E·S·W 표시, 자기 북쪽·진북 표시, 센서 정확도·보정 및 자기장 간섭 경고, 가로/세로 회전 축 보정. | Android Sensor Framework |
| 수평계 | Roll/Pitch, 0.0° 기준 편차, 허용 오차(±0.5°, ±1.0°, ±2.0° 등) 기반 수평 상태 표시 | Accelerometer / Rotation Vector / Gyroscope |
| 측정 기록 | 측정 결과, 단위, 거리, 기기·센서 상태 저장 | Room (후속 구현) |
| 설정 | 사용 언어, 단위, 정확도 표시, 진북 사용, 수평 허용 오차, 측정 품질 안내 | DataStore 또는 SharedPreferences |

---

## 2. 기술 스택 및 아키텍처 제약 사항 및 지원 OS 및 최소 기기 사양
### 2.1 기술 스택 및 아키텍처 제약 사항
안드로이드 시니어 개발자로서 클로드(Claude)는 코드를 생성하거나 검토할 때 반드시 다음 지침을 엄격히 준수해야 합니다.

1. **UI 프레임워크:** 100% Jetpack Compose + @Preview 포함(가로/세로 프리뷰 권장) 및 가로/세로 반응형 레이아웃 적용.
2. **코드 틴팅 규칙:** Slack Compose Lint 규칙 전면 준수.
   - 예: 컴포저블의 가시성 규칙, 무분별한 `remember` 내 객체 할당 금지, `Modifier` 파라미터는 첫 번째 선택적 파라미터로 전달 및 기본값 제공(`modifier: Modifier = Modifier`), 람다 인자 최적화 등.
3. **아키텍처 패턴:** MVVM(MutableStateFlow/StateFlow + collectAsStateWithLifecycle) 단방향 데이터 흐름 적용.
4. **비동기 및 동시성:** 비동기/AI/파일 입출력 연산은 코루틴(Dispatchers.Default 또는 Dispatchers.IO)에서 수행.
5. 앱 내 모든 노출 텍스트는 하드코딩 없이 Room DB(AppStrings)로 관리하고 설정 언어에 따라 즉시 반영.
6. **화면 방향 양방향 지원:** 전 화면 가로(Landscape) / 세로(Portrait) 모드를 모두 지원하며, Activity screenOrientation 고정을 지양하고 회전 시 ViewModel StateFlow로 상태(측정 결과, 입력 파일명, 선택 포맷 JPEG/PNG, 설정값 등)를 보존함. 모든 Composable에 세로/가로 @Preview를 포함.

### 2.2 Android API 설정

| 항목 | 설정 | 이유 |
|---|---:|---|
| `minSdk` | 28 (Android 9.0) | ARCore Depth 기능을 사용하는 측정 모듈의 최소 실행 기준 |
| `targetSdk` | 36 (Android 16) | 2026-08-31 이후 Google Play 신규 앱·업데이트 제출 요구사항 |
| `compileSdk` | 36 | Target API와 동일한 SDK로 시작 |
| Java / Kotlin JVM target | 17 | 현재 Android Gradle Plugin 계열의 권장 기준 |
| ABI | `arm64-v8a` 필수 | ARCore 64-bit 배포 요건을 충족하는 기본 ABI |

**중요:** ARCore Optional 앱은 일반적으로 더 낮은 `minSdk`로도 배포할 수 있지만, 이 앱은 ARCore 기반 측정 기능을 핵심 기능으로 포함하므로 `minSdk 24`를 기준으로 통일한다. ARCore 기능 실행은 Android 버전뿐 아니라 Google이 인증한 ARCore 지원 기기인지에 따라 달라진다.

### 2.3 기기 최소사양 정책

ARCore가 모든 Android 기기에서 동작하는 것은 아니다. 따라서 OS 버전만으로 지원 여부를 판정하지 않고 런타임에 ARCore 지원 여부를 확인한다.

| 구분 | 최소 지원 기준 | 권장 기준 |
|---|---|---|
| OS | Android 7.0 / API 24 | Android 10 이상 |
| CPU | 64-bit ARM | 최근 중급 이상 64-bit SoC |
| RAM | 4GB (기능별 제한 모드) | 6GB 이상 |
| 카메라 | 후면 카메라, 초점 조절 지원 권장 | 자동초점(AF), 안정적인 노출 |
| GPU | ARCore 지원 기기 GPU | OpenGL ES 3.0 이상 지원 기기 |
| 센서 | 가속도계 | 가속도계 + 자이로스코프 + 자기장 센서 |
| AR | ARCore 지원 기기 | ARCore Depth API 지원 기기 |
| 저장 공간 | 앱 및 모델 파일 저장 공간 | 모델 포함 여유 공간 1GB 이상 |

위 RAM·CPU 권장치는 Google의 ARCore 공식 최소사양 인증값이 아니라, 카메라·Depth·AI 추론을 함께 실행하기 위한 **제품 설계 기준**이다. 실제 지원 기기는 ARCore 지원 기기 목록 및 앱 내 기기 테스트 결과로 확정한다.

### 2.4 기능별 하드웨어 의존성

- 오브젝트 측정: 카메라 필수, ARCore 지원 여부 확인 필요. Depth API 미지원 시 측정 기능을 제한하거나 대체 모드로 전환한다.
- 나침반: 회전 벡터(TYPE_ROTATION_VECTOR) 센서 또는 가속도계 + 자기장 센서가 필요하다. 자기장 센서(TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD)가 없으면 나침반 기능을 비활성화하고 사용자에게 알린다.
- 수평계: 가속도계(TYPE_ACCELEROMETER)가 필요하다. 자이로스코프는(TYPE_GYROSCOPE) 동작 중 안정성 향상을 위한 보조 센서이며 필수로 강제하지 않는다.
- 진북: 자기 편각 계산에 위치 정보가 필요하다. 사용자가 진북을 선택한 경우에만 위치 권한을 요청 및 GeomagneticField 자기 편각 적용.

---

## 3. 개발 가이드라인

### 3-1. 화면 흐름 (Wireframe Flow)

```
앱 실행 (minSdk 28 / targetSdk 36 / arm64-v8a, Compose + MVVM + StateFlow)
    │
    ├─ [setup_done == false] ──→ SettingScreen (언어/단위/진북/수평 오차 설정)
    │                                   │
    │                                   └─ [저장하고 시작] ──→ MainHomeScreen
    │
    └─ [setup_done == true] ─────────────────────────────────→ MainHomeScreen
                                                                   │
         ┌─────────────────────────────────────────────────────────┼─────────────────────────────────────┐
         ▼                                                         ▼                                     ▼
[오브젝트 측정 선택]                                           [나침반 선택]                             [수평계 선택]
         │                                                         │                                     │
         ├─ [CAMERA 권한 확인/요청]                                  ├─ [센서 확인] (Rotation Vector /      ├─ [Accelerometer 확인]
         ├─ [ARCore Optional & Depth 지원 확인]                     │    Accel+Mag, onResume 등록)         ├─ [Roll/Pitch 및 0.0° 편차 계산]
         │    ├─ [지원: ARCore Depth Mode]                          ├─ [방위각 0~359.9°, 8/16방위,         ├─ [Portrait/Landscape 축 변환]
         │    └─ [미지원/제한: 대체·제한 모드]                        │    자기북쪽/진북(선택 시 위치)]         ├─ [허용 오차 기준 수평 판정]
         ├─ [자동 감지 박스(선택) & 터치 대상 선택]                    ├─ [보정·자기장 간섭 경고 안내]           └─ [onPause 센서 리스너 해제]
         ├─ [Interactive Segmentation Mask 생성]                   └─ [onPause 센서 리스너 해제]
         ├─ [Raw Depth + Confidence → Point Cloud → PCA/OBB]
         ├─ [거리(대표/표면/중심) · 가로·세로·깊이 & 품질 표시]
         │    ├─ [다시 측정 / 대상 재선택] ──→ 대상 선택 단계로 복귀
         │    └─ [결과 저장 (Room DB)] ──→ HistoryScreen(측정 기록)에서 조회/관리
         └─ [화면 이탈 시 Camera/ARCore 리소스 해제]
```

- 설정 완료 여부: SharedPreferences `setup_done` Boolean으로 관리

### 3-2. 측정 화면 (MeasurementScreen)
- **표시 및 조작 요소:** 
    1. 카메라 프리뷰, 선택적 자동 감지 박스, 터치 기반 Segmentation Mask, 대표/표면/중심 거리 및 가로·세로·깊이 치수, 측정 품질(양호/주의/측정 불가), 재측정·대상 재선택·[미리보기] 액션 제공.
    2. 화면상단에 햄버거 메뉴(가로줄 3개)를 배치 하고 터치시 또는 측면 스와이프시 내비게이션 드로어(Navigation Drawer)를 배치 언어, 단위, 측정화면내 방위/수평 표시여부를 다시 선택할 수 있도록 한다.
    3. 화면 하단에 측정(합성 미리보기 및 저장 화면 열기), 나침반, 수평, 설정 버튼을 배치한다.
- **HUD 오버레이 배치 및 좌표계 분리:** 화면 상단에 십자(+) 형태 방위 표시, 좌/우에 수평 정도(Roll/Pitch) 인디케이터를 배치함. ARCore 카메라 좌표계와 SensorManager 좌표계를 직접 혼합 연산하지 않고 분리하며, 캡처 시점의 센서 스냅샷 값을 오버레이 및 저장 데이터에 반영함.
- **가로/세로 대응:** 세로 모드에서는 상/중/하 수직 구성, 가로 모드에서는 프리뷰/HUD 영역과 치수·컨트롤 패널의 좌/우 분할 구성을 적용하고, ARCore setDisplayGeometry 및 카메라 종횡비를 회전에 맞춰 갱신함.

### 3-3. 나침반 (CompassScreen)
- **표시 및 조작 요소:** 
  1. 화면 하단에 보정(Calibration) 버튼을 배치하여 터치시 보정 다이알로그를 띄운다.
  2. 보정 다이알로그는 가로로누운 8자(무한대) 모양을 그린다...... 보정방법 추후 추가
- **개발요소:** TYPE_ROTATION_VECTOR 우선(대체 TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD), 방위각 0~359.9°, 8/16방위 표시, 다이얼 역방향 회전으로 북쪽 정렬, 자기 북쪽 기본·진북 선택 시 위치 권한 요청, 자기장 간섭/8자 보정 안내, onResume 등록 및 onPause 해제.

### 3-4. 수평계 (LevelScreen)
- **수평계:** TYPE_ACCELEROMETER 기반 기울기 및 보조 Gyroscope/Rotation Vector, Roll/Pitch 및 0.0° 기준 편차, 허용 오차(±0.5°, ±1.0°, ±2.0°) 설정 및 수평 상태 표시, Portrait/Landscape 회전 상태에 따른 좌표축 재매핑.

### 3-5. 합성 미리보기 및 저장 화면 (ExportPreviewScreen) & 기록 화면 (HistoryScreen)
- **ExportPreviewScreen:** 측정 순간의 프레임 위에 상단 방위·좌우 수평·마스크/치수/품질 오버레이가 합성된 이미지를 가로/세로 비율에 맞춰 표시함. 자동 제시 파일명(일시·측정 기준 규칙) 입력/수정 필드와 JPEG / PNG 포맷 선택기를 제공하며, [저장] 시 선택한 포맷으로 저장 및 Room DB 기록, [취소] 시 저장 없이 이전 단계로 복귀함.
- **HistoryScreen:** 저장된 합성 이미지 목록과 측정 수치·방위·수평·품질 이력을 조회하고 삭제/관리함.   

### 3-6. 설정 화면 (SettingScreen)
- **언어:**
  1. 언어 선택 목록: **영어 / 한국어 / 일본어 / 중국어 4개만** 표시 합니다.
  2. `SupportedLanguage` enum에서 ENGLISH, KOREAN, JAPANESE, CHINESE만 정의 합니다.
  3. 언어 변경 시 즉시 앱내 전체 UI에 선택 언어 반영 
- **단위:**
  1. 단위 선택 목록: 미터법, 야드법
  2. 'SelectedUnit' enum에서 미터법, 야드법 정의
  3. 선택된 단위는 전 앱 공통으로 선택된 단위로 환산하여 적용한다. 
- **진북 사용 여부:** 라디오 버튼 (Y/N) + 보정 버튼(보정 다이알로그를 출력한다,) 
- 수평 허용 오차, 측정 품질 안내

### 3-7. 다국어(i18n) 처리 원칙

- **모든 UI 텍스트**는 `AppStrings` data class를 통해 선택된 언어로 표시
- 문자열은 `StringsDatabase` (Room)에 저장, `StringsRepository`로 접근
- 언어 변경 시 즉시 전체 UI 갱신 (StateFlow)
- 앱 미시작 시 기본값(`defaultStrings`)은 한국어 기준

## 3-8. 인앱 업데이트기능
- 유연한 업데이트(Flexible) 확정: 앱 실행 시 Google Play In-App Update를 통해 업데이트 가능 여부를 점검하고, 백그라운드 다운로드를 진행한 뒤 다운로드가 완료되면 사용자에게 재실행(completeUpdate())을 안내하여 업데이트를 마무리하도록 정의함.

## 3-9. 광고 게재 및 테스트 기기 광고 제한 (AdManager / AdBanner)
- **광고 배치 및 오클릭 방지:** 하단 배너 광고는 조작 버튼·터치 대상 선택 영역과 여백을 확보해 세로/가로 모드 모두에서 오클릭 및 화면 가림을 방지함. 전면 광고는 [미리보기] 진입 등 자연스러운 단계 전환 시점에만 노출하며 측정 조작 직전이나 결과 판독 중 노출을 금지함.
- **테스트 기기 광고 제한:** BuildConfig.DEBUG가 true이거나 코드에 등록된 AdMob 테스트 기기 ID에 해당하는 단말에서는 실광고 요청을 차단하고 테스트 광고만 반환하도록 강제함. 릴리스 빌드에서는 테스트 기기 ID 외 일반 사용자에게 승인된 실광고가 노출되도록 검증함.
- **광고 ID 관리:** build.gradle.kt 파일에서 release, debug로 일괄 관리할 수 있도록 한다.

---

## 4. 프로젝트 파일(디렉토리) 구조
본 프로젝트는 MVVM 패턴과 관심사 분리(SoC)를 명확히 하기 위해 기능 및 계층별로 디렉토리를 구조화합니다.

```
com.frankensosege.lookingfome/          # 패키지명 변경 반영
│
├── data/
│   ├── db/
│   │   └── AppDatabase.kt              
│   ├── model/
│   │   ├── FaceFeature.kt              # 얼굴 특징 벡터 데이터 모델
│   │   ├── PhotoItem.kt                # 사진 메타데이터 모델
│   │   └── SearchFolderList.kt         # 탐색 목록 및 분류 매핑 DB 엔티티
│   │
│   ├── repository/
│   │   ├── PhotoRepository.kt          # MediaStore 스캔 및 이미지 처리
│   │   └── PhotoRepositoryImpl.kt      # 레포지토리 구현체
│   │
│   └── strings/
│       ├── AppStrings.kt               # UI 동적 문자열 데이터 클래스
│       ├── SupportedLanguage.kt        # EN, KO, JA, ZH Enum 클래스
│       ├── StringsDao.kt               # 다국어 쿼리 DAO
│       ├── StringsDatabase.kt          # Room DB (v2)
│       └── StringsRepository.kt        # 다국어 데이터 제어 및 캐싱
│
├── service/
│       └── FaceScanService.kt        
│
├── ui/
│   ├── main/
│   │   ├── FindMyFaceScreen.kt         # 메인 실행 화면 컴포저블
│   │   ├── MainViewModel.kt            # 메인 UDF 상태 관리
│   │   └── FindMyFaceUiState.kt        # 메인 UI 상태 모델
│   ├── navigation/
│   │   └── LoockingForMeNavHost.kt
│   │
│   ├── setting/
│   │   ├── SettingScreen.kt            # 설정 화면 컴포저블
│   │   ├── SettingViewModel.kt         # 설정 UDF 상태 관리
│   │   └── SettingUiState.kt           # 설정 UI 상태 모델
│   │
│   ├── result/
│   │   ├── ResultScreen.kt             # 결과 분류 화면 컴포저블
│   │   ├── ResultViewModel.kt          # 결과 화면 상태 관리
│   │   └── ResultUiState.kt            # 결과 UI 상태 모델
│   │
│   └── theme/
│       ├── Color.kt                    # 디자인 시스템 정의
│       ├── Theme.kt                    # Compose 테마 래퍼
│       └── Type.kt                     # 타이포그래피 시스템
│
└── utils/
    ├── AdBanner.kt
    ├── AdManager.kt
    ├── InAppUpdateManager.kt
    ├── FaceAnalyzer.kt                 # MediaPipe Face Mesh 기반 벡터 추출
    └── StorageHelper.kt                # SAF 권한 및 URI 지속성 유틸리티
```
---

## 5. 개발 시 주의사항 및 확장 포인트

### 반드시 지켜야 할 원칙

1. **새 UI 텍스트 추가 시**: `AppStrings` data class 필드 추가 → `StringsDatabase`의 4개 언어 모두 값 추가 → `StringsRepository.toAppStrings()` 매핑 추가 → `MainViewModel.defaultStrings` 추가 (영어 기준) — 이 4곳을 반드시 동시에 수정 및 FrankenToolsApp.onCreate() 시드 기준 유지.
2. **새 언어 추가 금지**: 현재 4개 언어(EN/KO/JA/ZH)가 확정 목록. 추가 필요 시 가이드라인 개정 필요
3. **하드코딩 문자열 금지**: 모든 사용자 노출 텍스트는 `strings.*` 참조
4. **DB 스키마 변경 시**: `AppDatabase` 또는 `StringsDatabase` 버전 번호 올릴 것.
5. 카메라 원본 프레임 비보관, 사용자 저장 시에만 합성 이미지 및 측정 기록 보관, 진북 선택 시에만 위치 권한 요청 원칙 준수.
6. 가로/세로 회전 시 상태 보존, onPause 센서/카메라 리소스 해제, 테스트 기기 광고 제한(BuildConfig.DEBUG + 테스트 기기 ID) 및 릴리스 실광고 전환 확인, 인앱 업데이트 백그라운드 다운로드 후 재실행 안내 동작, AI 모델 코드/가중치 및 마스코트 자산 라이선스 고지 확인.   

### 기능상 상충 발생 시

> 새 기능 개발 중 기존 가이드라인과 상충되는 경우, 반드시 먼저 질문하고 답변을 이 문서에 추가사항 안내 후 개발 진행.

---

## 6. Slack Compose Lint 준수 원칙

> **모든 Composable 코드는 Slack Compose Lint 규칙을 전면 준수한다.**
> 신규 코드 작성 및 기존 코드 수정 시 아래 규칙을 체크리스트로 활용한다.

### 6-1. Composable 함수 설계

#### ✅ Modifier 파라미터 필수 선언
모든 UI를 구성하는 `@Composable` 함수는 반드시 `modifier: Modifier = Modifier` 파라미터를 첫 번째 또는 명확한 위치에 선언하고, 루트 레이아웃에 전달해야 한다.

```kotlin
// ✅ 올바른 예
@Composable
fun MicIndicator(
  modifier: Modifier = Modifier,   // 항상 선언
  isListening: Boolean,
  ...
) {
  Column(modifier = modifier, ...) { ... }   // 루트에 전달
}

// ❌ 잘못된 예 — modifier 파라미터 없음
@Composable
fun MicIndicator(isListening: Boolean) {
  Column { ... }
}
```

#### ✅ Composable 함수 명명 규칙
- 값을 반환하는 Composable: 소문자 카멜케이스 (`remember`, `produceState` 등 관용어 제외)
- UI를 방출(emit)하는 Composable: **PascalCase** (대문자 시작)
- `@Composable` 람다 파라미터 이름: `content`를 기본으로 사용

```kotlin
// ✅ UI 방출 → PascalCase
@Composable fun RunningScreen(...) { }
@Composable fun StatCard(...) { }

// ✅ 값 반환 → camelCase
@Composable fun rememberScrollState(): ScrollState { }
```

#### ✅ Unit을 반환하는 Composable에 @Composable 람다 사용 시 후행 람다 형식 권장
```kotlin
// ✅ 올바른 예
SettingSection(title = "언어 선택") {
  DropdownSelector(...)
}

// ❌ 잘못된 예
SettingSection(title = "언어 선택", content = { DropdownSelector(...) })
```

---

### 6-2. 상태(State) 관리

#### ✅ remember 없이 mutableStateOf 사용 금지
Composable 내부에서 상태를 생성할 때는 반드시 `remember`로 감싸야 한다. 리컴포지션마다 초기화되는 버그를 방지한다.

```kotlin
// ✅ 올바른 예
var expanded by remember { mutableStateOf(false) }
var dragAccum by remember { mutableFloatStateOf(0f) }

// ❌ 잘못된 예 — 리컴포지션마다 초기화됨
var expanded by mutableStateOf(false)
```

#### ✅ 타입별 특화 State API 사용
| 타입 | 사용할 API |
|------|-----------|
| `Boolean` | `remember { mutableStateOf(false) }` |
| `Int` | `remember { mutableIntStateOf(0) }` |
| `Float` | `remember { mutableFloatStateOf(0f) }` |
| `Long` | `remember { mutableLongStateOf(0L) }` |
| 객체/String | `remember { mutableStateOf(...) }` |

#### ✅ ViewModel State는 StateFlow로, UI에서 collectAsStateWithLifecycle() 사용
```kotlin
// ViewModel
val state = MutableStateFlow(RunningState())

// Composable
val state by viewModel.state.collectAsStateWithLifecycle()

// ❌ 금지 — collectAsState()는 라이프사이클 미인식
val state by viewModel.state.collectAsState()
```

---

### 6-3. 람다와 이벤트 핸들러

#### ✅ 이벤트 콜백 파라미터 명명: `on` + 동사
```kotlin
// ✅ 올바른 예
onStartClick: () -> Unit
onNavigateToSettings: () -> Unit
onLanguageChange: (SupportedLanguage) -> Unit

// ❌ 잘못된 예
startCallback: () -> Unit
settingsNavigator: () -> Unit
```

#### ✅ 람다를 매번 새로 생성하지 않기 — 안정적인 참조 사용
Composable에 전달하는 람다가 매번 새 인스턴스로 생성되면 불필요한 리컴포지션이 발생한다. NavController 콜백 등은 상위에서 안정적인 참조로 전달한다.

```kotlin
// ✅ 올바른 예 — 상위 Composable에서 람다를 한 번만 정의하여 전달
RunningScreen(
  onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
  ...
)

// ❌ 잘못된 예 — 내부에서 매번 생성
Button(onClick = { viewModel.doSomething() })  // ViewModel 참조가 stable하면 허용
```

---

### 6-4. 성능 — 리컴포지션 최소화

#### ✅ 무거운 계산은 remember로 캐싱
```kotlin
// ✅ 올바른 예
val intervalLabels = remember(strings) {
  listOf(
    strings.intervalRandom to NotifyInterval.RANDOM,
    strings.interval5min   to NotifyInterval.MIN_5,
    ...
  )
}

// ❌ 잘못된 예 — 리컴포지션마다 리스트 재생성
val intervalLabels = listOf(
  strings.intervalRandom to NotifyInterval.RANDOM,
  ...
)
```

#### ✅ LaunchedEffect / SideEffect 올바른 사용
- 부수 효과(side effect)는 반드시 `LaunchedEffect`, `SideEffect`, `DisposableEffect` 안에서 처리
- Composable 본문에서 직접 코루틴 실행, 서비스 시작 등 금지

```kotlin
// ✅ 올바른 예
LaunchedEffect(language) {
  viewModel.changeLanguage(language)
}

// ❌ 잘못된 예 — Composable 본문에서 직접 부수 효과 실행
viewModel.changeLanguage(language)  // 리컴포지션마다 호출됨
```

#### ✅ key 파라미터 명시 — LaunchedEffect, remember
```kotlin
// ✅ key를 명확히 지정
LaunchedEffect(Unit) { /* 최초 1회만 실행 */ }
LaunchedEffect(state.isRunning) { /* isRunning 변경 시 실행 */ }

// ❌ key 없이 사용 — Lint 경고 발생
LaunchedEffect { }
```

---

### 6-5. Compose UI 구성 규칙

#### ✅ LinearProgressIndicator — progress 람다 형식 사용 (Compose 1.6+)
```kotlin
// ✅ 올바른 예 (Compose 1.6+ API)
LinearProgressIndicator(
  progress = { state.downloadProgress / 100f },
  modifier = Modifier.fillMaxWidth()
)

// ❌ 구버전 API — Lint 경고 발생
LinearProgressIndicator(
  progress = state.downloadProgress / 100f,
  ...
)
```

#### ✅ Scaffold padding 반드시 사용
`Scaffold`가 제공하는 `paddingValues`는 반드시 내부 콘텐츠에 적용해야 한다.

```kotlin
// ✅ 올바른 예
Scaffold { paddingValues ->
  Column(modifier = Modifier.padding(paddingValues)) { ... }
}

// ❌ 잘못된 예 — padding 무시
Scaffold { _ ->
  Column { ... }
}
```

#### ✅ Box/Column/Row — fillMaxSize/fillMaxWidth 등 크기 지정 시 modifier 순서
Modifier 체이닝은 선언 순서가 적용 순서이므로, 크기 → 패딩 → 클릭 순서를 권장한다.

```kotlin
// ✅ 권장 순서: 크기 → 패딩 → 동작
Modifier
  .fillMaxWidth()
  .padding(16.dp)
  .clickable { }

// ❌ 잘못된 순서 (패딩이 클릭 영역에 포함됨)
Modifier
  .clickable { }
  .padding(16.dp)
  .fillMaxWidth()
```

#### ✅ InfiniteTransition — label 파라미터 필수 지정
```kotlin
// ✅ 올바른 예
val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
val scale by infiniteTransition.animateFloat(
  ...,
label = "scale"
)

// ❌ label 없음 — Lint 경고
val infiniteTransition = rememberInfiniteTransition()
val scale by infiniteTransition.animateFloat(...)
```

---

### 6-6. 접근성(Accessibility)

#### ✅ 아이콘 버튼에 contentDescription 지정
```kotlin
// ✅ 올바른 예
IconButton(onClick = onNavigateToSettings) {
  Icon(
    imageVector = Icons.Default.Settings,
    contentDescription = strings.settings   // 다국어 문자열 사용
  )
}

// 현재 코드처럼 Text("⚙️")를 사용할 경우 Box에 semantics 추가
Box(
  modifier = Modifier.semantics { contentDescription = strings.settings }
) {
  Text("⚙️", fontSize = 24.sp)
}
```

#### ✅ RadioButton — onClick = null + 부모 selectable 조합
```kotlin
// ✅ 올바른 예 — 접근성 트리 중복 방지
Row(
  Modifier.selectable(
    selected = selected,
    onClick  = onClick,
    role     = Role.RadioButton
  )
) {
  RadioButton(selected = selected, onClick = null)  // null로 위임
  Text(label)
}
```

---
