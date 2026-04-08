---
description: Hướng dẫn chi tiết setup và tổ chức kiến trúc chuẩn cho dự án Android mới (MVVM + Clean Architecture + Hilt) (Clean Base)
---

# Workflow: Setup Dự Án Android Chuẩn (MVVM + Clean Architecture)

Dựa trên quá trình phân tích các dự án `LockScreen3`, `Wallpaper`, và `ColorPhone1000`, dưới đây là workflow chi tiết để khởi tạo và xây dựng kiến trúc cho các dự án tương tự trong tương lai. Kiến trúc này chú trọng vào **Khả năng mở rộng, Tính ổn định, Tái sử dụng components và Tách biệt các tầng (Layers)**.

*(Lưu ý: Template này tạm thời loại bỏ các thành phần liên quan đến Quảng cáo (Ads) và Billing theo yêu cầu để tập trung vào Core Architecture).*

## Bước 1: Khởi tạo Project & Cài đặt Dependencies

1. **Tạo Project:** Chọn template `Empty Views Activity` với ngôn ngữ `Kotlin`. API tối thiểu khuyến nghị: 23+. Target SDK: Mới nhất (hiện là 36).
2. **Cấu hình `build.gradle` (Project level):**
   - Thêm classpath cho `Navigation Safe Args`.
   - Cấu hình các plugin cơ bản: `Hilt`, `KSP`, `Firebase Crashlytics`, `Google Services`.
3. **Cài đặt thư viện (`app/build.gradle`):**
   - **Core & UI:** `AndroidX Core`, `AppCompat`, `Material`, `ConstraintLayout`, `sdp-android`, `ssp-android` (cho kích thước UI tương thích responsive), `Lottie` (hoạt ảnh vector mượt mà).
   - **Architecture Components:** `Lifecycle` (ViewModel, LiveData, Runtime, Process), `Navigation Component` (version Fragment & UI).
   - **Dependency Injection:** `Dagger Hilt` + `KSP` compiler.
   - **Networking & Data:** `Retrofit2` + `Gson`, `OkHttp Logging Interceptor`, `Room Database` (Runtime, KTX, Compiler) + `Paging 3`.
   - **Concurrency:** `Kotlin Coroutines`.
   - **Image Loading:** `Coil` (khuyến nghị thế hệ mới `Coil3` thay vì Glide cho Kotlin, bao gồm module `coil-gif`, `coil-network-okhttp`).
   - **Storage:** `DataStore Preferences` (kế thừa SharedPreferences, an toàn thread và bất đồng bộ).
   - **Firebase:** `Firebase BoM` (Crashlytics, Analytics, Config, Messaging).
   - **Logging & Performance:** `Timber` (Log), `Baseline Profile`, `App Startup`.

## Bước 2: Tổ chức Cấu trúc Thư mục (Packages)

Thiết lập cấu trúc Clean Architecture cơ bản như sau trong `app/src/main/java/com/your_package_name/`:

- `base`: Chứa các class giao diện và logic cốt lõi lặp lại.
  - `BaseActivity`, `BaseFragment`: Tái sử dụng để tích hợp ViewBinding, Safe Navigation, Lifecycle config cơ bản.
  - `BaseViewModel`: Quản lý loading state, error states.
- `data`: Tầng Data (Data sources, DAOs, Network, Preferences).
  - `retrofit`: Chứa Interceptor tự tạo, API Interfaces, Request/Response DTOs.
  - `room`: Chứa Entities (Bảng database), DAOs, Db TypeConverters.
  - `repository`: Implementations của các interface repository định nghĩa ở tầng `domain`.
  - `mapper`: Mapping các data chuyển đổi qua lại giữa DTO/Entity và cấu trúc Domain Model.
  - `preferences`: DataStore preferences key và manager.
- `di`: Cấu trúc config `Hilt` (`AppModule`, `DatabaseModule`, `RetrofitModule`, `RepositoryModule`).
- `domain`: Tầng Business Logic (Tuyệt đối không chứa dependencies của Android SDK).
  - `model`: Data classes (POJO) biểu diễn core business logic độc lập.
  - `repository`: Interfaces yêu cầu từ Data layer phải implement.
  - `usecase` (Hoặc Interactors): Chứa các UseCases đóng gói hành động/logic phức tạp.
- `ui`: Tầng UI/Presentation, chia màn hình theo tính năng (`splash`, `home`, `settings`, vân vân). Trong mỗi gói màn hình:
  - `Fragment` hoặc `Activity`.
  - `ViewModel` nội bộ.
  - `Adapter` hoặc các `BottomSheet` có liên quan.
