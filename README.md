# Cinema Spatial Map

Ứng dụng Android Native minh họa sơ đồ phòng chiếu tương tác cho bài thi giữa kỳ môn Phát triển phần mềm cho thiết bị di động. Toàn bộ 182 ghế được vẽ trên một `Custom View/Canvas`; không tạo View riêng cho từng ghế.

## Chức năng

- 182 đối tượng: 75 ghế Standard, 75 ghế VIP và 32 ghế đôi.
- Trạng thái trống, đang chọn, đã đặt và bị khóa được thể hiện bằng màu, viền và ký hiệu.
- Pan một ngón tay có giới hạn biên.
- Pinch-to-zoom liên tục quanh tâm hai ngón tay, có giới hạn tỷ lệ.
- Hit-testing chính xác sau pan/zoom và có dung sai gần biên ghế.
- Bộ lọc theo loại ghế hoặc trạng thái; đối tượng không phù hợp được làm mờ.
- Legend có thể mở/đóng và chỉ chiếm một phần nhỏ vùng bản đồ.
- Reset View có animation và không xóa bộ lọc hoặc danh sách lựa chọn.
- Expandable Bottom Sheet hiển thị ghế đã chọn, tổng tiền, định vị ghế và xóa lựa chọn.
- Lựa chọn và bộ lọc được giữ khi xoay màn hình bằng `SavedStateHandle`.
- Ở chế độ ngang, rail công cụ nằm bên trái và Canvas mở ở toàn cảnh để luôn thấy
  tương quan màn chiếu–ghế. Chạm ghế lần đầu để focus/zoom, chạm lần nữa để chọn;
  danh sách ghế mở thành side panel bên phải khi cần.
- Light và dark mode theo cài đặt hệ thống; màu Canvas dùng resource riêng cho từng theme.

## Yêu cầu môi trường Windows

- Windows 10/11.
- Android Studio có JBR 17 trở lên.
- Android SDK Platform 37 và Build Tools 36.0.0.
- Không cần WSL.

## Cách chạy

1. Mở thư mục dự án bằng Android Studio.
2. Chờ Gradle Sync hoàn tất.
3. Chọn emulator hoặc thiết bị Android API 26 trở lên.
4. Chạy cấu hình `app`.

Hoặc dùng PowerShell tại thư mục dự án:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\Users\<username>\AppData\Local\Android\Sdk'
.\gradlew.bat testDebugUnitTest assembleDebug
```

APK debug được tạo tại `app/build/outputs/apk/debug/app-debug.apk`.

## Kiến trúc mã nguồn

```text
app/src/main/java/com/example/cinemamap/
├── MainActivity.kt                 Điều phối UI, bộ lọc và Bottom Sheet
├── model/
│   ├── CinemaModels.kt             Model, trạng thái, loại ghế và bộ lọc
│   ├── CinemaLayoutGenerator.kt    Sinh mock data và hình học 182 ghế
│   └── CoordinateMath.kt           Phép đổi tọa độ và focal zoom thuần
└── ui/
    ├── CinemaViewModel.kt          Nguồn trạng thái thống nhất
    └── CinemaMapView.kt            Vẽ Canvas và xử lý gesture/hit-testing
