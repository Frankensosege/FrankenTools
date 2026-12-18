# 프랑켄툴즈(Franken Tools) — 프로젝트 개발 가이드라인
- 문서 버전: 2.4 (통합 최종본)
- 기준일: 2026-12-18
- 플랫폼 및 UI: Android Native (Kotlin + 100% Jetpack Compose, @Preview 가로/세로 포함, Slack Compose Lint 전면 준수)
- 아키텍처: MVVM (MutableStateFlow/StateFlow + collectAsStateWithLifecycle) + Kotlin Coroutines (Dispatchers.Default/IO) + Room DB
- 최소/타겟 SDK 및 ABI: minSdk 28 (Android 9.0) / targetSdk 36 (Android 16) / compileSdk 36 / arm64-v8a 필수
- 배포 및 운영 방향: Google Play, 온디바이스·오프라인 중심 처리, 초기 배포에 AdMob(배너·전면 + 테스트 기기 광고 제한) 및 Google Play In-App Update(FLEXIBLE) 포함

---

## 1. 프로젝트 개요
### 1-1. 개요
본 프로젝트는 Android 9(API 28) 이상 기기 내 로컬·온디바이스 환경에서 작동하는 측정 도구 앱으로, 스마트폰의 카메라와 센서, 온디바이스 AI 및 ARCore Depth를 활용해 임의의 사물을 선택하고 사물까지의 거리 및 실제 크기를 추정한다. 별도 도구 기능으로 나침반과 수평계를 제공하며, 측정 시점의 상단 방위·좌우 수평·마스크/치수/품질 오버레이가 합성된 결과물을 미리보기 화면에서 확인한 뒤 파일명(자동 제시 포함) 및 JPEG/PNG 포맷을 선택해 저장할 수 있다. 전 화면 가로(Landscape) 및 세로(Portrait) 모드를 모두 지원하며, 초기 배포에 AdMob 광고(테스트 기기 광고 제한 포함)와 유연한 인앱 업데이트(FLEXIBLE)를 포함한다.

| 항목 | 내용 |
|---|---|
| 앱 이름 | 프랑켄툴즈(Franken Tools) |
| 패키지 | `com.frankensosege.frankentools` |
| 플랫폼 및 UI| Android (Kotlin + 100% Jetpack Compose, @Preview 포함, 가로/세로 양방향 지원) |
| 최소 SDK / 타겟 SDK / ABI | minSdk 28 (Android 9.0) / targetSdk 36 (Android 16) / arm64-v8a 필수 |
| 아키텍처 | MVVM (MutableStateFlow/StateFlow + collectAsStateWithLifecycle) + Kotlin Coroutines (Dispatchers.Default/IO) + Room DB|
| 센서 | TYPE_ROTATION_VECTOR · TYPE_MAGNETIC_FIELD · GeomagneticField 자기 편각 · TYPE_ACCELEROMETER · TYPE_GYROSCOPE · Roll/Pitch |
| 외부 라이브러리(AI)| Object Detection(EfficientDet-Lite0 INT8, 대안 YOLOX-Nano), Object Selection(Interactive Segmentation), Depth Primary(ARCore Raw Depth, optional), Depth Fallback(MiDaS v2.1 Small) |
| 스토어·광고·업데이트 | AdMob(배너·전면 + 테스트 기기 제한), Google Play In-App Update(FLEXIBLE 백그라운드 다운로드 후 재실행 안내) |
| 다국어 및 코드 품질 | Room DB(AppStrings) 기반 동적 문자열 관리(EN/KO/JA/ZH 4종), Slack Compose Lint 규칙 전면 준수    |

### 1-2. 목적 및 기능

| 기능 | 주요 기능 | 구현 기반 |
|---|---|---|
| 오브젝트 측정 (사물 모드) | 공간 내 배치된 입체 사물을 카메라 화면에서 선택(자동 감지 박스 선택 및 터치 기반 Interactive Segmentation Mask), 거리(대표·표면·중심) 및 가로·세로·깊이 추정, 측정 품질(양호/주의/측정 불가) 표시, 상단 방위·좌우 수평 HUD 및 전면 미리보기 전환 | Camera / ARCore Depth / AI Segmentation / 3D Geometry(Point Cloud, Outlier 제거, Plane Fitting, PCA/OBB) |
| 오브젝트 측정 (평면 모드) | 창·문·액자·벽걸이 TV·러그·상판 등 벽 또는 수평면 위의 대상을 기준면 터치와 모서리 4점 지정으로 측정, 거리 및 가로·세로·면적 추정 | Camera / ARCore Depth / Plane Fitting / Ray-Plane Intersection |
| 나침반 | 방위각 0~359.9°, 8/16방위 표시, 자기 북쪽·진북 표시, 센서 정확도·8자(∞) 보정 및 자기장 간섭 경고, 가로/세로 회전 축 보정 | Android Sensor Framework (TYPE_ROTATION_VECTOR 우선, 대체 TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD, 보조 TYPE_GYROSCOPE) |
| 수평계 | 좌우(Roll)·앞뒤(Pitch) 기울기, 0.0° 기준 편차, 허용 오차(±0.5°, ±1.0°, ±2.0° 등) 기반 수평 상태 표시, Portrait/Landscape 축 변환 | Accelerometer / Rotation Vector / Gyroscope |
| 전면 미리보기 및 측정 히스토리 | 측정 실행 후 전면 미리보기 화면 전환, 상단 방위·좌우 수평·마스크/치수/품질 합성 이미지 표시, [저장](파일명 자동 제시·수정, JPEG/PNG 선택, Room DB 기록) 및 [재측정], 측정 히스토리 목록 터치 시 저장 사진 조회 | Compose Overlay / Local Storage / Room DB |
| 설정 | 언어(EN/KO/JA/ZH 4종), 단위(미터법/야드법, 내부 m 기준 환산), 진북 사용 여부 및 보정 다이얼로그, 수평 허용 오차, 측정 품질 안내 | DataStore & Room DB |
| 인앱 업데이트 및 광고 | 앱 실행 시 FLEXIBLE 백그라운드 다운로드 후 재실행 안내, 하단 배너 및 미리보기 진입 시 전면 광고, 테스트 기기 광고 제한 | Google Play In-App Update / Google Mobile Ads (AdMob) |

### 1-3. 핵심 설계 원칙
- 측정·나침반·수평계 및 미리보기/저장 기능은 명확한 책임을 가진 독립 모듈로 구성한다.
- ARCore는 필수 기능이 아닌 선택 기능(com.google.ar.core optional)으로 선언한다. ARCore 미지원 기기에서도 나침반과 수평계는 동작해야 한다.
- AI 모델은 교체 가능하게 설계한다. Detector, Segmenter, Depth estimator를 단일 모델에 종속시키지 않으며, Detector보다 ARCore Depth와 3D Geometry 엔진을 먼저 검증한다.
- 모든 내부 거리 및 치수 기준 단위는 meter(m)로 통일하고, 화면 표시 및 단위 설정(미터법/야드법 및 m/cm/mm)에 맞춰 환산한다.
- 온디바이스 처리를 기본으로 한다. 카메라 원본 프레임은 저장하지 않으며, 사용자가 전면 미리보기에서 [저장]을 확정한 합성 이미지는 앱 전용 저장소의 images/ 폴더에, 측정 기록은 Room DB에 보관한다.
- 측정 정확도 ±1~2cm는 제품 목표 및 검증 기준이지 모든 기기·거리·물체·환경에서 보장되는 성능이 아니며, 품질 저하 조건 및 한계를 사용자에게 투명하게 안내한다.
---

## 2. 기술 스택 및 아키텍처 제약 사항 및 지원 OS 및 최소 기기 사양
### 2-1 기술 스택 및 아키텍처 제약 사항
안드로이드 시니어 개발자로서 클로드(Claude)는 코드를 생성하거나 검토할 때 반드시 다음 지침을 엄격히 준수해야 합니다.

1. **UI 프레임워크:** XML 레이아웃을 배제하고 100% Jetpack Compose를 사용한다. 전 화면 가로(Landscape)/세로(Portrait) 반응형 레이아웃을 적용하고 모든 주요 화면·컴포넌트에 세로/가로 @Preview를 포함한다.
2. **코드 린팅 규칙:** Slack Compose Lint 규칙을 전면 준수한다(섹션 6 체크리스트 참조).
3. **아키텍처 패턴:** 단방향 데이터 흐름(UDF) 기반 MVVM(MutableStateFlow/StateFlow + collectAsStateWithLifecycle)을 적용한다.
4. **비동기 및 동시성:** AI 추론, 3D 기하 연산, 이미지 합성·인코딩, 파일/DB 입출력은 메인 스레드를 차단하지 않도록 Kotlin Coroutines(Dispatchers.Default 또는 Dispatchers.IO)에서 수행한다.
5. **다국어 문자열 관리:** 앱 내 모든 사용자 노출 텍스트는 하드코딩 없이 Room DB(AppStrings)로 관리하고 설정 언어에 따라 즉시 반영한다. 단, AndroidManifest 필수 리소스인 런처 라벨(app_name)은 res/values/strings.xml에 한정하여 예외 허용함. 런처 라벨은 앱 내 언어 설정이 아닌 시스템 로캘을 따르며, 필요 시 values-en/ja/zh 로케일 리소스로 제공함.
6. **화면 방향 양방향 지원:** 전 화면 가로/세로 모드를 모두 지원하며, Activity의 screenOrientation 고정을 지양하고 회전 시 ViewModel StateFlow로 상태(측정 결과, 입력 파일명, 선택 포맷 JPEG/PNG, 히스토리 선택 항목, 설정값 등)를 보존한다.

