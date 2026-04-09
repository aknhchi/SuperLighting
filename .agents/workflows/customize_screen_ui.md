---
name: customize-screen-ui
description: Workflow thiết kế và triển khai màn Customize dài theo hướng một màn, ít lớp, code sạch, đúng Clean Architecture + MVVM + Hilt, và tối ưu để người dùng lướt mượt.
---

# Workflow: Màn Customize Dài, Một Màn, Ít Lớp, Lướt Mượt

Workflow này áp dụng cho các màn kiểu `Customize`, `Editor`, `Theme Config`, `Effect Settings` có nhiều section như:
- Border color
- Animation
- Direction
- Border style
- Notch
- Background

Mục tiêu:
- Chỉ dùng **một Fragment** cho toàn màn trong đa số trường hợp
- Không lạm dụng fragment con
- Không nhồi toàn bộ logic vào một file
- Layout ít lớp, dễ đọc, dễ mở rộng
- Scroll mượt, preview phản hồi nhanh

## Bước 1: Chốt kiến trúc tối giản trước khi code

Với màn dài nhưng cùng chung một state và một preview, mặc định dùng:
- `1 Fragment`
- `1 ViewModel`
- `1 RecyclerView` hoặc `1 RecyclerView + 1 preview cố định`

Không tách thành fragment con chỉ để chia section UI.

Chỉ tách fragment con hoặc màn phụ khi section đó là một flow riêng thật sự:
- Chọn ảnh từ gallery
- Chọn background từ danh sách lớn có paging
- Editor riêng cho shape/notch phức tạp
- BottomSheet picker riêng có lifecycle và logic riêng

## Bước 2: Chọn layout gốc ít lớp nhất có thể

Ưu tiên cấu trúc sau:

```text
ConstraintLayout
|- Toolbar / Header
|- Preview container
|- RecyclerView (danh sách section)
```

Không dùng:
- `ScrollView` bọc `RecyclerView`
- `NestedScrollView` bọc một cây layout dài
- nhiều lớp `LinearLayout` lồng nhau khi `ConstraintLayout` xử lý được

Nguyên tắc:
- Toàn màn chỉ có **một vertical scroll container**
- Nếu preview cần phản hồi nhanh và luôn nhìn thấy được, đặt preview **ngoài RecyclerView**
- Nếu preview không cần ghim cố định, có thể để preview là item đầu tiên của RecyclerView

## Bước 3: Cấu trúc package gọn nhưng sạch

Với màn như ảnh, package nên ở mức này:

```text
ui/customize/
  CustomizeFragment.kt
  CustomizeViewModel.kt
  CustomizeUiState.kt
  CustomizeAction.kt
  adapter/
    CustomizeSectionAdapter.kt
  section/
    ColorSectionDelegate.kt
    AnimationSectionDelegate.kt
    DirectionSectionDelegate.kt
    BorderStyleSectionDelegate.kt
    NotchSectionDelegate.kt
    BackgroundSectionDelegate.kt
```

Tối giản hơn nữa nếu màn còn nhỏ:
- Có thể chưa cần thư mục `section/`
- Có thể để logic nhiều view type trong `CustomizeSectionAdapter`

Khi màn đã có từ 5 section khác nhau trở lên, nên tách `delegate` hoặc `binder` theo section để adapter không phình to.

## Bước 4: Quy tắc state để không bị loạn logic

`CustomizeFragment` không giữ state nghiệp vụ.

State chuẩn:
- `CustomizeUiState` giữ toàn bộ dữ liệu hiển thị
- `CustomizeAction` đại diện cho mọi tương tác từ UI

Ví dụ:

```kotlin
data class CustomizeUiState(
    val previewConfig: EdgeLightingConfig,
    val selectedColorPreset: Int,
    val borderWidth: Float,
    val animationSpeed: Long,
    val selectedBorderStyle: String,
    val selectedBackground: String,
    val sections: List<CustomizeSectionUi>
)

sealed interface CustomizeAction {
    data class SelectColorPreset(val index: Int) : CustomizeAction
    data class ChangeBorderWidth(val value: Float) : CustomizeAction
    data class ChangeAnimationSpeed(val value: Long) : CustomizeAction
    data class SelectBorderStyle(val id: String) : CustomizeAction
    data class SelectBackground(val id: String) : CustomizeAction
}
```

Fragment chỉ làm 2 việc:
- collect `uiState`
- gửi `action` lên ViewModel

## Bước 5: Data/Domain giữ tối giản, không over-engineer

Nếu màn này chỉ đang chỉnh `EdgeLightingConfig` đã có sẵn:
- **không cần** tạo repository mới
- **không cần** use case cho từng slider hay từng nút chọn

Dùng luôn `EdgeConfigRepository` hiện có.

Chỉ thêm use case khi có logic tổng hợp riêng như:
- merge config từ nhiều nguồn
- validate input phức tạp
- load background từ gallery/local/cloud
- mapping nhiều model nặng

Nguyên tắc:
- App nhỏ hoặc feature đơn giản: `ViewModel -> Repository`
- Chỉ thêm `UseCase` khi nó thực sự giảm độ rối, không phải để đủ lớp cho đẹp sơ đồ

