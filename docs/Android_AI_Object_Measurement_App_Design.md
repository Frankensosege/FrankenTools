# Android AI 오브젝트 측정 앱 설계안

- 문서 버전: 1.0
- 작성 기준일: 2026-11-11
- 플랫폼: Android Native
- 개발 언어: Kotlin
- UI 권장안: XML Layout + ViewBinding (초기 구현 단순화, 센서·카메라 수명주기 제어 우선)
- 패키지 예시: `com.example.measuretool`
- 배포 방향: Google Play, 가능한 기능은 온디바이스·오프라인 처리

---

## 1. 프로젝트 개요

### 1.1 목적

스마트폰의 카메라와 센서를 이용해 임의의 사물을 선택하고, 사물까지의 거리 및 실제 크기를 추정하는 앱을 개발한다. 별도 도구 기능으로 나침반과 수평계를 제공한다.

### 1.2 확정된 기능 범위

| 기능 | 주요 기능 | 구현 기반 |
|---|---|---|
| 오브젝트 측정 | 카메라 화면에서 대상 선택, 대상 분할, 거리·가로·세로·깊이 추정 | Camera / ARCore Depth / AI Segmentation / 3D Geometry |
| 나침반 | 방위각 0~359.9°, N·E·S·W 표시, 자기 북쪽·진북 표시 | Android Sensor Framework |
| 수평계 | 좌우·앞뒤 기울기, 0° 기준 편차, 수평 상태 표시 | Accelerometer / Rotation Vector / Gyroscope |
| 측정 기록 | 측정 결과, 단위, 거리, 기기·센서 상태 저장 | Room (후속 구현) |
| 설정 | 단위, 정확도 표시, 진북 사용, 수평 허용 오차, 측정 품질 안내 | DataStore 또는 SharedPreferences |

### 1.3 설계 원칙

1. 측정·나침반·수평계는 독립된 기능 모듈로 구현한다.
2. ARCore는 필수 기능이 아닌 선택 기능(AR Optional)으로 선언한다. ARCore 미지원 기기에서도 나침반과 수평계는 사용 가능해야 한다.
3. AI 모델은 교체 가능하게 설계한다. Detector, Segmenter, Depth estimator를 하나의 모델에 종속시키지 않는다.
4. 모든 내부 거리 단위는 meter(m)로 통일하고 화면에서 cm/mm로 변환한다.
5. 가능하면 온디바이스 처리한다. 사용자가 명시적으로 동기화 기능을 선택하지 않는 한 카메라 영상·측정 데이터는 외부 서버로 전송하지 않는다.
6. 측정 정확도 ±1~2cm는 제품 목표 및 검증 기준이지 모든 기기·거리·물체에서 보장되는 성능이 아니다.

---

## 2. 지원 OS 및 최소 기기 사양

### 2.1 Android API 설정

| 항목 | 설정 | 이유 |
|---|---:|---|
| `minSdk` | 24 (Android 7.0) | ARCore Depth 기능을 사용하는 측정 모듈의 최소 실행 기준 |
| `targetSdk` | 36 (Android 16) | 2026-08-31 이후 Google Play 신규 앱·업데이트 제출 요구사항 |
| `compileSdk` | 36 | Target API와 동일한 SDK로 시작 |
| Java / Kotlin JVM target | 17 | 현재 Android Gradle Plugin 계열의 권장 기준 |
| ABI | `arm64-v8a` 필수 | ARCore 64-bit 배포 요건을 충족하는 기본 ABI |

**중요:** ARCore Optional 앱은 일반적으로 더 낮은 `minSdk`로도 배포할 수 있지만, 이 앱은 ARCore 기반 측정 기능을 핵심 기능으로 포함하므로 `minSdk 24`를 기준으로 통일한다. ARCore 기능 실행은 Android 버전뿐 아니라 Google이 인증한 ARCore 지원 기기인지에 따라 달라진다.

### 2.2 기기 최소사양 정책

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

### 2.3 기능별 하드웨어 의존성

- 오브젝트 측정: 카메라 필수, ARCore 지원 여부 확인 필요. Depth API 미지원 시 측정 기능을 제한하거나 대체 모드로 전환한다.
- 나침반: 회전 벡터 센서 또는 가속도계 + 자기장 센서가 필요하다. 자기장 센서가 없으면 나침반 기능을 비활성화하고 사용자에게 알린다.
- 수평계: 가속도계가 필요하다. 자이로스코프는 동작 중 안정성 향상을 위한 보조 센서이며 필수로 강제하지 않는다.
- 진북: 자기 편각 계산에 위치 정보가 필요하다. 사용자가 진북을 선택한 경우에만 위치 권한을 요청한다.