### 2-2 Android API 설정

| 항목 | 설정 | 이유 |
|---|---|---|
| `minSdk` | 28 (Android 9.0) | Compose·최신 AndroidX 및 측정·센서 모듈의 통일된 최소 실행 기준 |
| `targetSdk` | 36 (Android 16) | 2026-08-31 이후 Google Play 신규 앱·업데이트 제출 요구사항 |
| `compileSdk` | 36 | Target API와 동일한 SDK로 시작 |
| Java / Kotlin JVM target | 17 | 현재 Android Gradle Plugin 계열의 권장 기준 |
| ABI | `arm64-v8a` 필수 | ARCore 64-bit 배포 요건을 충족하는 기본 ABI |
| 빌드 도구 | AGP 9.0.1, Gradle 9.5.0(래퍼), Kotlin 2.2.20(kotlin-android 플러그인), KSP 2.2.20-2.0.4 | KSP가 AGP 내장 Kotlin과 호환되지 않아 android.builtInKotlin=false, android.newDsl=false opt-out을 적용함. 두 옵션은 AGP 10에서 제거 예정이므로 전환 전 재검토함 |
lint ChromeOsAbiSupport 경고는 arm64-v8a 단일 ABI 정책에 따른 의도된 설정이므로 app/build.gradle.kts에서 억제함(실기기 테스트로 확정).

**중요:** ARCore Optional 앱은 일반적으로 더 낮은 `minSdk`로도 배포할 수 있지만, 이 앱은 ARCore 기반 측정 기능을 핵심 기능으로 포함하므로 `minSdk 28`을 기준으로 통일한다. ARCore 기능 실행은 Android 버전뿐 아니라 Google이 인증한 ARCore 지원 기기인지에 따라 달라진다.

### 2-3 기기 최소사양 정책

ARCore가 모든 Android 기기에서 동작하는 것은 아니므로 OS 버전만으로 지원 여부를 판정하지 않고 런타임에 지원 여부를 확인한다.

| 구분 | 최소 지원 기준 | 권장 기준 |
|---|---|---|
| OS | Android 9.0 / API 28 | Android 10 이상 |
| CPU | 64-bit ARM | 최근 중급 이상 64-bit SoC |
| RAM | 4GB (기능별 제한 모드) | 6GB 이상 |
| 카메라 | 후면 카메라, 초점 조절 지원 권장 | 자동초점(AF), 안정적인 노출 |
| GPU | ARCore 지원 기기 GPU | OpenGL ES 3.0 이상 지원 기기 |
| 센서 | 가속도계 | 가속도계 + 자이로스코프 + 자기장 센서 |
| AR | ARCore 지원 기기 | ARCore Depth API 지원 기기 |
| 저장 공간 | 앱 및 모델/기록 저장 공간 | 모델 및 측정 기록 포함 여유 공간 1GB 이상 |

위 RAM·CPU 권장치는 Google의 ARCore 공식 최소사양 인증값이 아니라, 카메라·Depth·AI 추론을 함께 실행하기 위한 **제품 설계 기준**이다. 실제 지원 기기는 ARCore 지원 기기 목록 및 앱 내 기기 테스트 결과로 확정한다.

### 2-4 기능별 하드웨어 의존성

- 오브젝트 측정: 카메라 필수, ARCore 지원 여부 확인 필요. Depth API 미지원 시 측정 기능을 제한하거나 대체 모드로 전환한다.
- 나침반: Sensor.TYPE_ROTATION_VECTOR 또는 TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD 조합이 필요하다. 회전 벡터 센서와 가속도계+자기장 센서 조합 모두 사용할 수 없으면 나침반 기능을 비활성화하고 사용자에게 안내한다. TYPE_GYROSCOPE는 회전 변화 안정화 보조 센서로 활용한다.
- 수평계: TYPE_ACCELEROMETER가 필요하다. TYPE_GYROSCOPE 및 TYPE_ROTATION_VECTOR는 동작 중 안정성·필터링을 위한 보조 센서로 활용하며 필수로 강제하지 않는다.
- 진북: 자기 편각 계산을 위해 GeomagneticField를 사용하며, 사용자가 진북 모드를 선택한 경우에만 **대략적 위치 권한(ACCESS_COARSE_LOCATION)**을 요청한다. 자기 편각은 수 km 오차에 둔감하므로 정밀 위치(ACCESS_FINE_LOCATION)는 요청·선언하지 않는다. 권한 미허용 또는 미부여 시 자기 북쪽(Magnetic North) 모드를 유지한다.  

---

## 3. 개발 가이드라인

### 3-1. 화면 흐름 (Wireframe Flow)

```
앱 실행 (minSdk 28 / targetSdk 36 / arm64-v8a, Compose + MVVM + StateFlow)
    │
    ├─ [InAppUpdateManager: FLEXIBLE 업데이트 확인 / 백그라운드 다운로드 완료 시 재실행 안내]
    │
    ├─ [setup_done == false] ──→ SettingScreen (언어/단위/진북/수평 오차/품질 안내 설정)
    │                                   │
    │                                   └─ [저장하고 시작] ──→ MainHomeScreen
    │                                                              └─ [드로어: 전체 설정] ──→ SettingScreen (설정 변경, 뒤로 가기로 MainHomeScreen 복귀)
    │
    └─ [setup_done == true] ─────────────────────────────────→ MainHomeScreen
                                                                   │
         ┌─────────────────────────────────────────────────────────┼─────────────────────────────────────────┐
         ▼                                                         ▼                                         ▼
  [하단: 측정 버튼]                                         [하단: 나침반 버튼]                       [하단: 수평 버튼]
  (메인 콘텐츠 → 오브젝트 측정)                           (메인 콘텐츠 → 나침반)                     (메인 콘텐츠 → 수평계)
         │                                                        │                                       │
         ├─ [CAMERA 권한 확인/요청]                                 ├─ [센서 확인 & onResume 등록]            ├─ [Accelerometer 확인 & onResume 등록]
         ├─ [ARCore Optional & Depth 확인]                         ├─ [방위각 0~359.9°, 8/16방위]           ├─ [Roll/Pitch 및 0.0° 편차 계산]
         ├─ [대상 선택 & Interactive Segmentation]                 ├─ [자기북쪽 / 진북(선택 시 위치)]          ├─ [Portrait/Landscape 축 변환]
         ├─ [Raw Depth → Point Cloud → PCA/OBB]                   ├─ [보정(8자) / 자기장 간섭 안내]          ├─ [허용 오차 기준 수평 판정]
         ├─ [측정 실행 터치]                                        └─ [onPause 센서 리스너 해제]             └─ [onPause 센서 리스너 해제]
         │    └─→ [전면 광고 노출]
         │         └─→ MainHomeScreen 내 [전면 미리보기 화면] 전환
         │              ├─ [저장] ──→ 파일명(자동 제시·수정) & JPEG/PNG 선택 → 로컬 저장 + Room DB 기록
         │              ├─ [재측정] ──→ 오브젝트 측정 화면으로 복귀
         │              └─ [측정 히스토리 목록 항목 터치] ──→ 해당 저장 측정 사진 조회
         └─ [화면 이탈 / onPause 시 Camera·ARCore·센서 리소스 해제]

```

### 3-2. 측정 화면 (MainHomeScreen — 오브젝트 측정 뷰)
- **하단 전환 바 연동:** MainHomeScreen 하단의 측정 / 나침반 / 수평 버튼 중 측정 선택 시 및 최초 화면 진입 시 메인 콘텐츠 영역에 오브젝트 측정 뷰를 표시함.
- **측정 모드:** 측정 뷰에 `[사물] [평면]` 모드 탭을 두고 사용자가 직접 선택함(자동 판별 미적용). 사물 모드에서 벽은 제거 대상 배경이고, 평면 모드에서 벽·수평면은 계산 기준면임.
  1. 사물 모드: 사물 1회 터치 → 약 0.7초간 깊이 프레임 융합(이 동안 기기를 고정) → 마스크 생성 → 거리, 가로·세로·깊이, 품질 표시.
  2. 평면 모드: 기준면(벽, 바닥, 책상 등) 1회 터치 → 대상의 모서리 4점 순차 터치 → 거리, 가로·세로·면적, 품질 표시. 점 되돌리기와 초기화를 제공함. 영역은 사각형 4점으로 한정하며 자유 다각형은 후속 확장 대상임.
  3. 모드 전환 시 진행 중인 선택과 오버레이를 초기화함.
