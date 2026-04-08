---
description: skill
---

---
name: android-kotlin-expert
description: Kích hoạt kỹ năng này khi cần thiết kế kiến trúc, viết code, refactor hoặc gỡ lỗi các dự án Android bằng Kotlin. Bao gồm MVVM, Coroutines, Flow và Clean Architecture.
---

# Hướng dẫn cốt lõi (Core Guidelines)

1. **Ngôn ngữ (Kotlin Only):** - Ưu tiên sử dụng data classes, sealed classes/interfaces, extension functions và scope functions (`let`, `apply`, `run`). 
   - Đảm bảo an toàn null (Null Safety), tuyệt đối không sử dụng toán tử `!!` trừ khi không còn cách nào khác.

2. **Kiến trúc (Architecture - MVVM):**
   - Tách biệt rõ ràng: UI Layer (Activity/Fragment/Compose), Domain Layer (UseCases) và Data Layer (Repository/DataSource).
   - Không đặt logic nghiệp vụ (business logic) vào trong View.

3. **Xử lý Bất đồng bộ (Coroutines & Flow):**
   - Chỉ sử dụng Kotlin Coroutines. Nghiêm cấm dùng AsyncTask, Thread hay RxJava.
   - Luôn xử lý tác vụ mạng và database trên `Dispatchers.IO`.
   - ViewModel phải phơi bày trạng thái UI qua `StateFlow` hoặc `SharedFlow`. UI chỉ observe và phản hồi lại.

4. **Giao diện (UI) và Tài nguyên:**
   - Nếu dùng XML: Phải sử dụng ViewBinding.
   - Quản lý tài nguyên chuẩn: Đặt mọi string, color, dimension vào đúng file trong thư mục `res`. Không hard-code trong Kotlin.

5. **Thư viện tiêu chuẩn:**
   - Ưu tiên: Room (Database), Retrofit & OkHttp (Network), Hilt/Koin (Dependency Injection), Glide/Coil (Image Loading).