---

## 3. 앱 화면 및 내비게이션

### 3.1 메인 메뉴

메인 화면에서 다음 세 기능으로 진입한다.

1. 오브젝트 측정
2. 나침반
3. 수평계

측정 화면 안에서는 필요 시 현재 방위각 및 기울기를 보조 정보로 표시할 수 있다. 단, 측정 화면의 ARCore 카메라 좌표계와 SensorManager 좌표계를 명시적으로 변환하지 않은 상태에서 두 값의 수치를 직접 혼합하지 않는다.

### 3.2 오브젝트 측정 화면

- 카메라 프리뷰
- 대상 자동 감지 박스(선택 기능)
- 사용자가 화면을 터치해 측정 대상을 선택하는 기능
- 선택된 대상의 Segmentation Mask 표시
- 거리 표시: 대표 거리 기본값
- 치수 표시: 가로·세로·깊이
- 측정 품질 표시: 양호 / 주의 / 측정 불가
- 다시 측정, 대상 재선택, 결과 저장

거리 표시 정의:
- 표면 거리: 카메라에서 대상 표면까지의 최소/대표 거리
- 중심 거리: 추정된 대상 중심까지의 거리
- 대표 거리: 선택된 마스크 영역의 유효 Depth 값에서 계산한 대표값. 기본 UI 표시값으로 사용한다.

### 3.3 나침반 화면

- 회전하는 나침반 다이얼
- 방위각(0~359.9°)
- 8방위 또는 16방위 문자
- 자기 북쪽 / 진북 모드 표시
- 센서 정확도 및 보정 안내
- 자기장 간섭 경고

### 3.4 수평계 화면

- 원형 버블 또는 십자형 수평 표시
- 좌우 기울기(Roll)
- 앞뒤 기울기(Pitch)
- 수평 기준 0.0°
- 허용 오차 설정(예: ±0.5°, ±1.0°, ±2.0°)
- 기기 방향(Portrait / Landscape)에 따른 축 변환

---

## 4. 전체 시스템 아키텍처

```text
Android Application
│
├── Presentation
│   ├── Home
│   ├── Measurement UI
│   ├── Compass UI
│   ├── Level UI
│   └── Settings / History
│
├── Domain
│   ├── Measurement Use Cases
│   ├── Compass Use Cases
│   ├── Level Use Cases
│   └── Measurement Quality Rules
│
├── Data / Platform
│   ├── Camera Provider
│   ├── ARCore Provider
│   ├── Sensor Provider
│   ├── Local Database
│   └── Settings Repository
│
├── Measurement Engine
│   ├── Object Detector
│   ├── Interactive Segmenter
│   ├── Depth Provider
│   ├── Point Cloud Builder
│   ├── Coordinate Transformer
│   └── Geometry Estimator
│
└── Sensor Tools
    ├── Compass Engine
    ├── Magnetic Declination Provider
    ├── Level Engine
    └── Sensor Calibration / Quality
```

### 4.1 모듈 간 책임

| 모듈 | 책임 |
|---|---|
| Camera Provider | 카메라 프레임 및 카메라 메타데이터 제공 |
| ARCore Provider | ARCore Session, Camera Pose, Depth, Confidence 제공 |
| Object Detector | 후보 객체의 Bounding Box 및 Class 추정 |
| Interactive Segmenter | 사용자 터치 위치를 기준으로 대상 마스크 생성 |
| Depth Provider | metric Depth 및 confidence 데이터 제공 |
| Geometry Estimator | Point Cloud 정제, 평면 추정, PCA/OBB, 치수 계산 |
| Compass Engine | 방위각 및 방향 문자 계산 |
| Level Engine | Roll/Pitch 및 수평 편차 계산 |
| Quality Rules | 데이터 유효성·신뢰도·측정 제한 판단 |

---

## 5. 오브젝트 측정 엔진

### 5.1 처리 파이프라인

```text
Camera Frame
    ↓
ARCore Session / Camera Pose
    ↓
Object Detection (선택적 보조)
    ↓
User Touch Selection
    ↓
Interactive Segmentation
    ↓
ARCore Raw Depth + Confidence
    ↓
Mask + Valid Depth Filtering
    ↓
Camera Coordinate Point Cloud
    ↓
World Coordinate Transformation
    ↓
Outlier Removal / Plane Fitting
    ↓
PCA / Oriented Bounding Box
    ↓
Width / Height / Depth / Distance
    ↓
Quality Assessment + Result UI
```