- **표시 및 조작 요소:** (아래 1~2는 사물 모드 기준이며 평면 모드 표시 항목은 위 "측정 모드"를 따름)
  1. 카메라 프리뷰, 선택적 자동 감지 박스, 터치 기반 Interactive Segmentation Mask를 표시한다.
  2. 거리(대표 거리 기본값, 표면 거리, 중심 거리 정의 지원) 및 가로·세로·깊이 치수, 측정 품질(양호 / 주의 / 측정 불가)을 표시한다.
  3. 측정 실행 액션 터치 시 측정을 확정하고, AdMob 전면 광고 노출 후 MainHomeScreen 내에서 전면 미리보기 화면으로 전환한다.
  4. MainHomeScreen 화면 우상단 테마변경(다크/라이트) 아이콘 배치.
- **상단 메뉴 및 내비게이션 드로어:** 화면 상단에 햄버거 메뉴(가로줄 3개)를 배치하고 터치 또는 측면 스와이프 시 내비게이션 드로어를 열어 언어, 단위, 측정 화면 내 방위/수평 표시 여부를 다시 선택할 수 있도록 함. "전체 설정" 선택시 설정 화면(SettingScreen) 진입
- **테마 전환 아이콘(MainHomeScreen 공통):** 화면 우상단에 라이트/다크 테마 전환 아이콘을 배치하며 측정·나침반·수평 뷰에서 공통 표시함. 아이콘은 현재 적용 테마를 표시하고 터치 시 토글하며, 선택값은 DataStore(theme_mode)에 저장함. 저장값이 없으면 시각 기준(06:00~18:00 라이트, 18:00~06:00 다크)으로 초기 테마를 결정하고 시스템 라이트/다크 설정과는 연동하지 않음. 아이콘에는 AppStrings 기반 contentDescription을 제공함(6-6-1).
- **HUD 오버레이 배치 및 좌표계 분리:** 화면 상단에 십자(+) 형태 방위 표시, 좌/우에 수평 정도(Roll/Pitch) 인디케이터를 배치함. ARCore 카메라 좌표계와 SensorManager 좌표계를 직접 혼합 연산하지 않고 분리하며, 캡처 시점의 센서 스냅샷 값을 오버레이 및 저장 데이터에 반영함.
- **가로/세로 대응:** 세로 모드에서는 상/중/하 수직 구성, 가로 모드에서는 프리뷰/HUD 영역과 치수·컨트롤 패널의 좌/우 분할 구성을 적용하고, ARCore setDisplayGeometry 및 카메라 종횡비를 회전에 맞춰 갱신함.
- **Raw Depth 신뢰도 임계값:** 신뢰도(0~255) 64 이상 픽셀만 사용(잠정, Phase 4 실기기 로그에서 128 이상 픽셀이 10~34%에 그쳐 완화). 유효 거리 0.5~5m 외 픽셀은 제외하며, Phase 6에서 확정함
- 카메라 권한 영구 거부 시 기기 설정 앱의 앱 정보 화면(ACTION_APPLICATION_DETAILS_SETTINGS)으로 이동하고, onResume 시 권한 상태를 재확인함.
- Phase 3 잠정 상수(신뢰도 64, 거리 0.5~5m, ROI 30%, 깊이 대역 ±7cm)를 Phase 6 확정 대상
- **HUD 방위 기준:** 측정 HUD의 방위는 후면 카메라 시선 기준(시선 + 화면 상단축의 수평 성분)으로 계산하며, 나침반 탭의 기기 상단축 기준과 구분함.

### 3-3. 나침반 (MainHomeScreen — 나침반 뷰)
- **하단 전환 바 연동:** MainHomeScreen 하단의 나침반 버튼 선택 시 메인 콘텐츠 영역을 나침반 뷰로 전환함.
- **표시 및 조작 요소:** 
  1. 회전하는 나침반 다이얼(방위각 반대 방향 회전으로 북쪽 정렬), 방위각(0~359.9°), 8방위 또는 16방위 문자, 자기 북쪽/진북 모드, 센서 정확도 및 자기장 간섭 경고를 표시함.
  2. 화면 하단에 보정(Calibration) 버튼을 배치하고 터치 시 보정 다이얼로그를 띄우며, 가로로 누운 8자(∞) 모양 동작 안내와 자기장 간섭 환경(철제 구조물·자석·스피커 등) 이탈 안내를 함께 제공함.
- **개발요소:** TYPE_ROTATION_VECTOR 우선(대체 TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD 조합, TYPE_GYROSCOPE 보조 활용), 자기 북쪽 기본·진북 선택 시 대략적 위치 권한(ACCESS_COARSE_LOCATION) 요청 및 GeomagneticField 자기 편각 적용, 화면 회전 축 보정, onResume 리스너 등록 및 onPause 해제를 적용함. 위치는 getLastKnownLocation() 1회 조회 우선, 실패 시 API 30 이상 getCurrentLocation() 1회 사용하며(연속 업데이트 미사용), 편각 산출 후 좌표는 폐기하고, 권한 거부·위치 미취득 시 자기 북쪽 유지 상태를 StateFlow로 UI에 전달함.
  1. 진북 사용은 설정 화면에서 "사용" 선택 시 ACCESS_COARSE_LOCATION을 요청함. 권한 거부 시 설정값을 "사용 안 함"으로 되돌리고 안내 문구를 표시함.
  2. 권한은 허용됐으나 위치를 취득하지 못한 경우 설정값은 유지하고 나침반 화면에서만 자기 북쪽으로 동작하며 안내 문구를 표시함.
  3. 방위 문자는 8방위(북·북동·동·남동·남·남서·서·북서)로 구현함. 16방위는 추후 필요 시 확장함.
  4. 자기장 간섭은 TYPE_MAGNETIC_FIELD 벡터 크기가 잠정 25~65µT 범위를 벗어나면 경고하며, Phase 6 실기기 검증 후 확정함.
  5. 센서 리스너는 구독 종료 즉시 해제함(WhileSubscribed(0)). TYPE_ROTATION_VECTOR는 자이로가 융합된 값이므로 TYPE_GYROSCOPE는 직접 구독하지 않음.
  6. 나침반 탭 진입 중에만 FLAG_KEEP_SCREEN_ON(Compose View.keepScreenOn)을 설정하고, 탭 전환·onPause 시 해제함.

### 3-4. 수평계 (MainHomeScreen — 수평계 뷰)
- **하단 전환 바 연동:** MainHomeScreen 하단의 수평 버튼 선택 시 메인 콘텐츠 영역을 수평계 뷰로 전환함.
- **표시 및 조작 요소:** 원형 버블 또는 십자형 수평 인디케이터, 좌우 기울기(Roll), 앞뒤 기울기(Pitch), 수평 기준 0.0° 대비 편차, 허용 오차(±0.5°, ±1.0°, ±2.0° 등) 기준 수평 상태 및 화면 방향(Portrait/Landscape)에 따른 축 변환 결과를 표시함.
- **개발 요소:** TYPE_ACCELEROMETER 기반 정적 기울기 추정을 기본으로 하고 TYPE_GYROSCOPE 및 TYPE_ROTATION_VECTOR를 보조 활용하며, 화면 회전(Display rotation) 상태에 맞게 좌표축을 재매핑하고 onResume 등록 및 onPause 해제를 수행함. 수평 탭 진입 중에만 FLAG_KEEP_SCREEN_ON을 설정하고, 탭 전환·onPause 시 해제함.

### 3-5. 전면 미리보기 및 측정 히스토리 (MainHomeScreen — 전면 미리보기 뷰)
- **화면 구성:** 측정 실행 후 전환되는 전면 미리보기 화면 상단/중앙에 상단 방위·좌우 수평·마스크/치수/품질이 합성된 측정 이미지를 가로/세로 비율에 맞춰 표시하고, 그 아래에 [저장] 및 [재측정] 버튼을 배치하며, 버튼 아래에 측정 히스토리 목록을 구성함.
- **저장 및 파일명/포맷 선택:** [저장] 선택 시 자동 제시된 기본 파일명(측정 일시·대상 기준 규칙)을 확인·수정하고 JPEG / PNG 포맷을 선택한 뒤 앱 전용 저장소의 images/ 폴더(getExternalFilesDir("images"), 사용 불가 시 filesDir/images)에 파일을 기록하고 Room DB에 메타데이터를 저장함.
- **재측정 및 히스토리 사진 조회:** [재측정] 선택 시 저장하지 않고 오브젝트 측정 뷰로 복귀하며, 하단 측정 히스토리 목록 항목을 터치하면 해당 항목으로 저장된 측정 사진을 조회할 수 있도록 함.   
- 저장 다이얼로그 하단에 저장 위치 안내 문구(AppStrings saveLocationNotice)를 표시함.

