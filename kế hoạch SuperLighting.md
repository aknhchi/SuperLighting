# SuperLighting — Edge Lighting App — Kế hoạch triển khai

Xây dựng ứng dụng **Edge Lighting** (Đèn viền LED) cho điện thoại Android, sử dụng hiệu ứng đèn LED gradient chạy xung quanh viền màn hình trên Home Screen, Lock Screen và Caller ID. Áp dụng kiến trúc **Clean Architecture + MVVM + Hilt** theo chuẩn đã thiết lập.

---

## User Review Required

> [!IMPORTANT]
> **Package Name:** Hiện tại project dùng `com.example.superlighting`. Bạn có muốn đổi sang package name chính thức không? (VD: `com.superlighting.edgelight`)

> [!IMPORTANT]
> **Edge Lighting Core Engine:** Ứng dụng này cần vẽ hiệu ứng ánh sáng gradient animation chạy vòng quanh viền màn hình. Tôi sẽ sử dụng **Custom Canvas Drawing** (Path + Shader + ValueAnimator) trên một `SurfaceView`/`View` overlay trong suốt. Cách tiếp cận này đạt hiệu suất cao (60fps) và kiểm soát toàn bộ hiệu ứng. Bạn có đồng ý?

> [!IMPORTANT]
> **Overlay Service:** Tính năng "Always on Display" overlay trên tất cả ứng dụng yêu cầu `SYSTEM_ALERT_WINDOW` permission và chạy Foreground Service. Đây là tính năng cốt lõi, sẽ cần hướng dẫn user bật quyền đặc biệt trong Settings.

> [!WARNING]
> **Caller ID:** Tính năng hiển thị Edge Light khi có cuộc gọi đến cần `READ_PHONE_STATE` permission. Trên Android 12+ sẽ cần xử lý thêm do hạn chế notification trampoline.

---

## Tổng quan kiến trúc

```mermaid
graph TB
    subgraph "UI Layer"
        A[SplashFragment] --> B[HomeFragment]
        B --> C[EdgeColorFragment]
        B --> D[EdgeShapeFragment]
        B --> E[SettingsFragment]
        B --> F[BackgroundFragment]
        B --> G[AnimationDirectionFragment]
        B --> H[NotchSettingsFragment]
    end
    
    subgraph "Domain Layer"
        I[EdgeConfigRepository Interface]
        J[EdgePresetUseCase]
        K[EdgeColorModel / EdgeShapeModel]
    end
    
    subgraph "Data Layer"
        L[EdgeConfigRepositoryImpl]
        M[DataStore Preferences]
        N[Room Database - Presets]
    end
    
    subgraph "Service Layer"
        O[EdgeLightingService - Foreground]
        P[EdgeLightingView - Custom Canvas]
        Q[CallerIdReceiver]
    end
    
    B --> I
    I --> L
    L --> M
    L --> N
    O --> P
```

---

## Phase 1: Core Infrastructure (Base Setup)

Thiết lập nền tảng dự án: Hilt DI, Navigation, Base Classes, ViewBinding, Dependencies.

### Build Configuration

#### [MODIFY] [libs.versions.toml](file:///c:/Users/DELL/AndroidStudioProjects/SuperLighting/gradle/libs.versions.toml)
Thêm toàn bộ dependencies mới:
- **Hilt** `2.51.1` + KSP `2.0.21-1.0.28`
- **Navigation** `2.9.0` (Fragment + UI + Safe Args)
- **Lifecycle** `2.9.0` (ViewModel, LiveData, Runtime)
- **Coroutines** `1.10.2`
- **Room** `2.7.1` (Runtime, KTX, KSP compiler)
- **DataStore** `1.1.7`
- **Coil3** `3.1.0` (core, gif, okhttp)
- **Lottie** `6.6.3`
- **Timber** `5.0.1`
- **sdp-android** `1.1.1` / **ssp-android** `1.1.1`
- **ColorPicker** (cho custom color feature)
- **Firebase BoM**, Crashlytics, Analytics, RemoteConfig