### 5.2 객체 감지 및 분할

객체 감지는 사용 편의성을 위한 보조 기능이다. COCO 80개 클래스 기반 detector만으로 모든 사물을 인식할 수 없으므로, 사용자가 화면에서 임의의 대상을 터치해 선택하는 Interactive Segmentation을 핵심 선택 방식으로 둔다.

| 구분 | 후보 | 역할 | 상태 |
|---|---|---|---|
| Object Detection | EfficientDet-Lite0 INT8 | 빠른 객체 후보 탐색 | 1차 후보 |
| Object Detection 비교군 | YOLOX-Nano | 경량 모델 성능 비교 | 벤치마크 후보 |
| Segmentation | MediaPipe Interactive Segmenter / MagicTouch 계열 | 사용자 터치 기반 마스크 | Android 배포·가중치 라이선스 검증 후 확정 |
| 대체 Segmentation | MobileSAM 계열 | 범용 분할 실험 | 모델 변환·속도·라이선스 검증 후 결정 |

모델 코드 라이선스와 사전학습 가중치 라이선스는 별도로 확인한다. 모델 파일을 앱에 포함하거나 재배포하기 전에 정확한 체크포인트의 사용·배포·상업적 이용 조건을 확인한다.

### 5.3 Depth 처리

**주력 Depth 소스: ARCore Raw Depth API**

- Raw Depth와 Confidence Image를 함께 사용한다.
- confidence가 낮거나 유효하지 않은 픽셀은 Point Cloud 생성에서 제외한다.
- Full Depth는 시각화 또는 일부 영역 보완 용도로 검토한다.
- Raw Depth는 모든 픽셀을 채우지 않을 수 있으므로 유효 픽셀 수와 coverage를 품질 판단에 포함한다.
- ARCore Depth는 ToF 센서가 반드시 필요한 것은 아니며 지원 기기에서 depth-from-motion을 사용할 수 있다.

**보조 모델: MiDaS v2.1 Small**

- 상대 깊이(Relative Depth) 추정 모델이다.
- ARCore의 metric Depth와 같은 단위의 실제 거리값을 직접 출력하지 않는다.
- MiDaS 출력값을 ARCore Depth와 단순 평균하거나 그대로 meter로 해석하지 않는다.
- ARCore 유효 Depth가 부족한 경우 형상 보조 또는 별도 scale/shift calibration 실험에만 사용한다.
- Android 배포 전 ONNX/TFLite 변환, 연산자 호환성, 메모리 및 지연시간을 검증한다.

### 5.4 3D 좌표 및 치수 계산

카메라 좌표계의 기본 역투영:

\[
X = \frac{(u-c_x)Z}{f_x}, \quad
Y = \frac{(v-c_y)Z}{f_y}, \quad
Z = D(u,v)
\]

- `u, v`: Depth 이미지 픽셀 좌표
- `c_x, c_y`: 카메라 주점
- `f_x, f_y`: 초점거리(픽셀 단위)
- `D(u,v)`: metric Depth(m)

Point Cloud를 ARCore Camera Pose로 World 좌표계에 변환한다. 이미지 좌표와 Depth 좌표의 해상도·intrinsics 차이를 반드시 반영한다.

치수 추정:
1. Segmentation Mask 내부의 유효 Depth만 추출
2. confidence threshold 및 거리 범위로 필터링
3. 통계 기반 outlier 제거
4. Point Cloud 생성
5. PCA 또는 Oriented Bounding Box(OBB) 계산
6. 필요 시 평면 피팅 및 물체 형태별 축 보정
7. 각 축의 최대·최소 범위 차이로 치수 계산

**주의:** PCA는 점군의 주축을 구하지만 가구의 앞·뒤, 상자의 가로·세로처럼 의미론적인 축을 항상 보장하지 않는다. 직육면체·원통·가구·불규칙 물체별 측정 전략을 분리한다. 가려진 뒷면 또는 보이지 않는 깊이는 단일 시점만으로 정확히 복원할 수 없으므로 사용자에게 여러 방향에서 촬영하도록 안내할 수 있다.

### 5.5 측정 거리 및 정확도 정책