### 3-6. 설정 화면 (SettingScreen)
- **언어:**
  1. 언어 선택 목록: **영어 / 한국어 / 일본어 / 중국어 4개만** 표시 합니다.
  2. `SupportedLanguage` enum에서 ENGLISH, KOREAN, JAPANESE, CHINESE만 정의 합니다.
  3. 언어 변경 시 즉시 앱내 전체 UI에 선택 언어 반영 
- **단위:**
  1. 단위 선택 목록: 미터법, 야드법
  2. SelectedUnit enum에 미터법·야드법 단위를 정의하며, 모든 내부 거리·치수 기준(m)에서 환산하여 앱 전 화면에 공통 적용함.
- **진북 사용 여부:**
  1. 진북 사용 여부를 라디오 버튼(Y/N)으로 선택하며, 진북 선택 시에만 대략적 위치 권한(ACCESS_COARSE_LOCATION)을 요청하고 GeomagneticField 자기 편각을 적용함. 권한 거부 시 진북 설정값을 '사용 안 함'으로 되돌리고 안내 문구를 표시함.
  2. 보정 버튼을 배치하여 터치 시 보정 다이얼로그(8자 ∞ 동작 및 자기장 간섭 환경 안내)를 출력함.
- **수평 허용 오차, 측정 품질 안내:**
  1. 수평계 기준 허용 오차(예: ±0.5°, ±1.0°, ±2.0°)를 설정함.
  2. 측정 품질(양호 / 주의 / 측정 불가) 판정 기준 및 반사·투명·저텍스처·가림·원거리 등 한계 조건에 대한 측정 품질 안내를 제공함.
- **진입 경로 및 버튼:** 최초 실행(setup_done == false) 시 첫 화면으로 표시되며 하단 [저장하고 시작] 버튼으로 setup_done을 저장하고 MainHomeScreen으로 이동함(상단 뒤로 가기 버튼 미표시). 이후에는 MainHomeScreen 드로어의 "전체 설정" 항목으로 진입하며 상단 뒤로 가기 버튼으로 복귀함. 각 설정값은 변경 즉시 DataStore에 저장함.
- **초기 설정 상태 관리:** 설정 완료 여부는 Preferences DataStore의 setup_done Boolean 키로 관리하며, SharedPreferences는 사용하지 않음. 앱 시작 시 setup_done 조회는 비동기이므로 조회 완료 전에는 로딩 상태(스플래시)를 유지한 뒤 시작 화면(SettingScreen/MainHomeScreen)을 결정함. theme_mode도 Preferences DataStore에서 비동기 조회하므로 setup_done과 함께 조회 완료 전까지 로딩 상태(스플래시)를 유지하여 잘못된 테마가 잠깐 표시되는 현상을 방지함.
- **오픈소스 라이선스:** 설정 화면 하위 메뉴 항목 터치 시 오픈소스 라이선스 고지 화면으로 이동함. 구성요소명·버전·라이선스 유형·고지문을 목록으로 표시하고 항목 터치 시 고지문을 펼침. 메뉴명·화면 제목 등 UI 텍스트는 AppStrings를 사용하며, 라이선스 원문은 번역 대상에서 제외함. 목록 데이터는 8-2 표와 동기화하여 수동 관리함.

### 3-7. 다국어(i18n) 처리 원칙
- **동적 문자열 관리:**
  1. 모든 사용자 노출 UI 텍스트는 AppStrings data class를 통해 선택된 언어로 표시하며, 하드코딩을 금지함.
  2. 문자열은 StringsDatabase(Room)에 저장하고 StringsRepository를 통해 조회함.
- **상태 갱신 및 기본값:**
  1. 언어 변경 시 StateFlow를 통해 전체 UI를 즉시 갱신함.
  2. 앱 미시작 또는 초기 기본값(defaultStrings)은 한국어 기준으로 설정함.

### 3-8. 인앱 업데이트 기능
- **유연한 업데이트(FLEXIBLE) 방식:**
  1. 앱 실행 시 Google Play In-App Update API로 업데이트 가능 여부를 확인하고, FLEXIBLE 모드로 백그라운드 다운로드를 진행함.
  2. 다운로드가 완료되면 사용자에게 재실행(completeUpdate())을 안내하여 업데이트를 마무리하도록 유도함.
- **가로/세로 회전 및 수명주기 대응:** 화면 회전(Portrait/Landscape) 중에도 다운로드 진행 상태 및 재실행 안내 상태가 유실되지 않도록 관리하고, 업데이트 확인·설치 예외 시 앱 기본 동작이 중단되지 않도록 처리함.   

### 3-9. 광고 게재 및 테스트 기기 광고 제한 (AdManager / AdBanner)
- **광고 배치 및 오클릭 방지:**
  1. 하단 배너 광고(AdBanner)는 조작 버튼(측정·나침반·수평 전환, 저장·재측정 등), 터치 대상 선택 영역, 측정 히스토리 목록과 여백을 확보하여 세로/가로 모드 모두에서 오클릭 및 화면 가림을 방지함.
  2. 전면 광고는 측정 버튼 터치 후 전면 미리보기 화면 전환 등 명확한 단계 전환 시점에만 노출하며, 측정 조작 직전이나 수치/결과 확인을 방해하는 시점에는 노출하지 않음.
- **테스트 기기 광고 제한:**
  1. BuildConfig.DEBUG가 true이거나 코드에 등록된 AdMob 테스트 기기 ID 목록에 해당하는 단말에서는 실광고 요청을 차단하고 테스트 광고만 반환하도록 강제함.
  2. 릴리스 빌드에서는 등록된 테스트 기기 ID 외 일반 사용자에게 승인된 실광고가 노출되도록 분리 검증함.
- **광고 ID 관리:** app/build.gradle.kts의 debug 및 release 빌드 타입(buildConfigField 또는 리소스/속성 구성)에서 환경별로 광고 단위 ID를 일괄 관리함.

---

## 4. 프로젝트 파일(디렉토리) 구조
본 프로젝트는 MVVM 패턴과 관심사 분리(SoC)를 명확히 하기 위해 기능 및 계층별로 디렉토리를 구조화합니다.

