---
description: Hướng dẫn tiêu chuẩn để thêm một tính năng (màn hình) mới tuân thủ Clean Architecture + MVVM + Hilt (Base sạch, không chứa Ads)
---

# Workflow: Thêm Tính Năng (Feature) Mới

Khi bạn cần thêm một màn hình hoặc luồng chức năng mới vào ứng dụng, hãy làm theo tuần tự các bước dưới đây để đảm bảo kiến trúc nhất quán, không xảy ra rò rỉ bộ nhớ (memory leak). Tuân thủ Base chuẩn từ các dự án `LockScreen3`, `Wallpaper` và `ColorPhone1000`.

## Bước 1: Khởi tạo Package & Cấu hình Layout

1. Tạo thư mục package riêng cho tính năng trong directory `ui` (Ví dụ: `ui/setting`).
2. Nếu màn hình đó có dạng danh sách (RecyclerView), hãy tạo thêm các thư mục con như `ui/setting/adapter`.
3. Tạo Layout file (VD: `fragment_setting.xml`):
   - Tổ chức View theo hệ tư tưởng phẳng hóa của `ConstraintLayout`.
   - Sử dụng (Utilize) các thẻ `<include>` đối với các giao diện tái sử dụng như `Toolbar`, `View Loading`, hoặc component chung. 
   - Đảm bảo sử dụng kích thước chuẩn từ `sdp` và `ssp` để ứng dụng linh hoạt trên mọi kích cỡ màn hình thay vì `dp` và `sp` thông thường.

## Bước 2: Tạo ViewModel Kèm Dependence Injection

1. Tạo file `SettingViewModel.kt` bên trong package vừa tạo.
2. Kế thừa từ `BaseViewModel` (nếu có sẵn) hoặc `ViewModel` và dùng annotation `@HiltViewModel`.
3. Inject (tiêm) các UseCase hoặc Repository của Tầng Domain vào block `constructor`.
4. Chỉ định nghĩa `StateFlow` hoặc `SharedFlow` kết hợp với `UiState` (Tuyệt đối không dùng LiveData ở đây):
   ```kotlin
   @HiltViewModel
   class SettingViewModel @Inject constructor(
       private val settingRepository: SettingRepository
   ) : ViewModel() {
       
       private val _uiState = MutableStateFlow<UiState<YourModel>>(UiState.Loading)
       val uiState: StateFlow<UiState<YourModel>> = _uiState.asStateFlow()

       // Hàm public để fragment gọi tới fetch/load data
       fun loadData() {
           viewModelScope.launch {
               // ...
           }
       }
   }
   ```

## Bước 3: Tạo Tầng View (Fragment / Activity)

1. Tạo file `SettingFragment.kt` kế thừa từ `BaseFragment<FragmentSettingBinding>`.
2. Khai báo delegate binding ngắn gọn của Base (không tự gọi inflate dài dòng).
3. Sử dụng Lazy delegate để Inject ViewModel:
   ```kotlin
   private val viewModel: SettingViewModel by viewModels()
   ```
4. Cài đặt các hàm cấu hình qua việc Override thư viện của Base:
   - `initView()`: Áp dụng Kotlin Clicks với extension tránh Spam-click (`setOnSingleClickListener()`). Khởi tạo Adapter.
   - `observeData()` / `onSubscribeObserver()`: Thu thập state thay đổi của ViewModel bằng flow an toàn vòng đời `viewLifecycleOwner.lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { ... } }`.
   - Tránh việc update giao diện sai luồng. Logging Firebase tự động qua `onResume()`, hạn chế tracking riêng lẻ từng class.

## Bước 4: Cập nhật Navigation Component

1. Mở file cấu hình điều hướng chính (Ví dụ `res/navigation/nav_graph.xml`).
2. Thêm thẻ node `<fragment ... >` cho `SettingFragment`.
3. Tạo ra các `<action>` liên kết. Safe Args plugin sẽ sinh file code `SettingFragmentDirections` cho bạn.
4. Điều hướng: Gọi `safeNav(SettingFragmentDirections.action...())` từ các fragment khác (hàm tùy biến đã cấy sẵn trong BaseFragment) thay vì dùng lệnh `findNavController().navigate()` cơ bản. Điều này có try-catch an toàn giúp tránh mọi lỗi crash do ấn nhanh nhiều lần (spam phím).

## Bước 5: Phát triển logic Data/Domain (Rất quan trọng)

Luôn giữ nguyên tắc độc lập các Layer. Nếu màn hình phụ thuộc API/Room DB:
- Đặt các Data Transfer Object (DTO) hoặc Room Entity bên trong `data`. 
- Đặt Interface định nghĩa logic ở `domain/repository`.
- Tham chiếu Interface đó từ logic implement ở `data/repository`.
- **Tuyệt đối không quên:** Mở `di/RepositoryModule.kt` (hoặc module tương đương) và thêm hàm `@Binds` để Map interface với class Implementation, giúp cấu trúc `Hilt` hiểu cách phân bổ Object tiêm. Quên bước này App sẽ Crash lỗi "Cannot be injected" khi khởi tạo ViewModel.

---
// turbo
*Sử dụng lệnh `/add_new_feature` để tham khảo khi lên khung tính năng tính năng. File này phản ánh tư duy tách biệt Layer rành mạch theo hướng Clean Code được chuẩn hóa từ hệ sinh thái.*