- ARCore Depth는 일반적으로 약 0.5~5m 구간에서 가장 정확한 결과를 기대할 수 있다.
- 더 먼 거리의 Depth 추정이 가능하더라도 동일한 정밀도를 의미하지 않는다.
- 모든 거리에서 ±1~2cm를 보장하지 않는다.
- 제품 목표 정확도는 거리·대상 크기·표면 재질·조명·기기별 실측 데이터로 검증한다.
- 반사·투명·검은색·무늬 없는 표면, 강한 햇빛, 빠른 움직임, 작은 물체, 심한 가림은 품질 저하 조건으로 표시한다.
- 결과에는 가능하면 측정 품질 및 오차 범위 또는 신뢰도 등급을 함께 제공한다.

---

## 6. 나침반(Compass) 설계

### 6.1 센서 우선순위

1. `Sensor.TYPE_ROTATION_VECTOR` 사용 가능 여부 확인
2. 미지원 시 `TYPE_ACCELEROMETER` + `TYPE_MAGNETIC_FIELD` 조합으로 회전 행렬 계산
3. `TYPE_GYROSCOPE`는 회전 변화 안정화의 보조 센서로 사용 가능

`TYPE_GAME_ROTATION_VECTOR`는 자기장 기준 북쪽을 제공하지 않으므로 일반 나침반의 기본 센서로 사용하지 않는다.

### 6.2 계산 및 표시

- 회전 벡터 → Rotation Matrix → Orientation/Azimuth
- 방위각을 0°~360° 범위로 정규화
- 화면 방향(Portrait / Landscape)에 따라 축 보정
- 다이얼은 방위각의 반대 방향으로 회전시켜 북쪽이 실제 북쪽 방향을 가리키도록 표시
- 센서 정확도 저하 시 숫자와 다이얼에 경고 표시

### 6.3 자기 북쪽과 진북

- 기본값: 자기 북쪽(Magnetic North)
- 진북(True North): 사용자가 선택했을 때만 위치 권한을 요청하고 `GeomagneticField` 기반 자기 편각을 적용
- 위치 권한 거부 시 자기 북쪽 모드로 유지
- 실내 철제 구조물, 자석, 스피커, 차량 등 자기장 간섭이 큰 장소에서는 보정 안내 표시

### 6.4 센서 수명주기

- 화면이 `onResume` 상태일 때만 센서 등록
- `onPause`에서 반드시 listener 해제
- UI 갱신 주기는 센서 수신 속도와 분리해 불필요한 렌더링을 제한
- 자기장 정확도 상태가 낮으면 figure-eight 동작 등 보정 안내 제공

---

## 7. 수평계(Level / Inclinometer) 설계

### 7.1 계산 기준

- `TYPE_ACCELEROMETER`: 중력 방향을 이용한 정적 기울기 추정
- `TYPE_ROTATION_VECTOR`: 센서 융합된 기기 자세 사용 가능
- `TYPE_GYROSCOPE`: 빠른 회전 변화 추적 및 필터 보조
- 가속도계 단독 측정은 기기가 움직이거나 선형 가속이 발생할 때 중력과 운동 가속도를 구분하기 어려우므로 필터링이 필요하다.

### 7.2 표시값

- Roll: 기기의 좌우 기울기
- Pitch: 기기의 앞뒤 기울기
- 수평 편차: 설정한 기준면 대비 기울기
- 수평 상태: `abs(roll) <= tolerance` 및 `abs(pitch) <= tolerance` 조건을 만족할 때 표시

### 7.3 좌표계 주의사항

Android 센서 좌표계는 화면 회전과 무관한 기기 고정 좌표계를 기준으로 한다. 화면이 세로/가로로 회전하면 `Display` 회전 상태에 맞게 좌표축을 재매핑해야 한다. UI의 수평 버블 방향과 숫자 부호는 실제 기기를 각 방향으로 기울여 검증한다.

---

## 8. 권한 및 AndroidManifest 설계

### 8.1 권한 원칙

- 카메라 권한: 측정 기능 진입 시 요청
- 위치 권한: 진북 기능 사용자가 선택한 경우에만 요청
- 센서 접근: 일반적으로 별도 런타임 권한 불필요
- 인터넷 권한: 초기 오프라인 버전에서는 선언하지 않는다. ARCore 설치·서비스 동작은 Google Play Services for AR 환경에 의존할 수 있다.
- 저장소 권한: 앱 전용 저장소 사용 시 구형 외부 저장소 권한을 추가하지 않는다.