```
com.frankensosege.frankentools/
├── FrankenToolsApp.kt                    # Application (Room 문자열 시드, InAppUpdate/Ad 초기화)
├── MainActivity.kt                       # Compose 진입점, 가로/세로 회전·수명주기·권한 연동
│
├── data/
│   ├── db/
│   │   ├── AppDatabase.kt                # 측정 기록 등 앱 Room DB
│   │   └── MeasurementRecordDao.kt       # 측정 기록 조회·저장·삭제 DAO
│   ├── model/
│   │   ├── OpenSourceLicense.kt          # 라이선스 항목 데이터 클래스 및 정적 목록
│   │   ├── MeasurementRecordEntity.kt    # 측정값·방위·수평·품질·파일경로/포맷 엔티티
│   │   ├── ExportFormat.kt               # JPEG / PNG 포맷 Enum
│   │   ├── SelectedUnit.kt               # 미터법 / 야드법 단위 Enum
│   │   ├── ThemeMode.kt                  # 라이트/다크, 시각 기준 초기값 판정
│   │   └── LevelTolerance.kt             # 수평 허용 오차 ±0.5°/±1.0°/±2.0°
│   ├── preferences/
│   │   └── SettingsPreferences.kt        # Preferences DataStore 기반 설정 저장소(setup_done, theme_mode, 단위, 진북, 수평 허용 오차, 품질 안내)
│   ├── repository/
│   │   ├── MeasurementRepository.kt      # 측정 기록 저장·조회·삭제 인터페이스
│   │   └── MeasurementRepositoryImpl.kt  # Room 및 로컬 파일 저장소 구현체
│   └── strings/
│       ├── AppStrings.kt                 # UI 동적 문자열 데이터 클래스
│       ├── StringKey.kt                  # 문자열 키 Enum(시드·매핑 오타 방지)
│       ├── SupportedLanguage.kt          # EN, KO, JA, ZH Enum 클래스
│       ├── StringEntity.kt               # Room 엔티티(language + stringKey 복합 키)
│       ├── StringsDao.kt                 # 다국어 쿼리 DAO
│       ├── StringsDatabase.kt            # 다국어 Room DB(파괴적 마이그레이션 허용, 시드 재생성)
│       ├── StringsSeed.kt                # 4개 언어 시드 데이터
│       └── StringsRepository.kt          # 다국어 데이터 제어 및 StateFlow 캐싱
│
├── measurement/                          # 오브젝트 측정·합성 렌더링 엔진
│   ├── ArCoreDepthProvider.kt            # Raw Depth 및 Confidence 취득
│   ├── ArCoreManager.kt                  # ARCore Optional 확인, Session 수명주기·DisplayGeometry, ARCore Optional 지원 확인
│   ├── ArCoreRenderer.kt
│   ├── ArCoreSessionController.kt
│   ├── BackgroundRenderer.kt
│   ├── CameraFrameProvider.kt            # 카메라 프레임 및 intrinsics 관리
│   ├── DepthModels.kt
│   ├── DepthProbe.kt                     # Phase 6까지 DEBUG 전용 검증 도구
│   ├── ObjectDetector.kt                 # EfficientDet-Lite0 INT8 / YOLOX-Nano 인터페이스
│   ├── ObjectSegmenter.kt                # 터치 기반 Interactive Segmentation 인터페이스
│   ├── DepthRegionGrowingSegmenter.kt    # 깊이 영역 확장 임시 Segmenter (Phase 5 교체 대상)
│   ├── ObjectMeasurer.kt                 # 사물 모드 측정 파이프라인
│   ├── SupportPlaneRemover.kt            # 월드 Y 기반 수평 받침면 검출·제거
│   ├── MeasurementFrameProcessor.kt      # 터치 → 깊이 좌표 변환, 프레임별 오버레이 갱신
│   ├── OverlayProjector.kt               # 3D 점군 → 화면 좌표 투영
│   ├── MaskFiller.kt                     # 표시 전용 마스크 빈틈 채움
│   ├── DepthFusion.kt                    # 다중 프레임 Raw Depth 융합(픽셀별 중앙값)
│   ├── DepthEstimator.kt                 # ARCore 주력 / MiDaS v2.1 Small 보조 깊이 처리
│   ├── PointCloudBuilder.kt              # Depth + intrinsics → 3D 점군 생성
│   ├── CoordinateTransformer.kt          # 카메라/월드 좌표계 변환 및 해상도 정합
│   ├── GeometryEstimator.kt              # Outlier 제거, Plane Fitting, PCA/OBB 치수·거리 계산
│   ├── MeasurementQualityEvaluator.kt    # 유효 픽셀·coverage·신뢰도 기반 품질(양호/주의/불가) 판정
│   └── MeasurementOverlayRenderer.kt     # 프레임 + 마스크/치수 + 상단 방위 + 좌우 수평 합성 렌더러
│
├── sensor/                               # 나침반·수평계 센서 엔진
│   ├── SensorRepository.kt               # 센서 가용성 확인 및 onResume/onPause 수명주기 관리
│   ├── CameraHeading.kt                  # 측정 HUD용 후면 카메라 시선 기준 방위각
│   ├── CompassEngine.kt                  # Rotation Vector / Accel+Mag 기반 방위각·방위 문자·회전 보정
│   ├── LevelEngine.kt                    # Roll/Pitch·0.0° 편차·허용 오차 판정·화면 회전 축 재매핑
│   └── MagneticDeclinationProvider.kt    # 위치 기반 GeomagneticField 자기 편각 계산(진북)
│
├── ui/
│   ├── components/                       # 공통 Compose 컴포넌트(상단 방위, 좌우 수평, 드로어, 테마 전환 버튼, 8자 보정 다이얼로그 등)
│   │   ├── SelectableRow.kt              # 라디오 선택 행
│   │   ├── SettingSectionCard.kt         # 설정 카드
│   │   ├── SubScreenTopBar.kt            # 하위 화면 상단 바
│   │   ├── CalibrationDialog.kt          # 보정 다이얼로그
│   │   └── DisplayRotation.kt            # rememberDisplayRotation, KeepScreenOnEffect
│   ├── home/
│   │   ├── MainHomeScreen.kt             # 메인 허브 화면(하단 측정/나침반/수평 전환 및 전면 미리보기 전환)
│   │   ├── MainHomeViewModel.kt          # 메인·탭 전환·전면 미리보기·저장/재측정·히스토리·테마 토글 상태 관리
│   │   └── MainHomeUiState.kt            # 메인·미리보기·파일명/포맷·히스토리·테마(themeMode) UI 상태 모델
│   ├── measurement/
│   │   ├── MeasurementScreen.kt          # 오브젝트 측정 뷰(상단 방위·좌우 수평·치수·품질·드로어)
│   │   ├── MeasurementHud.kt             # 마스크·방위·수평 오버레이 및 결과 카드
│   │   ├── MeasurementHudViewModel.kt    # HUD 센서 상태 관리
│   │   ├── MeasurementFormatter.kt       # 거리·치수 단위 환산 표시
│   │   ├── MeasurementViewModel.kt       # 측정 파이프라인 및 캡처 시점 센서 스냅샷 상태 관리
│   │   └── MeasurementUiState.kt         # 측정 뷰 UI 상태 모델
│   ├── compass/
│   │   ├── CompassScreen.kt              # 나침반 뷰 및 8자 보정 다이얼로그
│   │   ├── CompassViewModel.kt           # 나침반 UDF 상태 관리
│   │   └── CompassUiState.kt             # 나침반 UI 상태 모델
│   ├── level/
│   │   ├── LevelScreen.kt                # 수평계 뷰 및 허용 오차·회전 축 변환 UI
│   │   ├── LevelViewModel.kt             # 수평계 UDF 상태 관리
│   │   └── LevelUiState.kt               # 수평계 UI 상태 모델
│   ├── preview/
│   │   ├── ExportPreviewContent.kt       # 전면 미리보기(합성 이미지, 저장/재측정 버튼, 측정 히스토리 목록 및 사진 조회)
│   │   └── ExportSaveDialogOrSheet.kt    # 파일명(자동 제시·수정) 및 JPEG/PNG 포맷 선택 저장 UI
│   ├── setting/
│   │   ├── OpenSourceLicenseScreen.kt    # 라이선스 고지 화면
│   │   ├── SettingScreen.kt              # 언어(EN/KO/JA/ZH), 단위, 진북+보정, 수평 허용 오차, 품질 안내 설정
│   │   ├── SettingViewModel.kt           # 설정 UDF 상태 관리
│   │   └── SettingUiState.kt             # 설정 UI 상태 모델
│   ├── navigation/
│   │   └── FrankenToolsNavHost.kt        # 화면 간 내비게이션 경로(FrankenToolsRoutes) 및 상태 전달, setup_done 기준 시작 화면 분기
│   └── theme/
│       ├── Color.kt                      # 디자인 시스템 컬러 정의
│       ├── Theme.kt                      # Compose 테마 래퍼(라이트/다크, 다이내믹 컬러 미사용)
│       ├── Type.kt                       # 타이포그래피 시스템
│       └── QualityColors.kt              # 측정 품질 상태 색상 확장 프로퍼티(primary/secondary/error 역할)
│
└── utils/
    ├── AdManager.kt                      # 배너/전면 광고 제어 및 테스트 기기 제한(DEBUG + 테스트 기기 ID)
    ├── AdBanner.kt                       # 하단 배너 Compose 래퍼(오클릭 방지 여백·가로/세로 대응)
    ├── InAppUpdateManager.kt             # Google Play In-App Update(FLEXIBLE 백그라운드 다운로드·재실행 안내)
    ├── FileNameGenerator.kt              # 기본 파일명 자동 생성 및 사용자 입력 파일명 정제(경로 구분자·금지 문자 제거)
    └── PermissionCoordinator.kt          # 카메라·위치(진북) 권한 상태 확인(요청 런처는 Activity에서 관리)
```
---

## 5. 개발 시 주의사항 및 확장 포인트

### 반드시 지켜야 할 원칙