## Bước 6: Tách section đúng mức, không tách quá tay

Mỗi section nên là một đơn vị UI độc lập.

Section nên chịu trách nhiệm:
- inflate layout của section
- bind dữ liệu của section
- phát callback `onAction(...)`

Section không nên:
- gọi repository
- tự đọc DataStore
- giữ business logic
- update section khác

Nếu chỉ có 3-4 section đơn giản:
- có thể dùng một adapter nhiều `viewType`

Nếu có 5-8 section trở lên, mỗi section khác layout rõ rệt:
- dùng `delegate` hoặc `binder` riêng cho từng section

Mục tiêu của `delegate`:
- adapter ngắn
- sửa section nào chỉ chạm section đó
- thêm section mới mà không phá section cũ

## Bước 7: Tối ưu UX và hiệu năng ngay từ thiết kế

Đây là phần bắt buộc với màn dài.

### 7.1 Preview phản hồi nhanh

- Preview phải đổi gần như ngay khi user chỉnh
- Preview không nên phụ thuộc vào việc `RecyclerView` refresh toàn bộ
- Nếu preview ghim riêng ở trên, fragment update preview trực tiếp từ `uiState.previewConfig`

### 7.2 Không ghi DataStore liên tục theo từng pixel kéo slider

Chiến lược:
- slider kéo: update preview ngay
- save thật: debounce 150-300ms hoặc save khi user thả tay

Điều này giúp:
- UI mượt hơn
- giảm I/O
- tránh giật khi kéo liên tục

### 7.3 RecyclerView phải được tối ưu

Áp dụng:
- `ListAdapter` + `DiffUtil`
- `setHasFixedSize(true)` nếu phù hợp
- `itemAnimator = null` nếu animation change gây giật
- dùng `payload` để update đúng section thay vì refresh cả list

### 7.4 Grid/icon list trong section phải nhẹ

Với các nhóm như `Border Style`, `Background`, `Notch`:
- nếu ít item: có thể dùng layout tĩnh hoặc custom view nhẹ
- nếu nhiều item: dùng child `RecyclerView` grid

Khi dùng child `RecyclerView`:
- tránh nested scrolling dọc nhiều tầng
- item kích thước cố định
- chia sẻ `RecycledViewPool` nếu có nhiều grid cùng kiểu

### 7.5 Chia tầng thông tin hợp lý

Không dồn tất cả option nâng cao ở ngay đầu màn.

Thứ tự khuyến nghị:
1. Preview
2. Border color
3. Animation
4. Direction
5. Border style
6. Notch
7. Background
8. Advanced options nếu có

Các phần ít dùng có thể:
- collapse/expand
- mở bottom sheet phụ

## Bước 8: Quy tắc layout section để code sạch

Mỗi section nên có:
- 1 layout XML riêng
- root gọn, ưu tiên `ConstraintLayout`
- text/title dùng resource
- spacing nhất quán theo `sdp/ssp`

Không nên:
- một file XML quá dài chứa toàn bộ màn
- lạm dụng `layout_weight`
- hard-code màu/size trong Kotlin
- để một section có cây view quá sâu chỉ vì tiện tay

## Bước 9: Khi nào nên giữ một màn, khi nào nên tách màn phụ

Giữ một màn nếu:
- tất cả cùng chỉnh một preview/config
- thao tác ngắn, trực tiếp
- user cần lướt và so sánh nhanh các section

Tách màn phụ hoặc bottom sheet nếu:
- dữ liệu của section dài, có tìm kiếm/paging
- section cần permission riêng
- section có flow riêng biệt và có thể quay lại
- section có editor phức tạp hơn một card chọn thông thường

Ví dụ nên tách:
- chọn ảnh nền từ gallery
- thư viện background online
- editor notch tùy biến

## Bước 10: Checklist trước khi merge

- Chỉ có một vertical scroll container
- Không có fragment con nếu chưa thật sự cần
- Fragment không chứa business logic
- Adapter không gọi repository
- Section nào cũng có file/layout riêng nếu bind đã bắt đầu dài
- Preview update ngay, save config không spam
- Scroll mượt trên máy yếu
- Không refresh toàn bộ list khi user kéo một slider
- Dễ thêm section mới mà không phải sửa 5-6 file lõi

## Anti-pattern cần tránh

- `God Fragment`: mọi listener, mọi save, mọi mapping nằm trong một file
- `God Adapter`: một adapter vài trăm dòng với `when(viewType)` kéo dài
- `Child Fragment` cho từng section chỉ để chia layout
- `ScrollView` chứa một cây layout dài + nhiều view nặng
- save DataStore ở mọi `onProgressChanged()`
- bind lại toàn bộ screen khi chỉ đổi một section

---
// turbo
*Dùng workflow này cho các màn `Customize` dài. Kết hợp với `add_new_feature.md` và `android-kotlin-expert.md`. Ưu tiên một màn, ít lớp, tách section vừa đủ, và giữ một luồng state rõ ràng từ `View -> ViewModel -> Repository`.*