#### [MODIFY] [build.gradle.kts (Project)](file:///c:/Users/DELL/AndroidStudioProjects/SuperLighting/build.gradle.kts)
Thêm plugins: `hilt`, `ksp`, `navigation-safe-args`, `google-services`, `firebase-crashlytics`.

#### [MODIFY] [build.gradle.kts (App)](file:///c:/Users/DELL/AndroidStudioProjects/SuperLighting/app/build.gradle.kts)
- Apply plugins: `hilt`, `ksp`, `navigation-safe-args`
- Enable `viewBinding`
- Thêm tất cả implementation dependencies

---

### Base Classes

#### [NEW] `base/BaseActivity.kt`
- Abstract Activity với ViewBinding generic
- Edge-to-edge setup, status bar handling

#### [NEW] `base/BaseFragment.kt`
- ViewBinding generic với auto-clear `onDestroyView`
- `safeNav()` function cho an toàn điều hướng
- Lifecycle-aware Flow collection helpers
- Firebase Analytics auto screen tracking

#### [NEW] `base/BaseViewModel.kt`
- `UiState<T>` sealed class (Loading, Success, Error)
- Loading state management

#### [NEW] `base/BaseBottomSheet.kt`
- ViewBinding generic BottomSheet

---

### Dependency Injection

#### [NEW] `di/AppModule.kt`
- Provide `Application` context, DataStore instance

#### [NEW] `di/DatabaseModule.kt`
- Provide Room database, DAOs

#### [NEW] `di/RepositoryModule.kt`
- `@Binds` mapping interfaces → implementations

---

### Application & Navigation

#### [NEW] `SuperLightingApp.kt`
- `@HiltAndroidApp`, Timber init