1. **새 UI 텍스트 추가 시**: StringKey 항목 추가 → AppStrings data class 필드 추가 → StringsSeed의 4개 언어 모두 값 추가 → StringsRepository.toAppStrings() 매핑 추가 → MainHomeViewModel.defaultStrings 추가(한국어 기준) — 이 5곳을 반드시 동시에 수정함. 누락 여부는 StringsSeedTest(./gradlew testDebugUnitTest)로 검증하며, FrankenToolsApp.onCreate() 시드 기준을 유지함.
2. **새 언어 추가 금지**: 현재 4개 언어(EN/KO/JA/ZH)가 확정 목록. 추가 필요 시 가이드라인 개정 후 반영함.
3. **하드코딩 문자열 금지**: 모든 사용자 노출 텍스트는 strings.*를 참조하며, 하드코딩을 금지함. 예외: 런처 라벨 app_name(strings.xml). 그 외 사용자 노출 텍스트는 예외 없음.
4. **DB 스키마 변경 시**: AppDatabase 또는 StringsDatabase 스키마 변경 시 반드시 데이터베이스 버전 번호를 상향하고 마이그레이션/시드 흐름을 점검함. StringsDatabase는 시드로 재생성되는 파생 데이터이므로 파괴적 마이그레이션을 허용하고, 측정 기록용 AppDatabase는 반드시 Migration을 제공함. 스키마 JSON(app/schemas/)은 Git에 포함함. 빌드 설정 변경 시 libs.versions.toml과 2-2 빌드 기준선 행을 동기화함.
5. **개인정보 및 저장소 보호:** 카메라 원본 프레임은 저장하지 않고 메모리에서 처리하며, 사용자가 전면 미리보기에서 [저장]을 확정한 합성 이미지 및 측정 기록만 앱 전용 images/ 폴더와 Room DB에 보관함([재측정] 또는 미저장 시 폐기). 진북(True North) 선택 시에만 위치 권한을 요청하며 위치 좌표를 서버로 전송하지 않음. 위치는 COARSE 수준만 사용하며, 편각 산출 직후 좌표는 저장하지 않고 폐기함(캐시는 메모리 한정).
6. **화면 방향·수명주기·리소스 관리:** 전 화면 가로(Landscape)/세로(Portrait) 모드를 모두 지원하며 화면 회전 시 ViewModel StateFlow 상태를 유지하고, ARCore setDisplayGeometry 및 나침반·수평계 좌표축을 재매핑함. ARCore 카메라 좌표계와 SensorManager 좌표계를 혼합 연산하지 않으며, 화면 이탈 및 onPause 시 카메라·ARCore·센서 리소스를 즉시 해제함.
7. **광고·테스트 기기 제한·인앱 업데이트 검증:** BuildConfig.DEBUG 및 코드에 등록된 AdMob 테스트 기기 ID 환경에서는 테스트 광고만 노출되도록 제한하고, 릴리스 빌드에서는 실광고 노출 및 app/build.gradle.kts의 debug/release 광고 ID 구성을 검증함. Google Play In-App Update(FLEXIBLE)는 백그라운드 다운로드 후 재실행 안내가 정상 동작하는지 확인함.
8. **AI 모델·라이선스·스토어 심사 정합성:** Detector, Segmenter, Depth 모델의 코드 및 가중치 라이선스와 마스코트 그래픽 자산·오픈소스 라이브러리의 상업 이용 및 고지 의무를 확인하고, minSdk 28·targetSdk 36·arm64-v8a 및 개인정보처리방침/데이터 보안(Data Safety) 선언과 실제 앱 기능의 일치를 점검함.
9. **시안 이미지 참고 원칙:** UI-UX Design.md의 시안 이미지(.webp)는 화면 UI 구현 시 참고용이며 갱신하지 않음. 시안에 없거나 시안과 다른 항목은 본 문서 및 UI-UX Design.md의 본문 기준으로 구현함.

### 기능상 상충 발생 시

> 새 기능 개발 중 기존 가이드라인과 상충되는 경우, 반드시 먼저 질문하고 답변을 이 문서에 추가사항 안내 후 개발 진행.

---

## 6. Slack Compose Lint 준수 원칙

> **모든 Composable 코드는 Slack Compose Lint 규칙을 전면 준수한다.**
> 신규 코드 작성 및 기존 코드 수정 시 아래 규칙을 체크리스트로 활용한다. 또한 전 화면 가로(Landscape)/세로(Portrait) 모드를 지원하므로 각 화면 및 주요 컴포넌트의 세로·가로 @Preview와 반응형 레이아웃에도 동일한 규칙을 적용한다.

### 6-1. Composable 함수 설계

#### 6-1-1. Modifier 파라미터 필수 선언
- UI를 방출하는 모든 @Composable 함수는 modifier: Modifier = Modifier 파라미터를 선언하고 루트 레이아웃에 전달한다.
- 전면 미리보기, 상단 방위, 좌우 수평, 하단 측정/나침반/수평 전환 바, 히스토리 목록 등 모든 UI 컴포저블에 동일하게 적용한다.

#### 6-1-2. Composable 함수 명명 규칙
- 값을 반환하는 Composable: 소문자 카멜케이스 (`remember`, `produceState` 등 관용어 제외)
- UI를 방출(emit)하는 Composable: **PascalCase** (대문자 시작)
- `@Composable` 람다 파라미터 이름: `content`를 기본으로 사용

#### 6-1-3. 후행 람다 형식 권장
- Unit을 반환하는 Composable에 @Composable 람다를 전달할 때는 후행 람다 형식을 사용한다.

### 6-2. 상태(State) 관리

#### 6-2-1. remember 없이 mutableStateOf 사용 금지
- Composable 내부에서 상태를 생성할 때는 반드시 `remember`로 감싸야 한다. 리컴포지션마다 초기화되는 버그를 방지한다.
- 입력 중인 파일명, 선택된 포맷(JPEG/PNG), 보정 다이얼로그 표시 상태 등 로컬 UI 상태도 remember로 관리하거나 ViewModel StateFlow로 승격한다.

#### 6-2-2. 타입별 특화 State API 사용
| 타입 | 사용할 API |
|------|-----------|
| `Boolean` | `remember { mutableStateOf(false) }` |
| `Int` | `remember { mutableIntStateOf(0) }` |
| `Float` | `remember { mutableFloatStateOf(0f) }` |
| `Long` | `remember { mutableLongStateOf(0L) }` |
| 객체/String(ExportFormat, SelectedUnit, SupportedLanguage 등) | `remember { mutableStateOf(...) }` |

#### 6-2-3. ViewModel State는 StateFlow로, UI에서 collectAsStateWithLifecycle() 사용
- ViewModel 상태는 MutableStateFlow / StateFlow로 노출하고, Compose UI에서는 collectAsStateWithLifecycle()로 수집한다.
- 화면 회전(Portrait/Landscape) 및 백그라운드 전환 시 상태 유실과 불필요한 수집을 방지한다.

### 6-3. 람다와 이벤트 핸들러

#### 6-3-1. 이벤트 콜백 파라미터 명명: `on` + 동사
- 예: onMeasureClick, onCompassClick, onLevelClick, onPreviewClick, onSaveClick, onRemeasureClick, onHistoryItemClick, onLanguageChange, onUnitChange.

#### 6-3-2. 안정적인 람다 참조 유지
- 하위 Composable에 전달하는 콜백 람다가 매번 새 인스턴스로 재생성되지 않도록 상위에서 안정적인 참조를 전달해 불필요한 리컴포지션을 줄인다.

### 6-4. 성능 — 리컴포지션 최소화

#### 6-4-1. 무거운 계산 및 컬렉션/포맷터 캐싱
- 리스트 생성, 단위/각도 포맷팅, 문자열 매핑 등 반복 계산은 remember(key)로 캐싱한다.
- 센서 값(방위각, Roll, Pitch)이나 카메라/Depth 프레임 갱신 주기와 UI 리컴포지션을 분리해 프레임 드롭과 발열을 억제한다.

#### 6-4-2. LaunchedEffect / SideEffect 올바른 사용 및 key 명시
- 부수 효과(side effect)는 반드시 `LaunchedEffect`, `SideEffect`, `DisposableEffect` 내부에서만 처리하고 Composable 본문에서 직접 실행하지 않는다.
- LaunchedEffect, remember에는 반드시 명확한 key를 지정한다.

### 6-5. Compose UI 구성 규칙

#### 6-5-1. LinearProgressIndicator — progress 람다 형식 사용
- progress = { ... } 람다 형식을 사용해 리컴포지션 부하를 줄인다.

#### 6-5-2. Scaffold padding 반드시 사용
- Scaffold가 전달하는 paddingValues는 내부 콘텐츠에 적용하며, 하단 배너 광고(AdBanner) 및 시스템 내비게이션/제스처 영역과 겹쳐 오클릭이 발생하지 않도록 배치한다.

#### 6-5-3. Modifier 체이닝 순서 준수
- 크기(fillMaxWidth, fillMaxSize, width, height) → 패딩(padding) → 클릭/제스처(clickable, selectable) 순서로 선언해 의도하지 않은 패딩 영역 클릭을 방지한다.

#### 6-5-4. InfiniteTransition — label 파라미터 필수 지정
- rememberInfiniteTransition(label = ...) 및 animateFloat(..., label = ...) 등 애니메이션 API에 label을 반드시 지정한다.

### 6-6. 접근성(Accessibility)

#### 6-6-1. 아이콘 버튼에 contentDescription 지정
- 측정·나침반·수평 버튼, 햄버거 메뉴, 보정 버튼, 저장·재측정 버튼, 히스토리 항목 등 모든 아이콘·인터랙티브 요소에 다국어(strings.*) 기반 contentDescription을 제공한다.

#### 6-6-2. RadioButton 및 포맷/단위 선택 접근성
- 라디오 버튼 또는 단일 선택 항목은 RadioButton(..., onClick = null)과 부모 컨테이너의 Modifier.selectable(..., role = Role.RadioButton)을 조합해 접근성 트리 중복을 방지한다.

---

