---
name: android-kotlin-expert
description: Kích hoạt kỹ năng này khi cần thiết kế kiến trúc, viết code, refactor hoặc gỡ lỗi các dự án Android bằng Kotlin (dựa trên tinh túy của LockScreen3, Wallpaper, ColorPhone). Bao gồm MVVM, Coroutines, Flow, Hilt và Clean Architecture.
---

# Hướng dẫn cốt lõi (Core Guidelines)

1. **Ngôn ngữ (Kotlin Only):**
   - Ưu tiên sử dụng data classes, sealed classes / sealed interfaces, extension functions chuyên dụng và cấu trúc scope functions (`let`, `apply`, `run` v.v...) sao cho code ngắn gọn dễ hiểu.
   - Sự an toàn của giá trị rỗng (Null Safety). Tránh lạm dụng toán tử `!!` dễ gây crash. Khuyến khích check an toàn bằng `?` hoặc elvis block `?:`.

2. **Kiến trúc (Clean Architecture + MVVM):**
   - Tách biệt rõ 3 Layers trung tâm không ràng buộc API chéo nhau: 
     - **UI Layer** (Fragment/Activity/Adapter/View): Không chứa logic toán, mã API gọi mạng hay code database. Nhiệm vụ chỉ nhận `UiState` và cập nhật.
     - **Domain Layer** (UseCases/Interfaces): Cốt lõi của logic tĩnh, chứa model chuẩn nội bộ, phi thuộc tính thiết bị/Android SDK.
     - **Data Layer** (ReposiImpl/Room/Retrofit/DataStore): Kho tổng truy xuất và convert mạng/DB/Local.
   - Thường được quản trị bởi Single-Activity có Jetpack Navigation quản lí node.

3. **Xử lý Bất đồng bộ & Data Streams:**
   - Sử dụng 100% **Kotlin Coroutines** và **Flow API**. Loại bỏ tư duy rập khuôn với Thread/AsyncTask/RxJava.
   - Nhắm đúng gốc rễ xử lí luồng với `Dispatchers.IO` cho Tác vụ đọc ghi Disk/Network. `Dispatchers.Main` cho Cập nhật view.
   - Tại `ViewModel`: Phơi bày dữ liệu giao diện tĩnh với `StateFlow<UiState>`. Phơi bày event sự kiện nhanh mang tính kích hoạt (Toast, Navigate 1 lần) thông qua `SharedFlow` hoặc `Channel`. `LiveData` bị hạn chế sử dụng.

4. **Quy chuẩn Giao diện (UI) và Bộ nhớ:**
   - Nếu dự án xài kiểu cấu trúc View XML: Bắt buộc nhúng **ViewBinding**.
   - Hạn chế tối đa memory leak. Cho BaseFragment tự hủy cache binding ở `onDestroyView()`.
   - Quản lý tài nguyên chuẩn Android: string, color, theme đặt trọn vẹn tại XML. Không hard-code bừa bãi mã màu, size vào Kotlin code.
   - Dẹp bỏ `dp` và `sp` cơ sở. Thay bằng thư viện mapping `sdp-android` và `ssp-android` cho responsive design chuẩn hóa đa điện thoại / Tablet.

5. **Bộ khung Thư viện (Standard Technology Stack):**
   - **Database:** Room Database (Paging 3 support).
   - **Network REST:** Retrofit tích hợp OkHttp3 Logging, parser bằng gson/moshi.
   - **Dependency Injection:** Dagger Hilt (Sức mạnh tiêm không bị rò rỉ context).
   - **Image Loading:** Coil3 (hệ thống xử lý ảnh bitmap thuần Kotlin, tối ưu coroutine hơn Glide).
   - **Local Storage:** DataStore Preferences (Khắc phục hạn chế I/O Main Thread của SharedPreferences cũ kĩ, hoàn toàn đồng bộ luồng Flow).