#### [MODIFY] [AndroidManifest.xml](file:///c:/Users/DELL/AndroidStudioProjects/SuperLighting/app/src/main/AndroidManifest.xml)
- Khai báo Application class
- Permissions: `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, `READ_PHONE_STATE`, `RECEIVE_BOOT_COMPLETED`
- Service declarations

#### [NEW] `res/navigation/nav_graph.xml`
- Splash → Home → (EdgeColor, EdgeShape, Settings, Background, AnimDirection, NotchSettings)

#### [MODIFY] `MainActivity.kt`
- Kế thừa `BaseActivity`, setup NavController, single-activity architecture

---

### Utility/Extension

#### [NEW] `util/ViewExt.kt`
- `setOnSingleClickListener()` (chống double click)
- `View.visible()`, `View.gone()`, `View.invisible()`

#### [NEW] `util/FlowExt.kt`
- `collectLatestLifecycleFlow()` helper

#### [NEW] `util/ContextExt.kt`
- Screen size, status bar height, navigation bar height helpers
- `canDrawOverlays()` check

#### [NEW] `util/Constants.kt`
- App-wide constants

---

## Phase 2: Edge Lighting Core Engine

Đây là trái tim ứng dụng — vẽ hiệu ứng ánh sáng gradient hoạt ảnh chạy quanh viền màn hình.

### Core Drawing Engine

#### [NEW] `engine/EdgeLightingView.kt`
Custom View chịu trách nhiệm render hiệu ứng Edge Light:
- **Canvas Path:** Tính toán đường viền theo bo tròn 4 góc màn hình (corner radius)
- **Gradient Shader:** `SweepGradient` hoặc `LinearGradient` xoay vòng với multi-color stops
- **Animation:** `ValueAnimator` liên tục thay đổi offset gradient → tạo hiệu ứng chuyển động
- **Configurable:**
  - `borderWidth` (độ rộng viền LED)
  - `colors` (mảng màu gradient)
  - `animationSpeed` (tốc độ di chuyển)
  - `animationDirection` (Left→Right, Right→Left, Top→Bottom, v.v.)
  - `cornerRadius` (bo góc theo thiết bị)
  - `notchType` & `notchDimensions` (hỗ trợ Notch)

#### [NEW] `engine/EdgeLightingConfig.kt`
Data class chứa toàn bộ cấu hình:
```kotlin
data class EdgeLightingConfig(
    val colors: List<Int>,           // Gradient colors
    val borderWidth: Float,          // dp
    val animationSpeed: Long,        // ms per cycle
    val animationDirection: AnimDirection,
    val cornerRadius: Float,
    val notchType: NotchType,
    val notchWidth: Float,
    val notchHeight: Float,
    val notchRadius: Float,
    val shapeType: ShapeType,        // Border shape
    val isEnabled: Boolean
)
```

#### [NEW] `engine/NotchType.kt`
```kotlin
enum class NotchType {
    NONE, INFINITY_U, INFINITY_V, DISPLAY_HOLE, WIDE_NOTCH
}
```

#### [NEW] `engine/AnimDirection.kt`
```kotlin
enum class AnimDirection {
    CLOCKWISE, COUNTER_CLOCKWISE, 
    LEFT_TO_RIGHT, RIGHT_TO_LEFT,
    TOP_TO_BOTTOM, BOTTOM_TO_TOP
}
```

#### [NEW] `engine/ShapeType.kt`
```kotlin
enum class ShapeType {
    RECTANGLE,       // Viền chữ nhật bo góc chuẩn
    HEART,           // 💖
    STAR,            // ⭐
    DIAMOND,         // 💎
    SUN,             // 🌞
    EMOJI_COOL,      // 😎
    CIRCLE,          // ⭕
    HEXAGON,         // ⬡
    CUSTOM           // User-drawn
}
```

#### [NEW] `engine/shapes/ShapePathProvider.kt`
Interface & implementations cho mỗi ShapeType:
- Tạo `Path` tương ứng theo từng hình dạng
- Hỗ trợ scale path theo kích thước màn hình

---

## Phase 3: Domain & Data Layer

### Domain Models

#### [NEW] `domain/model/EdgePreset.kt`
Preset cấu hình màu sắc (48 tổ hợp gradient):
```kotlin
data class EdgePreset(
    val id: Int,
    val name: String,
    val colors: List<Int>,
    val isPremium: Boolean = false
)
```

#### [NEW] `domain/model/EdgeShape.kt`
```kotlin
data class EdgeShape(
    val id: Int,
    val name: String,
    val shapeType: ShapeType,
    val iconRes: Int,
    val isPremium: Boolean = false
)
```

#### [NEW] `domain/model/BackgroundPreset.kt`
```kotlin
data class BackgroundPreset(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val matchingColors: List<Int>,  // Edge colors that match this bg
    val category: String
)
```

### Domain Repository Interfaces

#### [NEW] `domain/repository/EdgeConfigRepository.kt`
```kotlin
interface EdgeConfigRepository {
    fun getEdgeConfig(): Flow<EdgeLightingConfig>
    suspend fun saveEdgeConfig(config: EdgeLightingConfig)
    fun getColorPresets(): Flow<List<EdgePreset>>
    fun getShapes(): Flow<List<EdgeShape>>
    fun getBackgrounds(): Flow<List<BackgroundPreset>>
    suspend fun saveCustomColors(colors: List<Int>)
}
```

### Data Layer Implementation

#### [NEW] `data/preferences/EdgePreferencesManager.kt`
Sử dụng DataStore Preferences lưu trữ:
- Selected colors, border width, animation speed/direction
- Notch type & dimensions
- Shape type
- Service enabled/disabled state
- Caller ID enabled state

#### [NEW] `data/local/EdgePresetData.kt`
Hardcoded 48 color presets + shape presets + background presets

#### [NEW] `data/repository/EdgeConfigRepositoryImpl.kt`
Implementation đầy đủ, inject DataStore + Room

#### [NEW] `data/room/EdgeDatabase.kt`
Room DB cho custom presets, saved configurations

#### [NEW] `data/room/dao/CustomPresetDao.kt`
CRUD cho custom user presets

#### [NEW] `data/room/entity/CustomPresetEntity.kt`
Room entity cho user-saved presets

---

## Phase 4: UI Screens (Presentation Layer)

### Splash Screen

#### [NEW] `ui/splash/SplashFragment.kt`
- Lottie animation logo
- Preload configs from DataStore
- Navigate → Home sau 2-3s

#### [NEW] `res/layout/fragment_splash.xml`

---

### Home Screen (Dashboard)

#### [NEW] `ui/home/HomeFragment.kt`
Màn hình chính với grid các tính năng:
1. **Preview Area** — Xem trước hiệu ứng Edge Light trực tiếp
2. **Quick Toggle** — Bật/tắt Edge Lighting service
3. **Feature Grid:**
   - 🎨 Edge Colors
   - 🔷 Edge Shapes
   - 📱 Overlay All Apps
   - 📞 Caller ID
   - 📐 Notch Settings
   - 🖼️ 4K Backgrounds
   - 🔄 Animation Direction
   - ⚙️ Border Settings

#### [NEW] `ui/home/HomeViewModel.kt`
- Load current config, service status
- Toggle service on/off

#### [NEW] `ui/home/adapter/FeatureAdapter.kt`
Grid adapter cho feature cards

#### [NEW] `res/layout/fragment_home.xml`
#### [NEW] `res/layout/item_feature_card.xml`

---

### Edge Color Screen

#### [NEW] `ui/edgecolor/EdgeColorFragment.kt`
- Grid hiển thị 48 preset gradient
- Nút "Custom Color" → mở ColorPicker
- Preview hiệu ứng real-time khi chọn

#### [NEW] `ui/edgecolor/EdgeColorViewModel.kt`
#### [NEW] `ui/edgecolor/adapter/ColorPresetAdapter.kt`
#### [NEW] `res/layout/fragment_edge_color.xml`
#### [NEW] `res/layout/item_color_preset.xml`

---

### Edge Shape Screen

#### [NEW] `ui/edgeshape/EdgeShapeFragment.kt`
- Grid hiển thị các hình dạng: Rectangle, Heart, Star, Diamond, Sun, Emoji...
- Preview khi chọn shape

#### [NEW] `ui/edgeshape/EdgeShapeViewModel.kt`
#### [NEW] `ui/edgeshape/adapter/ShapeAdapter.kt`
#### [NEW] `res/layout/fragment_edge_shape.xml`
#### [NEW] `res/layout/item_shape.xml`

---

### Settings Screen (Border Settings)

#### [NEW] `ui/settings/SettingsFragment.kt`
Toàn bộ tuỳ chỉnh viền:
- **SeekBar:** Border Width (1-20dp)
- **SeekBar:** Animation Speed (slow ↔ fast)
- **Spinner/Radio:** Animation Direction (6 options)
- **Toggle:** Overlay on All Apps
- **Toggle:** Caller ID Edge Light
- **Section:** Notch Settings (Type, Width, Height, Radius)
- **Button:** Reset to Defaults

#### [NEW] `ui/settings/SettingsViewModel.kt`
#### [NEW] `res/layout/fragment_settings.xml`

---

### Notch Settings Screen

#### [NEW] `ui/notch/NotchSettingsFragment.kt`
- Chọn loại Notch: None, U, V, Hole, Wide
- SeekBars: Notch width, height, radius
- Preview hiệu ứng với notch setting

#### [NEW] `ui/notch/NotchSettingsViewModel.kt`
#### [NEW] `res/layout/fragment_notch_settings.xml`

---

### Background Screen

#### [NEW] `ui/background/BackgroundFragment.kt`
- Grid backgrounds 4K theo category
- "Use own photo" → Image Picker
- Preview background + edge light combination

#### [NEW] `ui/background/BackgroundViewModel.kt`
#### [NEW] `ui/background/adapter/BackgroundAdapter.kt`
#### [NEW] `res/layout/fragment_background.xml`
#### [NEW] `res/layout/item_background.xml`

---

### Animation Direction Screen

#### [NEW] `ui/animation/AnimationDirectionFragment.kt`
- 6+ animation direction options với preview animation
- Chọn hướng → apply ngay

#### [NEW] `ui/animation/AnimationDirectionViewModel.kt`
#### [NEW] `res/layout/fragment_animation_direction.xml`

---

## Phase 5: Service Layer (Background Overlay & Caller ID)

### Foreground Service — Edge Lighting Overlay

#### [NEW] `service/EdgeLightingService.kt`
- `Foreground Service` với `SYSTEM_ALERT_WINDOW` overlay
- Add `EdgeLightingView` as `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`
- Nhận events từ DataStore (config changes) → update view real-time
- Foreground Notification channel
- Start/Stop via ViewModel toggle

#### [NEW] `service/ServiceHelper.kt`
- Helper start/stop service
- Check overlay permission
- Navigation intent to Settings nếu chưa có quyền

### Caller ID Receiver

#### [NEW] `receiver/CallerIdReceiver.kt`
- `BroadcastReceiver` lắng nghe `PHONE_STATE`
- Khi incoming call → activate edge light effect
- Khi call ends → deactivate (nếu service trước đó tắt)

#### [NEW] `receiver/BootReceiver.kt`
- Khôi phục service sau khi reboot (nếu user đã bật overlay)

---

## Cấu trúc Package hoàn chỉnh

```
com.example.superlighting/
├── SuperLightingApp.kt
├── MainActivity.kt
├── base/
│   ├── BaseActivity.kt
│   ├── BaseFragment.kt
│   ├── BaseViewModel.kt
│   └── BaseBottomSheet.kt
├── di/
│   ├── AppModule.kt
│   ├── DatabaseModule.kt
│   └── RepositoryModule.kt
├── engine/
│   ├── EdgeLightingView.kt
│   ├── EdgeLightingConfig.kt
│   ├── NotchType.kt
│   ├── AnimDirection.kt
│   ├── ShapeType.kt
│   └── shapes/
│       ├── ShapePathProvider.kt
│       ├── HeartShapePath.kt
│       ├── StarShapePath.kt
│       ├── DiamondShapePath.kt
│       └── ...
├── domain/
│   ├── model/
│   │   ├── EdgePreset.kt
│   │   ├── EdgeShape.kt
│   │   └── BackgroundPreset.kt
│   └── repository/
│       └── EdgeConfigRepository.kt
├── data/
│   ├── preferences/
│   │   └── EdgePreferencesManager.kt
│   ├── local/
│   │   └── EdgePresetData.kt
│   ├── repository/
│   │   └── EdgeConfigRepositoryImpl.kt
│   └── room/
│       ├── EdgeDatabase.kt
│       ├── dao/
│       │   └── CustomPresetDao.kt
│       └── entity/
│           └── CustomPresetEntity.kt
├── ui/
│   ├── splash/
│   │   └── SplashFragment.kt
│   ├── home/
│   │   ├── HomeFragment.kt
│   │   ├── HomeViewModel.kt
│   │   └── adapter/
│   │       └── FeatureAdapter.kt
│   ├── edgecolor/
│   │   ├── EdgeColorFragment.kt
│   │   ├── EdgeColorViewModel.kt
│   │   └── adapter/
│   │       └── ColorPresetAdapter.kt
│   ├── edgeshape/
│   │   ├── EdgeShapeFragment.kt
│   │   ├── EdgeShapeViewModel.kt
│   │   └── adapter/
│   │       └── ShapeAdapter.kt
│   ├── settings/
│   │   ├── SettingsFragment.kt
│   │   └── SettingsViewModel.kt
│   ├── notch/
│   │   ├── NotchSettingsFragment.kt
│   │   └── NotchSettingsViewModel.kt
│   ├── background/
│   │   ├── BackgroundFragment.kt
│   │   ├── BackgroundViewModel.kt
│   │   └── adapter/
│   │       └── BackgroundAdapter.kt
│   └── animation/
│       ├── AnimationDirectionFragment.kt
│       └── AnimationDirectionViewModel.kt
├── service/
│   ├── EdgeLightingService.kt
│   └── ServiceHelper.kt
├── receiver/
│   ├── CallerIdReceiver.kt
│   └── BootReceiver.kt
└── util/
    ├── ViewExt.kt
    ├── FlowExt.kt
    ├── ContextExt.kt
    └── Constants.kt