## 7. 측정 엔진·ARCore·성능·검증 기술 기준
### 7-1. 오브젝트 측정 파이프라인 및 3D 기하 계산
- **입력 및 대상 선택:** 카메라 프레임과 ARCore Session/Camera Pose를 취득하고, 선택적 Object Detector(EfficientDet-Lite0 INT8 1차 후보, YOLOX-Nano 비교군)를 보조로 두되 사용자가 화면을 터치해 대상을 선택하는 Interactive Segmentation을 핵심 선택 방식으로 사용한다.
- **Depth 처리:**
  1. 주력(ARCore Raw Depth API): Raw Depth와 Confidence Image를 함께 사용하고, confidence가 낮거나 유효하지 않은 픽셀은 Point Cloud에서 제외한다. 유효 픽셀 수와 coverage를 품질 판정에 포함한다.
  2. 보조(MiDaS v2.1 Small): 상대 깊이(Relative Depth) 모델이므로 metric Depth와 같은 단위의 실제 거리값을 직접 출력하지 않는다. 단순 평균이나 meter 직접 해석을 금지하며, ARCore 유효 Depth 부족 시 형상 보조 또는 별도 scale/shift calibration 실험에만 활용한다.
  3. Depth 값 해석: acquireRawDepthImage16Bits()의 16비트 전체를 mm로 해석하고 0은 무효로 처리함. Confidence 이미지는 8비트(0~255)이며 64 미만 픽셀은 제외함(잠정, Phase 6 확정)
- **3D 좌표 역투영 및 월드 변환:**
  $$X = \frac{(u-c_x)Z}{f_x}, \quad Y = \frac{(v-c_y)Z}{f_y}, \quad Z = D(u,v)$$
  (u, v: Depth 픽셀 좌표, c_x, c_y: 카메라 주점, f_x, f_y: 픽셀 단위 초점거리, D(u,v): metric Depth(m)). 이미지 좌표와 Depth 좌표의 해상도·intrinsics 차이를 반영하고 ARCore Camera Pose로 World 좌표계에 변환한다.
  1. intrinsics: textureIntrinsics를 깊이 이미지 해상도 비율로 스케일링하고, 픽셀 중심 좌표(x + 0.5)로 역투영함
  2. 좌표계: Point Cloud의 camera 배열은 7-1 식의 컴퓨터 비전 규약(x 오른쪽, y 아래, z 전방)이며, World 변환 시 ARCore 카메라 규약(x, −y, −z)으로 바꾼 뒤 Camera.pose 행렬을 적용함
- **치수 추정 및 거리 정의:** 마스크 내부 유효 Depth 추출 → confidence/거리 범위 필터링 → 통계 기반 outlier 제거 → Point Cloud 생성 → PCA 또는 Oriented Bounding Box(OBB) 계산 → 필요 시 평면 피팅 및 물체 형태별 축 보정 → 각 축 최대·최소 범위 차이로 가로·세로·깊이를 산출한다.
  1. 거리 정의: 대표 거리(마스크 내 유효 Depth 기반 대표값, 기본 UI 표시값), 표면 거리(카메라에서 대상 표면까지 거리), 중심 거리(추정 대상 중심까지 거리).
  2. 주의: PCA가 가구 앞·뒤나 상자 가로·세로 등 의미론적 축을 항상 보장하지 않으므로 형태별 보정 전략을 분리하고, 가려진 뒷면·보이지 않는 깊이의 단일 시점 복원 한계를 안내한다.
- **사물 모드 배경면 처리:**
  1. 수평 받침면: 월드 Y(중력축) 기준으로 대상 아래의 수평면을 검출해 제외한 뒤 재분할함. 받침면 자체를 터치한 경우 제거하지 않음.
  2. 수직 배경면(배치 4-B2): 터치 지점보다 뒤에 있고 대상 바깥까지 넓게 이어지는 수직 평면을 검출해 제외한 뒤 재분할함. 대상 앞면을 배경면으로 오인하지 않는 조건을 포함함.
- **평면 모드 파이프라인(배치 4-C):** 기준면 터치 주변의 유효 Depth로 평면(벽 또는 수평면) 피팅 → 모서리 터치별 카메라 시선과 평면의 교점을 World 좌표로 계산 → 4점 사이 거리로 가로·세로, 사각형 넓이로 면적 산출. 대상 내부(유리 등)의 Depth는 사용하지 않음. 무늬 없는 벽은 평면 추정이 실패할 수 있고, 기준면에서 들어가거나 튀어나온 대상은 그만큼 오차가 발생함을 안내함.
- **Phase 4 잠정 상수(Phase 6 확정 대상):**
  1. 영역 확장: 이웃 반경 2px, 인접 깊이 차 max(3cm, 깊이의 3%), 시작점 대비 ±0.6m, 시작점 탐색 반경 4px
  2. Outlier: k=3, σ 하한 1cm
  3. 품질 "깊이 분산 낮음": 1.4826×MAD ÷ 중앙값 ≤ 0.08
  4. 가로·세로: OBB 범위에 1픽셀 피치 가산
  5. 받침면: 밴드 ±1.5cm, 제거 여유 1.5cm, 최소 점 30개·15%, 수평 확산 표준편차 1.5cm, 면 아래 허용 5%, 면 위 최소 50점
  6. 터치 대기 2초, 오버레이 최대 4,000점
  7. 빈틈 채움(표시 전용) 탐색 반경 6px
  8. 다중 프레임 융합: 터치 후 최대 8프레임 또는 0.7초 수집, 변화 없는 중복 프레임 제외, 픽셀별 유효 샘플 중앙값 사용. 측정 중 기기 고정 안내 문구 표시
- **측정 거리 및 품질 기준:** ARCore Depth는 약 0.5~5m 구간에서 가장 안정적인 결과를 기대할 수 있으며, 모든 거리에서 ±1~2cm를 보장하지 않는다. 반사·투명·검은색·무늬 없는 표면, 강한 햇빛, 빠른 움직임, 작은 물체, 심한 가림은 품질 저하(주의 / 측정 불가) 조건으로 표시한다.
- **검증 도구:** DepthProbe(DEBUG 빌드 전용, 0.5초 간격)가 중앙 ROI 통계와 "깊이 대역 점군" 외곽 크기를 Logcat으로 출력함. 릴리스 빌드에서는 동작하지 않음
- Phase 3 잠정 상수(신뢰도 64, 거리 0.5~5m, ROI 30%, 깊이 대역 ±7cm)를 Phase 6 확정 대상
### 7-2. ARCore 런타임 검사 및 모드 정책
- 앱 실행 시 ARCore를 무조건 초기화하지 않으며, ArCoreApk.checkAvailability()(일시 상태 시 폴링) → 측정 진입 시 ArCoreApk.requestInstall() → Session 생성 → Depth API 및 Raw Depth/Confidence 가용성 확인 순서로 검사한다.
- **모드 분류:** ARCore Depth Mode(정식 거리·치수 측정), ARCore No-Depth Mode(일반 AR 추적만 가능, 정밀 3D 측정 제한/비활성화), Sensor Tools Mode(ARCore 미지원 시 나침반·수평계 사용), Experimental Depth Mode(별도 RGB 모델/보정 실험 표시, 정밀 측정 보장 금지).Camera2와 ARCore가 동시에 카메라를 점유하지 않도록 설계하며, ARCore 사용 중에는 ARCore Session의 카메라 프레임과 Pose를 우선 사용하고 ARCore 미지원 경로에서만 별도 카메라 파이프라인을 사용한다.
- **수명주기:** 화면 회전(Activity 재생성) 때마다 Session을 재생성하지 않기 위해 Session은 MeasurementViewModel이 보유함. 탭 이탈·onPause 시 pause()로 카메라를 해제하고, ViewModel 소멸 시 close()함
- **Depth 미지원 기기 처리:** No-Depth Mode로 전환하고 측정 제한 안내
### 7-3. 성능, 배터리 및 단계별 개발 우선순위
- 성능·배터리 기준: 카메라 프리뷰는 30fps 목표(기기 성능에 따라 조정), Object Detection은 5~10fps 또는 요청 시, Segmentation은 대상 선택 시점 중심, Point Cloud/Geometry는 선택된 Mask 영역만 계산한다. AI 모델은 단일 백그라운드 Executor 또는 명확한 스케줄러로 순차 실행하고, 최신 프레임 우선 처리, GPU Delegate 호환성·발열·전력 비교 후 CPU fallback 유지, 저사양 모드 해상도/빈도/밀도 하향, 화면 이탈/onPause 시 카메라·ARCore·센서 리소스 해제를 적용한다.
- 개발 우선순위(Phase 1~6):
  Phase 1: 프로젝트 골격(Compose·Gradle·Manifest·arm64-v8a), MainHomeScreen 및 화면 전환 골격, 카메라 권한·ARCore 지원·센서 존재 확인.
  Phase 2: 나침반(TYPE_ROTATION_VECTOR 우선·8자 보정·자기장 간섭·진북) 및 수평계(TYPE_ACCELEROMETER·회전 축 재매핑·허용 오차).
  Phase 3: ARCore Session 수명주기, Raw Depth/Confidence 수집, intrinsics/Pose 처리, Point Cloud 생성.
  Phase 4: 터치/마스크 Depth 정합, outlier 제거, PCA/OBB/평면 피팅, 거리·치수 계산 및 전면 미리보기/저장/히스토리 연동. 배치 구성: 4-A 기하 엔진 → 4-B 사물 모드 HUD·받침면 제거 → 4-B2 수직 배경면 제거 → 4-C 평면 측정 모드 → 4-D 합성·미리보기·저장·히스토리(두 모드 공통). AdMob 연동은 Phase 6으로 이월하고 전면 광고 호출 지점만 인터페이스로 둠.
  Phase 5: Detector(EfficientDet-Lite0 INT8 vs YOLOX-Nano) 벤치마크, Interactive Segmenter 배포·라이선스 검증, MiDaS v2.1 Small 보조 실험 및 런타임·양자화 결정.
  Phase 6: 기기별 정확도·속도·발열 검증, 측정 거리/물체 유형 한계 확정, AdMob(테스트 기기 제한 포함) 및 In-App Update(FLEXIBLE) 검증, Google Play 정책·라이선스 고지 및 릴리스 빌드.
  **우선순위 원칙: Detector보다 ARCore Depth와 3D Geometry 엔진을 먼저 검증한다.**