### 8.2 `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.CAMERA" />

    <!-- 진북 모드에서만 런타임 요청 -->
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />

    <!-- 카메라·센서는 일부 기기에서 누락될 수 있으므로 스토어 필수 하드웨어로 강제하지 않음 -->
    <uses-feature
        android:name="android.hardware.camera.any"
        android:required="false" />
    <uses-feature
        android:name="android.hardware.sensor.accelerometer"
        android:required="false" />
    <uses-feature
        android:name="android.hardware.sensor.compass"
        android:required="false" />
    <uses-feature
        android:name="android.hardware.sensor.gyroscope"
        android:required="false" />

    <application
        android:allowBackup="true"
        android:label="Measure Tool"
        android:supportsRtl="true"
        android:theme="@style/Theme.MeasureTool">

        <!-- AR Optional: ARCore 미지원 기기도 앱의 다른 기능 사용 가능 -->
        <meta-data
            android:name="com.google.ar.core"
            android:value="optional" />

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

    </application>
</manifest>
```

참고:
- SDK 버전은 `app/build.gradle.kts`의 `minSdk`, `targetSdk`, `compileSdk`에서 관리한다. Manifest에는 `<uses-sdk>`를 중복 선언하지 않는다.
- AR Optional 앱에는 `android.hardware.camera.ar`를 `required="true"`로 선언하지 않는다. 이 선언은 ARCore 미지원 기기를 Google Play 검색·설치 대상에서 제외할 수 있다.
- 진북 기능을 구현하지 않는 초기 버전에서는 위치 권한 두 줄을 Manifest에서 제거한다.
- `CAMERA` 권한은 측정 기능 진입 시 사용자에게 요청한다. 앱 시작 시 무조건 요청하지 않는다.

---

## 9. Gradle 및 프로젝트 빌드 설정

### 9.1 기준 버전

아래 조합은 Kotlin 2.3.x와 Android Gradle Plugin 8.13.x의 호환 범위를 고려한 보수적인 시작점이다. 프로젝트 생성 시 Android Studio 및 Google Maven에서 실제 배포 가능한 패치 버전을 확인하고 버전 카탈로그에서 일괄 관리한다.

| 구성요소 | 기준 버전 |
|---|---:|
| Android Gradle Plugin | 8.13.2 |
| Gradle Wrapper | 8.13 |
| Kotlin | 2.3.21 |
| JDK | 17 |
| compileSdk | 36 |
| targetSdk | 36 |
| minSdk | 24 |
| ARCore SDK | 1.57.0 |

### 9.2 프로젝트 루트 `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MeasureTool"
include(":app")
```

### 9.3 프로젝트 루트 `build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.3.21" apply false
}
```

### 9.4 `gradle/wrapper/gradle-wrapper.properties`

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.13-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

### 9.5 `app/build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.measuretool"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.measuretool"
        minSdk = 24
        targetSdk = 36

        versionCode = 1
        versionName = "1.0.0"

        // ARCore 64-bit 호환을 기본으로 보장
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0")
    implementation("androidx.activity:activity-ktx:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")

    // ARCore: Depth API / Camera Pose / Motion Tracking
    implementation("com.google.ar:core:1.57.0")

    // 후속 단계에서 추가:
    // Room: 측정 기록 DB
    // DataStore: 앱 설정
    // LiteRT/TFLite 또는 ONNX Runtime: 확정된 AI 모델 실행
    // MediaPipe Tasks: 실제 선택한 Segmenter가 지원하는 경우에만 추가
}
```

**빌드 설정 메모**
- 위 의존성 버전은 프로젝트 시작 기준이다. 실제 빌드 시 Maven Central/Google Maven에 배포된 버전 및 Android Studio 호환성을 확인한다.
- AI 추론 라이브러리는 아직 최종 모델과 런타임을 확정하지 않았으므로 기본 Gradle 의존성에 미리 고정하지 않는다.
- EfficientDet-Lite0, YOLOX-Nano, MiDaS의 최종 런타임은 TFLite/LiteRT, ONNX Runtime, NCNN 중 실제 변환·벤치마크 결과로 결정한다.
- ARCore를 사용하는 앱은 `arm64-v8a` ABI를 포함해야 한다. 32-bit-only 패키지는 64-bit 기기에서 ARCore 실행에 문제가 발생할 수 있다.
- 패키징 제외 규칙은 라이선스 고지 의무를 무시하기 위한 수단으로 사용하면 안 된다. 최종 배포물에는 각 라이브러리·모델의 LICENSE 및 NOTICE 요구사항을 별도로 반영한다.

### 9.6 `app/proguard-rules.pro`

```proguard
# ARCore 및 AI 런타임을 추가할 때 해당 라이브러리의 공식 난독화 규칙을 반영한다.
# 모델 로딩에 reflection을 사용하는 경우 해당 모델 로더 클래스가 제거되지 않도록 keep 규칙을 추가한다.
```

---

## 10. 권장 프로젝트 디렉터리 구조

```text
MeasureTool/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/
│   └── wrapper/
│       └── gradle-wrapper.properties
│
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        └── main/
            ├── AndroidManifest.xml
            ├── assets/
            │   └── models/
            │       ├── detector/
            │       ├── segmenter/
            │       └── depth/
            ├── java/com/example/measuretool/
            │   ├── app/
            │   │   ├── MeasureToolApp.kt
            │   │   └── MainActivity.kt
            │   ├── core/
            │   │   ├── common/
            │   │   ├── permission/
            │   │   ├── sensor/
            │   │   └── util/
            │   ├── data/
            │   │   ├── local/
            │   │   ├── repository/
            │   │   └── settings/
            │   ├── domain/
            │   │   ├── measurement/
            │   │   ├── compass/
            │   │   └── level/
            │   ├── feature/
            │   │   ├── home/
            │   │   ├── measurement/
            │   │   ├── compass/
            │   │   ├── level/
            │   │   └── settings/
            │   └── platform/
            │       ├── camera/
            │       ├── arcore/
            │       └── sensors/
            └── res/
                ├── layout/
                ├── drawable/
                ├── mipmap/
                ├── values/
                └── navigation/