```

`CinemaViewModel` là nguồn dữ liệu thống nhất cho lựa chọn và bộ lọc. `CinemaMapView` chỉ nhận state để vẽ và phát sự kiện ghế được chạm. Bottom Sheet đọc cùng state, vì vậy thao tác từ Canvas và Bottom Sheet được đồng bộ hai chiều.

## Tổ chức dữ liệu

Mỗi `Seat` có:

- ID, hàng, số ghế và khu vực.
- Loại `STANDARD`, `VIP` hoặc `COUPLE`.
- Trạng thái gốc `AVAILABLE`, `BOOKED` hoặc `LOCKED`.
- `WorldRect` mô tả hình học trong hệ tọa độ bản đồ.

Trạng thái đang chọn không ghi đè trạng thái gốc mà được quản lý bằng `Set<String> selectedIds`. Nhờ đó, bỏ chọn luôn trả ghế về đúng trạng thái ban đầu và không tạo phần tử trùng.

## Chuyển đổi tọa độ

```text
screen = world × scale + offset
world  = (screen - offset) / scale
```

Khi zoom quanh focal point:

```text
worldAtFocus = (focus - oldOffset) / oldScale
newScale     = clamp(oldScale × scaleFactor, minScale, maxScale)
newOffset    = focus - worldAtFocus × newScale
```

Công thức giữ nguyên điểm world nằm dưới tâm hai ngón tay trước và sau khi zoom.

## Hit-testing

Điểm chạm được đổi từ screen coordinates về world coordinates trước khi so sánh với `WorldRect` của ghế. Dung sai chạm được quy đổi theo tỷ lệ:

```text
worldTolerance = touchTolerancePx / scale
```

Vì sơ đồ chỉ có 182 đối tượng, duyệt tuyến tính từ cuối danh sách vẫn phản hồi nhanh và tránh độ phức tạp không cần thiết của spatial index.

## Quản lý trạng thái

- `StateFlow<CinemaUiState>` cung cấp state cho Activity.
- `SavedStateHandle` giữ `selectedIds` và `SeatFilter` qua configuration change/process recreation.
- Transform của Canvas là view state cục bộ và được tính lại theo viewport khi xoay màn hình.
- Reset View chỉ thay đổi transform, không xóa lựa chọn hoặc bộ lọc.
- Ghế không phù hợp bộ lọc được làm mờ; lựa chọn vẫn tồn tại và Bottom Sheet cho biết số ghế phù hợp.

## Tối ưu hiệu năng

- Tái sử dụng `Paint`, `RectF` và `ValueAnimator`.
- Không tạo model ghế trong `onDraw()`.
- Chỉ gọi `invalidate()` khi transform hoặc state hiển thị thay đổi.
- Lưu hình học world của từng ghế thay vì tính lại mỗi frame.
- Giới hạn pan/zoom để tránh transform không hợp lệ.

## Kiểm thử

Chạy:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

Quality gate kiểm tra:

- `worldToScreen()` và `screenToWorld()` là hai phép nghịch đảo.
- World coordinate dưới focal point không đổi sau zoom.
- Mock data có đúng 182 ID duy nhất.
- Có đủ các loại ghế và trạng thái gốc.
- Hình học ghế nằm trong giới hạn world.
- Lựa chọn và bộ lọc khôi phục từ `SavedStateHandle`.
- UI behavior bằng Espresso/Robolectric.
- Screenshot regression dọc và ngang bằng Roborazzi.
- Chế độ ngang mở ở toàn cảnh không cần pan; focus ghế tăng kích thước ghế lên ít
  nhất 32dp rồi mới bật lựa chọn chính xác.
- Android lint, JaCoCo coverage và APK assembly.

Xem chiến lược và các lệnh chi tiết tại `docs/testing.md`. Skill kiểm chứng riêng của dự án nằm tại `.agents/skills/android-midterm-quality`.

Checklist kiểm thử thủ công:

- [ ] Pan theo mọi hướng và không kéo sơ đồ hoàn toàn ra khỏi viewport.
- [ ] Zoom tại giữa và bốn góc màn hình.
- [ ] Chọn đúng ghế sau nhiều lần pan/zoom.
- [ ] Chạm ghế đã đặt/khóa không làm thay đổi lựa chọn.
- [ ] Bộ lọc không xóa lựa chọn và có thể trở về “Tất cả”.
- [ ] Reset View không xóa bộ lọc hoặc lựa chọn.
- [ ] Xóa ghế từ Bottom Sheet cập nhật Canvas ngay.
- [ ] Chạm mục trong Bottom Sheet định vị đúng ghế.
- [ ] Xoay dọc/ngang không làm mất lựa chọn hoặc bộ lọc.
- [ ] Kiểm tra text scale lớn và màn hình kích thước nhỏ.

## Video minh họa

Cập nhật đường dẫn video 1–5 phút trước khi nộp. Video cần thể hiện: pan, pinch-to-zoom, chọn/bỏ chọn, bộ lọc, Bottom Sheet, đồng bộ hai chiều, Reset View và giữ trạng thái khi xoay màn hình.

## Nhật ký sử dụng AI Agent

| Công cụ | Nhiệm vụ | Kết quả được sử dụng | Kiểm tra và điều chỉnh |
|---|---|---|---|
| OpenAI Codex | Phân tích đề và thang điểm | Chọn sơ đồ rạp phim, 182 đối tượng và thứ tự triển khai theo rủi ro | Đối chiếu lại toàn bộ checklist và chọn 182 để thỏa cả yêu cầu 50–250 lẫn rubric 150–250 |
| OpenAI Codex | Đề xuất kiến trúc | Custom View/Canvas, ViewModel/StateFlow, world coordinates và Bottom Sheet | Tách model, state và renderer thành các package riêng |
| OpenAI Codex | Sinh và chỉnh sửa mã nguồn | Canvas, gesture, hit-testing, filter, Bottom Sheet và state restoration | Build bằng Android SDK trên Windows; sửa compileSdk và dependency theo kết quả build |
| OpenAI Codex | Viết kiểm thử | Kiểm thử phép đổi tọa độ, focal zoom và mock data | Chạy `testDebugUnitTest`; tất cả kiểm thử phải pass trước khi nộp |

### Hạn chế của kết quả AI và cách xử lý

- Mã sinh tự động có thể đúng về biên dịch nhưng chưa phản ánh đầy đủ cảm giác gesture trên mọi thiết bị. Cần kiểm thử trên emulator và ít nhất một thiết bị thật nếu có.
- Màu sắc và kích thước vùng chạm cần được kiểm tra trực quan ở chế độ sáng/tối và các mật độ màn hình khác nhau.
- Sinh viên chịu trách nhiệm hiểu công thức transform, luồng trạng thái và từng phần mã được nộp.

## Kế hoạch commit đề xuất

Không dồn toàn bộ bài vào một commit. Tạo các commit theo tiến độ thực tế, ví dụ:

1. `Initialize Android project and cinema data model`
2. `Render 182-seat cinema layout on custom canvas`
3. `Implement bounded pan zoom and transformed hit testing`
4. `Add filters legend and animated reset view`
5. `Synchronize selection with expandable bottom sheet`
6. `Preserve state and add coordinate tests`
7. `Complete documentation and submission assets`