```

---

## Open Questions

> [!IMPORTANT]
> 1. **Package name chính thức?** Hiện tại là `com.example.superlighting` — bạn muốn dùng package name gì cho production?

> [!IMPORTANT]
> 2. **Backgrounds 4K:** Nguồn ảnh nền sẽ lấy từ đâu? Có sẵn API/server hay dùng ảnh local bundled trong app? Nếu local thì cần bao nhiêu ảnh cho phiên bản đầu?

> [!IMPORTANT]
> 3. **Premium/Free:** Có phân chia tính năng Free vs Premium (in-app purchase) không? Ví dụ: 48 presets thì bao nhiêu miễn phí?

> [!NOTE]
> 4. **Hình dạng viền (Shapes):** Các shape phức tạp như Emoji, Heart, Sun... sẽ được render dưới dạng border path quanh viền màn hình. Bạn muốn "shape" ảnh hưởng đến:
>    - **(A)** Hình dạng đường viền chạy quanh màn hình (VD: viền hình trái tim, ngôi sao bao quanh màn hình)?
>    - **(B)** Các icon/sticker nhỏ di chuyển dọc theo viền màn hình (particle effects)?
>    - **(C)** Cả hai?

> [!NOTE]
> 5. **Live Wallpaper:** Bạn có muốn Edge Light hoạt động dưới dạng **Live Wallpaper** (cài đặt trực tiếp làm hình nền động) ngoài việc chạy dưới dạng overlay service không?

---

## Verification Plan

### Automated Tests
- Build project thành công: `./gradlew assembleDebug`
- Unit test cho `EdgeLightingConfig`, `EdgePreferencesManager`
- Verify Navigation graph không có broken actions

### Manual Verification
- Chạy app → Splash → Home hiển thị đầy đủ features
- Chọn color preset → preview edge light animation đúng gradient
- Chọn shape → viền thay đổi hình dạng
- Bật Overlay → service chạy foreground, hiệu ứng phủ trên apps khác
- Thay đổi border width, animation speed → phản ánh đúng
- Notch settings → viền tránh/bao quanh notch chính xác
- Caller ID → edge light sáng khi có cuộc gọi đến
- Reboot device → service tự khôi phục (nếu đã bật)

---

## Thứ tự triển khai đề xuất

| Giai đoạn | Nội dung | Ưu tiên |
|-----------|----------|---------|
| **Phase 1** | Build config, Base classes, Hilt DI, Navigation, App class | 🔴 Cao nhất |
| **Phase 2** | Edge Lighting Core Engine (Custom View + Animation) | 🔴 Cao nhất |
| **Phase 3** | Domain/Data layer (Presets, Preferences, Repository) | 🟠 Cao |
| **Phase 4** | UI Screens (Home, EdgeColor, EdgeShape, Settings...) | 🟠 Cao |
| **Phase 5** | Overlay Service, Caller ID, Boot Receiver | 🟡 Trung bình |
| **Polish** | Live Wallpaper, 4K Backgrounds, Magic Border effects | 🟢 Sau cùng |