```

### 10.1 주요 클래스 초안

| 클래스 | 역할 |
|---|---|
| `ArCoreManager` | ARCore 설치·지원 확인, Session 생성·종료 |
| `ArCoreDepthProvider` | Raw Depth 및 Confidence 취득 |
| `CameraFrameProvider` | 카메라 프레임과 intrinsics 관리 |
| `ObjectDetector` | detector 공통 인터페이스 |
| `ObjectSegmenter` | 터치 위치 기반 mask 생성 인터페이스 |
| `PointCloudBuilder` | Depth + intrinsics → 3D 점군 |
| `GeometryEstimator` | PCA/OBB/평면 피팅 및 치수 추정 |
| `MeasurementQualityEvaluator` | 유효 픽셀, confidence, coverage, 분산 평가 |
| `SensorRepository` | 센서 검색 및 이벤트 구독 |
| `CompassEngine` | 방위각·방위 문자 계산 |
| `LevelEngine` | Roll/Pitch 계산 및 필터링 |
| `MagneticDeclinationProvider` | 자기 편각 및 진북 보정 |
| `PermissionCoordinator` | 기능별 런타임 권한 처리 |

---

## 11. ARCore 실행 및 대체 모드 정책

### 11.1 런타임 검사

앱 실행 시 ARCore를 무조건 초기화하지 않는다.

1. `ArCoreApk.checkAvailabilityAsync()`로 지원 여부 확인
2. 지원 기기면 측정 기능 진입 시 `ArCoreApk.requestInstall()` 처리
3. 사용자 설치 승인 후 ARCore `Session` 생성
4. Depth API 지원 여부 확인
5. Raw Depth 및 Confidence 취득 가능 여부 확인
6. 미지원이면 측정 모드를 제한하고 원인을 표시

### 11.2 모드

| 모드 | 조건 | 동작 |
|---|---|---|
| ARCore Depth Mode | ARCore + Depth 지원 | 정식 거리·치수 측정 |
| ARCore No-Depth Mode | ARCore 지원, Depth 미지원 | 일반 AR 추적만 가능. 정확한 3D 측정은 비활성화 또는 제한 |
| Sensor Tools Mode | ARCore 미지원 | 나침반·수평계 사용 |
| Experimental Depth Mode | 별도 RGB 모델 및 보정 실험 | 실험 기능으로 표시, 정밀 측정 보장 금지 |

Camera2와 ARCore가 동시에 카메라를 점유하도록 설계하지 않는다. ARCore 사용 중에는 ARCore Session이 제공하는 카메라 프레임과 Pose를 우선 사용하고, ARCore 미지원 경로에서만 별도 Camera2 파이프라인을 사용한다.

---

## 12. 성능 및 배터리 정책

| 작업 | 권장 실행 빈도 |
|---|---|
| Camera Preview | 30fps 목표, 기기 성능에 따라 조정 |
| Object Detection | 5~10fps 또는 사용자 요청 시 |
| Segmentation | 사용자가 대상을 선택한 시점 중심 |
| ARCore Depth | 측정에 필요한 프레임에서 처리 |
| Point Cloud / Geometry | 선택된 Mask 영역만 계산 |
| Compass UI | 센서 이벤트 수신 후 제한된 UI 갱신 |
| Level UI | 센서 이벤트 수신 후 제한된 UI 갱신 |

- AI 모델은 가능한 한 단일 백그라운드 Executor에서 순차 실행하거나 명확한 추론 스케줄러를 둔다.
- 카메라 프레임을 무제한 큐에 쌓지 않고 최신 프레임 우선 방식으로 처리한다.
- 사용자가 화면을 떠나면 카메라와 센서 리스너를 해제한다.
- GPU Delegate는 기기별 호환성·발열·전력 소모를 비교한 후 선택하고 CPU fallback을 유지한다.
- 저사양 모드에서는 입력 해상도, detection 빈도, point cloud density를 낮춘다.

---

## 13. 개인정보 및 오프라인 처리

- 기본 기능은 로컬 기기에서 처리한다.
- 카메라 프레임은 측정 중 메모리에서 처리하고 필요하지 않은 원본 프레임은 저장하지 않는다.
- 측정 기록은 사용자가 저장을 선택한 결과만 로컬 DB에 보관한다.
- 진북 기능에서만 위치 권한을 요청하며, 위치 좌표를 서버로 전송하지 않는다.
- 모델 파일 및 오프라인 기능은 앱 패키지 또는 앱 전용 저장소에서 관리한다.
- 향후 광고·분석 SDK를 추가할 경우 카메라·위치 데이터와 분리하고 개인정보 처리방침을 갱신한다.

---

## 14. 개발 단계 및 우선순위

### Phase 1 — 프로젝트 골격 및 기기 기능 검사
- Kotlin 프로젝트 생성
- Gradle 및 Manifest 구성
- 메인 화면과 기능별 화면
- 카메라 권한 및 ARCore 지원 확인
- 센서 존재 여부 검사

### Phase 2 — 나침반 및 수평계
- Rotation Vector 기반 나침반
- Accelerometer 기반 수평계
- 화면 회전 보정
- 센서 정확도·자기장 간섭 안내
- 진북 모드 및 위치 권한 흐름

### Phase 3 — ARCore Depth 측정 기반
- ARCore Session 수명주기
- Raw Depth / Confidence 수집
- 카메라 intrinsics 및 Pose 처리
- Depth 시각화 및 거리 샘플 검증
- Point Cloud 생성

### Phase 4 — 기하 계산 엔진
- 터치 좌표 → 대상 영역
- mask와 Depth 정합
- outlier 제거
- PCA / OBB / plane fitting
- 가로·세로·깊이 및 거리 추정

### Phase 5 — AI 모델 통합
- EfficientDet-Lite0와 YOLOX-Nano 벤치마크
- Interactive Segmenter 배포 및 라이선스 검증
- MiDaS v2.1 Small 보조 실험
- 모델 런타임 및 양자화 결정

### Phase 6 — 품질 검증 및 배포
- 기기별 정확도·속도·발열 검증
- 측정 가능 거리 및 물체 유형별 제한 확정
- Google Play 정책 및 개인정보 고지
- 모델·라이브러리 라이선스 고지
- Release APK/AAB 빌드

**개발 우선순위 권장:** Phase 1 → Phase 2 → Phase 3 → Phase 4 → Phase 5. Detector보다 ARCore Depth와 3D Geometry 엔진을 먼저 검증한다. Detector는 교체 가능한 보조 모듈이다.

---

## 15. 검증 및 인수 기준

### 15.1 센서 기능

- [ ] 센서가 없는 기기에서 앱이 비정상 종료되지 않는다.
- [ ] 나침반 방위각이 0°~360° 범위로 정상 표시된다.
- [ ] 기기 회전 및 화면 방향 변경 시 방위각이 올바르게 유지된다.
- [ ] 자기장 간섭 및 센서 정확도 저하를 사용자에게 표시한다.
- [ ] 수평계 Roll/Pitch 부호와 축이 실제 기울기 방향과 일치한다.
- [ ] `onPause` 이후 센서 listener가 해제된다.

### 15.2 측정 기능

- [ ] ARCore 미지원 기기에서 측정 메뉴가 적절히 비활성화되고 다른 기능은 동작한다.
- [ ] ARCore 설치·권한 거부·Depth 미지원 상황을 처리한다.
- [ ] Raw Depth Confidence 기준으로 잘못된 픽셀을 제거한다.
- [ ] 카메라 intrinsics와 Depth 해상도 차이를 반영한다.
- [ ] 대상 마스크 바깥의 Depth가 치수 계산에 포함되지 않는다.
- [ ] 실제 기준 길이와 비교해 거리별 오차를 기록한다.
- [ ] 반사·투명·저텍스처·가림 대상은 품질 저하를 표시한다.

### 15.3 성능

- [ ] 지원 기준 기기에서 카메라 프리뷰가 안정적으로 유지된다.
- [ ] 저사양 모드에서 메모리 부족 또는 앱 종료가 발생하지 않는다.
- [ ] 장시간 측정 시 과도한 발열·배터리 소모를 기록한다.
- [ ] 카메라 및 센서 리소스가 화면 종료 후 해제된다.

### 15.4 정확도 시험 방법

- 거리 구간별(예: 0.5m, 1m, 2m, 3m, 5m) 기준 물체를 사용한다.
- 가로·세로·깊이 치수를 캘리퍼스 또는 검증된 기준 측정기로 확보한다.
- 표면 재질·조명·물체 크기·기기 모델을 시험 기록에 포함한다.
- 각 조건에서 반복 측정하고 평균 오차, 절대 오차, 표준편차를 계산한다.
- ±1~2cm 목표는 모든 조건의 평균만으로 판단하지 말고 거리·물체군별 오차 분포로 평가한다.

---

## 16. 아직 확정이 필요한 항목

다음 항목은 설계 후보이며 실제 기기 테스트와 라이선스 확인 후 최종 확정한다.

1. 테스트용 실제 Android 기기 모델 및 ARCore Depth 지원 여부
2. Segmentation 모델 및 정확한 가중치 파일
3. EfficientDet-Lite0와 YOLOX-Nano 중 최종 detector
4. MiDaS 모델을 실제 앱에 포함할지 여부
5. TFLite/LiteRT, ONNX Runtime, NCNN 중 최종 추론 런타임
6. 측정 결과 저장 방식 및 내보내기 기능
7. 진북 모드 기본값 및 위치 권한 UX
8. 수평계의 기본 허용 오차
9. 치수 축을 물체의 의미론적 가로·세로·높이로 보정할 물체 유형 범위

---

## 17. 공식 참고자료

- [ARCore 지원 기기 목록](https://developers.google.com/ar/devices)
- [ARCore Android 앱 설정 및 의존성](https://developers.google.com/ar/develop/java/enable-arcore)
- [ARCore SDK Android GitHub / Releases](https://github.com/google-ar/arcore-android-sdk/releases)
- [ARCore Depth API 개요](https://developers.google.com/ar/develop/depth)
- [Android Position Sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_position)
- [Android 빌드 구성](https://developer.android.com/build)
- [Android Gradle Plugin 호환성](https://developer.android.com/build/releases/about-agp)
- [Kotlin Gradle Plugin 호환성](https://kotlinlang.org/docs/gradle-configure-project.html)
- [Google Play 대상 API 수준 요구사항](https://developer.android.com/google/play/requirements/target-sdk)

---

## 18. 최종 설계 결론

본 앱은 **오브젝트 측정 엔진 + 센서 도구 엔진**의 두 축으로 구성한다.

- 오브젝트 측정: ARCore Raw Depth + Confidence를 metric depth의 주력으로 사용하고, Interactive Segmentation과 3D Geometry로 실제 치수를 추정한다.
- 나침반: Rotation Vector 우선, 가속도계·자기장 센서 조합을 대체 경로로 사용한다.
- 수평계: 가속도계 기반 정적 기울기를 기본으로 하고 Rotation Vector 및 Gyroscope를 보조 활용한다.
- 앱 배포: ARCore Optional, `minSdk 24`, `targetSdk 36`, Kotlin, Java 17, 64-bit ARM 기준으로 시작한다.
- 모델은 초기부터 한꺼번에 통합하지 않고 ARCore Depth와 Geometry의 검증 이후 detector·segmenter·relative-depth 모델을 추가한다.
- ±1~2cm는 검증해야 할 목표이며, 측정 거리와 물체 특성에 따라 정확도 한계를 사용자에게 투명하게 제공한다.