- `util`: Extensions đa dụng (`StringExt`, `FlowExt`, `ContextExt`, PreventDoubleClick) và các hằng số.
- `service`: Chứa các Background Service (`DownloadService`, `SetWallpaperService`...).
- `provider`: Hệ thống Cursor/Content Providers (để lấy dữ liệu MediaProvider, Contacts).

## Bước 3: Triển khai Base Classes Dùng Chung

**1. ViewBinding trong BaseFragment:**
Sử dụng typealias `Inflate<T>` kết hợp với generics để tự động inflate layout mà không cần boilerplate code quá nhiều thao tác. Khai báo biến delegate `binding` đặc biệt luôn tự động clear references thành `null` trong `onDestroyView` để triệt tiêu memory leaks đặc thù của Fragment.

**2. Điều hướng (Safe Navigation):**
Trong `BaseFragment`, viết sẵn và đóng gói hàm `safeNav(actionId, bundle)` nằm gọn trong block `try-catch`, kiểm tra thêm `currentDestination` so sánh với `destinationId` thực tế trước khi trigger tránh tình trạng crash app `IllegalArgumentException` khi spam click hoặc vòng đời fragment đã thay đổi.

**3. State Management bằng ViewModel & Flow:**
Giới hạn hoặc thay thế dần `LiveData` bằng sức mạnh của **Kotlin Flow**.
Chia trạng thái:
Quy chuẩn UI state thành `sealed class UiState` (thường chứa `Loading`, `Success(data: T)`, `Error(msg)`). 
Fragment thực hiện subscribe flow thông qua `viewLifecycleOwner.lifecycleScope.launch` cùng `repeatOnLifecycle(Lifecycle.State.STARTED)` để tránh lãng phí RAM khi app chạy nền.

**4. Utility chống Double Click / Spam:**
Tạo Kotlin Extension Function riêng cho class `View`: `View.setOnSingleClickListener()`. Logic đo khoảng thời gian (currentTimeMillis - lastClickTime) phải lớn hơn `> 500ms`, block hoàn toàn các lượt chạm vô tình liên tiếp gây lỗi flow ứng dụng.

## Bước 4: Tích hợp Dependency Injection (Hilt)

1. Cập nhật `Application` class, kế thừa `Application()` và thêm `@HiltAndroidApp`.
2. Khởi tạo `Timber` (cùng điều kiện `if (BuildConfig.DEBUG)`) và các công cụ khác như `FirebaseApp` theo mô hình Singleton hoặc Jetpack `App Startup`.
3. Phân mảng các module (`@Module @InstallIn(SingletonComponent::class)`):
   - **Lớp Data:** Database instance, Retrofit REST client, Preferences object.
   - **Lớp Interface bind:** Interface Repository map sang Implementation repository dùng thông qua annotation `@Binds` để tránh tạo instance mới sai cách.

## Bước 5: Fetch Remote Config & Tính năng Tracking

- Tách cục bộ logic Firebase config/fetch sang 1 helper mang nhiệm vụ `RemoteConfigHelper` (như 1 singleton object hoặc dùng Hilt inject) lấy config sớm ở `SplashFragment`.
- Logging: Cắm sẵn Firebase Analytics (`Event.SCREEN_VIEW`) trong hàm `onResume()` của `BaseFragment` bằng tham chiếu `this::class.java.simpleName` → Mỗi project mới luôn tự động ghi nhận lượng truy cập các màn hình không tốn công log tay.

## Bước 6: Trình tự khởi chạy chuẩn (Splash & App Startup)

`SplashFragment` / `SplashActivity` là chìa khóa điều hòa dữ liệu lúc khởi tạo:
1. Load đồ hoạ `Lottie Animation` và logo app.
2. Gọi các hàm init ViewModel cho `FirebaseRemoteConfig`, Config Locale (ngôn ngữ).
3. Đợi các config quan trọng hoàn thành (có thể set maximum `withTimeoutOrNull(3000L)` cho thao tác đợi). Preload thêm các file/media nếu app là dạng cung cấp content offline.
4. Điều hướng vào `MainActivity` chứa `HomeFragment` hoặc màn hình chọn ngôn ngữ `Onboarding` mượt mà.
*Đặc biệt: Tuyệt đối không dừng luồng chính với cơ chế `Thread.sleep()`. Dùng Coroutines `delay(...)` để delay có mục đích thiết kế.*

---
// turbo
*Bộ setup này đóng vai trò như bản blueprint tuyệt đối ưu tiên Clean Code, giúp bạn bắt tay mở rộng ứng dụng nhiều module và màn hình mà không lo rối rắm kỹ thuật hay memory flow.*