### 7-4. 검증 및 인수 기준
- **센서 검증:** 센서 부재 기기 크래시 방지, 방위각 0~359.9° 정상 표시, 화면 회전 시 방위각 유지, 자기장 간섭/정확도 저하 안내, 수평계 Roll/Pitch 부호·축 일치, onPause 시 센서 리스너 해제. 화면 꺼짐 방지 플래그가 탭 이탈 후 남지 않는지 확인.
  1. 구독 종료 즉시 센서 리스너 해제 확인
  2. FLAG_KEEP_SCREEN_ON이 탭 이탈 후 남지 않는지 확인
  3. 자기장 간섭 임계값(25~65µT)을 기기별로 검증
- **구현 방식:** Composable 내 DisposableEffect에서 LocalView.current.keepScreenOn을 설정·해제함. 별도 권한은 필요 없음.
- **측정 및 저장 검증:** ARCore·Depth 미지원 기기 대체/제한 동작, Raw Depth Confidence 필터링, intrinsics·해상도 차이 반영, 마스크 외부 Depth 제외, 품질 저하 조건 안내, 전면 미리보기 → 파일명(자동 제시·수정) 및 JPEG/PNG 선택 저장 → Room DB 기록 및 히스토리 사진 조회 정상 동작. 저장 경로(images/) 생성·기록 확인, 파일명 금지 문자 정제, 외부 저장소 사용 불가 시 내부 저장소 대체 동작.
- **측정 모드 검증:** 벽 앞 사물(정면·45°)의 벽 분리, 사물 앞면의 오제거 여부, 평면 모드의 벽·수평면 대상 치수·면적 오차, 유리창 측정, 모드 전환 시 선택 초기화.
- **광고·업데이트·회전·성능 검증:** BuildConfig.DEBUG 및 테스트 기기 ID 환경에서 테스트 광고만 노출, 릴리스 실광고 및 FLEXIBLE 백그라운드 다운로드 후 재실행 안내 동작, 가로/세로 회전 시 상태 보존 및 오클릭 없음, 저사양/장시간 측정 시 메모리·발열·배터리 및 리소스 해제 확인.
※ Android_AI_Object_Measurement_App_Design.md는 7장까지 본 문서에 통합되었으므로 참고용 아카이브로 보관하거나 정리할 수 있음.
- **정확도 시험 방법:** 거리 구간별(예: 0.5m, 1m, 2m, 3m, 5m) 기준 물체와 캘리퍼스 등 기준 측정기로 실측치를 확보하고, 표면 재질·조명·물체 크기·기기 모델별 반복 측정의 평균 오차·절대 오차·표준편차를 기록하여 오차 분포로 평가한다.

---

## 8. 개인정보·Data Safety·오픈소스 라이선스 고지

### 8-1. 개인정보 및 Google Play Data Safety 선언 기준
| 항목 | 수집 여부 | 처리 방식 | 비고 |
|---|---|---|---|
| 대략적 위치(ACCESS_COARSE_LOCATION) | 선택적(진북 사용 시에만) | 기기 내 처리, 서버 미전송, 저장 안 함 | 편각 산출 직후 좌표 폐기 |
| 카메라 영상 | 앱 사용 중 처리 | 원본 프레임 비저장, 서버 미전송 | ARCore(Google Play Services for AR)가 프레임을 처리하므로 ARCore 개인정보 고지 요건 이행 필요 |
| 저장 이미지·측정 기록 | 사용자가 [저장] 확정한 분만 | 앱 전용 저장소(images/)·Room DB, 서버 미전송 | 갤러리(MediaStore) 미노출, 앱 삭제 시 함께 삭제됨 |
| 광고 데이터 | AdMob SDK가 수집 | 광고 ID·기기 정보 등 SDK 수집 항목 별도 선언 | 지역별 동의(UMP) 필요 여부 검토 |
| 인앱 업데이트 | 별도 수집 없음 | Play 배포본에서만 동작 | - |

1. Data Safety 선언·개인정보처리방침은 실제 앱 기능과 일치해야 하며, 기능·SDK 변경 시마다 동기화 점검함.
2. 개인정보처리방침 URL을 스토어에 등록함(AdMob 사용 및 위치·카메라 권한 사용 근거).
3. ARCore 고지 문구는 Phase 6에서 Google 공식 문서 원문을 재확인한 뒤 확정 기재함.

### 8-2. 오픈소스·SDK 라이선스 고지
| 구성요소 | 라이선스(잠정) | 필수 고지·주의 |
|---|---|---|
| AndroidX / Compose / Room / DataStore | Apache 2.0 | NOTICE 및 오픈소스 고지 포함 |
| Kotlin / Coroutines | Apache 2.0 | 동일 |
| ARCore SDK | Apache 2.0(SDK), 서비스는 Google 약관 | Google Play Services for AR 사용 고지, Cloud Anchors 미사용 확인 |
| AdMob(Play Services Ads) | Google AdMob 정책 | 개인정보처리방침·Data Safety 광고 ID 선언, 오클릭 유도 배치 금지(3-9 부합) |
| Play In-App Update | Android SDK 라이선스 | Play 배포본 한정 |
| Slack Compose Lint | Apache 2.0 | 개발 전용(`lintChecks`), 배포물 미포함 |
| EfficientDet-Lite0 / YOLOX-Nano | Apache 2.0(잠정) | 가중치 출처·학습 데이터(COCO) 라이선스 별도 확인 |
| MiDaS v2.1 Small | MIT(잠정) | 저작권 고지문 포함, 변환 모델 배포 조건 확인 |
| Interactive Segmentation 모델 | 모델 확정 후 기재 | Phase 5 확정 시 라이선스 확인 필수 |

1. 위 라이선스는 잠정값이며, 모델·라이브러리 확정 시점(Phase 5~6)에 라이선스 원문을 재확인하여 확정 기재함.
2. 의존성 추가·버전 변경·모델 교체 시 본 표를 즉시 갱신함.
3. 상업 이용 및 고지 의무가 불명확한 구성요소는 릴리스 빌드에 포함하지 않음.
4. 앱 내 오픈소스 라이선스 화면은 본 표와 동기화하며, 표 갱신 시 화면 데이터를 동시에 갱신함.
5. 앱 내 목록은 현재 빌드에 포함된 구성요소만 표시하며, AI 모델·마스코트는 확정 시 추가함(Slack Compose Lint는 개발 전용이므로 제외).
6. Apache 2.0 구성요소는 저작권 표기와 라이선스 URL이 포함된 고지문을 표시하며, 라이선스 전문 수록 여부는 Phase 6에서 확정함.

## 첨부
1. AppStrings
| KO	| EN	| JA	| ZH |
|---|---|---|---|
|저장된 이미지는 앱 전용 폴더에 보관되며 갤러리에는 표시되지 않습니다./n앱을 삭제하면 함께 삭제됩니다.|Saved images are kept in the app's private folder and are not shown in the gallery./nThey are deleted when the app is uninstalled.|	保存した画像はアプリ専用フォルダに保存され、ギャラリーには表示されません。/nアプリを削除すると一緒に削除されます。|	已保存的图片存放在应用专用文件夹中，不会显示在相册中，/n 卸载应用后会一并删除。|

2. 변경 이력 표
| 버전	| 일자	| 내용 |
|---|---|---|
| 2.4	| 2026-12-18	| Raw Depth 신뢰도 임계값 128→64 완화, 터치 후 다중 프레임 깊이 융합, 마스크 빈틈 채움 표시, 관련 파일·잠정 상수 반영 |
| 2.3	| 2026-12-17	| 측정 모드 2종(사물·평면) 추가, 사물 모드 배경면 처리, Phase 4 배치 구성 및 잠정 상수, 4장 파일 구조 갱신, HUD 방위 기준 명기 |
| 2.2	| 2026-12-10	| Phase 1 완료 반영(빌드 기준선·ChromeOS ABI lint 억제, 테마·저장 경로·QualityColors·드로어 "전체 설정"·라이선스 화면·saveLocationNotice), 5장 원칙 1·3·4·9 보강, 오탈자·중복 문구 정리 |
---