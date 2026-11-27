# Review độc lập: giao diện chọn ghế rạp phim (Cinema Spatial Map)

Ngày review: 27/11/2026 · Commit được review: `2e81de2` (nhánh `master`) · Người review: Claude (chỉ đánh giá, không sửa code)

## Đầu vào còn thiếu

- **DESIGN.md**: không có trong thư mục dự án.
- **Ảnh đích**: trong yêu cầu, đường dẫn ảnh vẫn là "[ĐƯỜNG DẪN ẢNH]". Thư mục có 4 ảnh trong `.codex-attachments/` (một ảnh giống app CGV) và 15 ảnh trong `tmp/screens/`. Mình không biết ảnh nào là ảnh đích nên chưa so sánh.
- Vì vậy những mục cần đối chiếu với ảnh đích hoặc mục "Phong cách" chỉ được đánh giá theo đúng chữ trong checklist, không đoán thêm.

## Đã chạy và chỉ đọc code

**Đã chạy:**
- `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1`: 6 bước PASS (unit + Robolectric, Roborazzi screenshot, lint, JaCoCo, debug APK, `git diff --check`).
- `.\gradlew.bat :app:testDebugUnitTest --rerun`: 28/28 pass.
- Cài APK lên emulator Pixel 7 (1080×2400, 420dpi) và thử các thao tác sau:
  - Màn ngang ở toàn cảnh: chạm để phóng, chạm lần nữa để chọn.
  - Lọc bằng chip; mở/đóng side panel.
  - Xóa ghế trong sheet: Canvas cập nhật ngay.
  - Xoay dọc↔ngang: vẫn giữ lựa chọn và bộ lọc.
  - Bottom Sheet ở mức nửa màn hình và mở hết.
  - Kéo bản đồ tới mép: bị chặn đúng.
  - Toàn cảnh: vẫn giữ bộ lọc và ghế đã chọn.

**Chỉ đọc code:**
- Pinch-zoom: `adb input` không giả lập được thao tác 2 ngón; chỉ có unit test cho công thức focal zoom.
- TalkBack.
- Toast khi chạm ghế đã đặt hoặc bị khóa.
- Safe area khi xoay ngược 270°.
- Độ tương phản (chưa đo bằng công cụ).

Bước `-Connected` của verify không chạy. Emulator có kết nối, nhưng repo không có mã nguồn `androidTest`, nên chạy bước này cũng không kiểm thêm được gì.

Ảnh bằng chứng nằm trong `tmp/review/` (thư mục này đã được gitignore).

## Bảng vấn đề

| Mức | Vấn đề | File:dòng | Bằng chứng | Đề xuất |
|---|---|---|---|---|
| Nghiêm trọng | Chạm vào trong một ghế lại chọn ghế bên cạnh | `app/src/main/java/com/example/cinemamap/ui/CinemaMapView.kt:470-474` | Chạy thử ở màn dọc: chạm trong A2 sát mép phải thì A3 được chọn, sát mép dưới thì B2 được chọn (`tmp/review/port2_crop.png`). Dung sai 10dp (≈26px) lớn hơn khe giữa ghế (≈15px), và vòng duyệt `asReversed()` lấy ghế khớp đầu tiên | Chọn ghế gần nhất; giới hạn dung sai không quá nửa khe |
| Nghiêm trọng | Không lọc được nhiều loại ghế cùng lúc kèm "Chỉ ghế trống" | `model/CinemaModels.kt:39-47`, `res/layout-land/activity_main.xml:104` | Đọc code: `SeatFilter` chỉ là một enum, ChipGroup đặt `singleSelection=true` | Đổi state thành `Set<SeatType>` + cờ `availableOnly`, lưu vào `SavedStateHandle` |
| Nghiêm trọng | Chạm nhanh 2 ghế gần nhau thì mất cả hai lần chạm | `CinemaMapView.kt:162` | Chạy thử: chạm A2 rồi A3 thật nhanh thì không ghế nào được chọn, chạm từng ghế thì bình thường (`tmp/review/land5_crop.png`). Nguyên nhân suy ra từ code: `onSingleTapConfirmed` bị nuốt vì bị nhận là double-tap | Dùng `onSingleTapUp` hoặc tắt nhận double-tap |
| Nên sửa | Bộ lọc chưa có thông báo khi không có kết quả (đề thi yêu cầu) | `MainActivity.kt`, `res/values/strings.xml` | Đọc code: không có chuỗi hay nhánh xử lý nào | Hiện thông báo khi số ghế khớp bằng 0 |
| Nên sửa | Drawer ngang không nổi: dính sát mép phải/trên/dưới, chỉ bo góc trái | `res/layout-land/activity_main.xml:208-214` | `tmp/review/land1.png`; uiautomator: panel [2274,74]–[2400,1017] | Margin 12dp, bo 4 góc, cộng thêm system/cutout inset |
| Nên sửa | Tay nắm drawer chỉ hiện con số ("3") chứ không phải "3 ghế" | `MainActivity.kt:394-400` | Chạy thử | Dùng plurals `%d ghế` |
| Nên sửa | Mã ghế luôn được vẽ, kể cả ở toàn cảnh | `CinemaMapView.kt:350-361` | `tmp/review/land1.png`: chữ quá nhỏ, không đọc được | Chỉ vẽ khi ghế rộng ≥ khoảng 24dp trên màn hình |
| Nên sửa | Ở màn dọc, chạm ở toàn cảnh không phóng trước mà chọn luôn | `CinemaMapView.kt:211-213` | Đọc code: điều kiện chỉ áp dụng cho landscape | Áp dụng cho cả hai hướng |
| Nên sửa | Màn ngang: nút chú giải khi thu gọn bị side panel che | `res/layout-land/activity_main.xml:152-158` | uiautomator: nút [2263–2389, 603–729] nằm dưới panel [2274+]. Chạm mò vẫn mở được nhưng không nhìn thấy | marginEnd ≥ 52dp, hoặc đặt chú giải trong vùng không bị panel che |
| Nên sửa | Bottom Sheet mở hết đè lên thanh trạng thái; ở mức nửa màn hình thì khuất Tạm tính và nút Tiếp tục | `res/layout/activity_main.xml:147-159` | `tmp/review/port5.png` | Xử lý top inset; footer cố định hoặc dùng `fitToContents` |
| Nên sửa | Từng ghế chưa có virtual view cho TalkBack | `CinemaMapView.kt:175-181` | Đọc code: chỉ đổi contentDescription của cả view sau khi chạm | `ExploreByTouchHelper` |
| Nên sửa | Màn ngang dùng side panel chứ không phải Bottom Sheet như đề yêu cầu | `res/layout-land/activity_main.xml:208` | Đọc code và chạy thử | Dùng sheet, hoặc giải thích rõ lý do trong README |
| Nên sửa | README: link video còn trống; vẫn mô tả "rail công cụ bên trái" dù không còn; nhật ký AI chỉ ghi Codex, không có ngày hay prompt; mục "Kế hoạch commit đề xuất" không khớp lịch sử thật | `README.md:17-19, 153-182` | Đọc tài liệu | Cập nhật trước khi nộp |
| Nên sửa | Commit đầu `646d50f` đã chứa gần hết tính năng (1.542 dòng trong `app/src/main`) cùng ~80k dòng `.agents/`; cả 10 commit nằm trong một ngày; repo chưa có remote | git log | `git log --shortstat` | Cân nhắc trước khi nộp; thêm remote |
| Nhỏ | "Bị khóa" không ra gạch chéo vì hai lượt vẽ cùng một hướng | `CinemaMapView.kt:382-387`, `ui/SeatLegendView.kt:151-157` | `tmp/review/legend_zoom.png` | Đảo hướng lượt vẽ thứ hai |
| Nhỏ | Không có gradient theo trạng thái, không có vạch mảnh giữa ghế đôi | `CinemaMapView.kt:300-362` | grep "gradient" trong `app/src/main`: 0 kết quả | Thêm theo ảnh đích (cần có ảnh) |
| Nhỏ | Đường ngăn dưới hàng lọc chạm lề | `res/layout-land/activity_main.xml:88-91` | `tmp/review/land1.png` | Thêm `marginHorizontal` |
| Nhỏ | Nền ngoài phòng chiếu là xám nhạt chứ không trắng | `res/values/colors.xml` (`map_background`) | `tmp/review/land1.png` | Đổi token nếu ảnh đích là nền trắng |
| Nhỏ | Một số chuỗi hardcode trong Kotlin ("M À N  H Ì N H", nhãn enum) | `CinemaMapView.kt:285`, `model/CinemaModels.kt` | Đọc code | Đưa vào `strings.xml` |
| Nhỏ | Giá trong backlog (75K/95K) khác giá trong app (90K/130K) | `docs/ui-improvement-backlog.md` | Đọc tài liệu | Xác nhận lại theo ảnh đích |

## Mâu thuẫn giữa các tài liệu

- README ghi màn ngang có "rail công cụ bên trái", còn `docs/testing.md` và test ghi "no persistent left tool rail". Code thực tế khớp với testing.md.
- Giá trong `docs/ui-improvement-backlog.md` khác giá trong code.
- Đề thi yêu cầu Bottom Sheet, nhưng màn ngang dùng side panel.
- Chưa so được với DESIGN.md hay ảnh đích vì thiếu cả hai.

## Danh sách yêu cầu

**Đạt:**
- Single Canvas, 182 ghế với ID không trùng.
- Pan có giới hạn (chạy thử, `tmp/review/pan1.png`).
- Toàn cảnh có animation và giữ nguyên bộ lọc/lựa chọn (chạy thử, `tmp/review/reset1.png`).
- Đổi bộ lọc không mất ghế đã chọn (chạy thử).
- Tổng tiền đúng: 4 × 90.000 = 360.000 đ (chạy thử).
- Xoay màn hình giữ lựa chọn và bộ lọc (chạy thử).
- Đồng bộ hai chiều giữa Canvas và sheet/panel (chạy thử).
- Màu Canvas lấy từ resource, có `values-night`.
- Không có React/Tailwind trong app. Riêng `visualizations/*.html` chỉ là tài liệu.
- Trạng thái không chỉ phân biệt bằng màu: có thêm gạch chéo và góc gấp.
- Tay nắm drawer nằm giữa cạnh trái và đóng mở được.
- Kéo bản đồ không làm drawer di chuyển.
- `onDraw` không cấp phát object.

**Chưa đạt:**
- Lọc nhiều loại kết hợp "Chỉ ghế trống".
- Thông báo khi lọc không có kết quả.
- Drawer nổi cách mép 12dp và bo 4 góc.
- Nhãn "N ghế" trên tay nắm.
- Mã ghế chỉ hiện khi phóng to.
- Phóng trước khi chọn ở màn dọc.
- Gradient trạng thái và vạch giữa ghế đôi.
- Đường ngăn hàng lọc không chạm lề.
- Button group: màn dọc dùng popup menu, màn ngang dùng chip.
- Hit-test chính xác.
- Link video và nhật ký AI đầy đủ trong README.

**Chưa kiểm tra được:**
- So sánh với ảnh đích và DESIGN.md.
- Pinch-zoom thực tế.
- Độ tương phản đo bằng công cụ.
- Safe area khi xoay ngược 270°.
- Toast khi chạm ghế đã đặt/bị khóa (đã đọc code ở `MainActivity.kt:330-344`, chưa chạy).

**Ghi chú:**
- Tiêu chí "recomposition" không áp dụng: app dùng XML View, không dùng Compose. Mỗi thay đổi gọi `invalidate()` và vẽ lại cả 182 ghế.
- BoardUI: chỉ thấy ghi chú nguyên tắc trong `docs/ui-improvement-backlog.md`, không thấy mã nào được chuyển thể, nên có lẽ không cần ghi chú MIT. Điểm này mình không chắc 100%.

## Ba việc nên làm trước

1. Sửa hit-test chọn nhầm ghế và lỗi mất tap khi chạm nhanh. Hai lỗi này ảnh hưởng trực tiếp đến tiêu chí chấm điểm.
2. Đổi bộ lọc sang chọn nhiều loại + "Chỉ ghế trống", kèm thông báo khi không có kết quả.
3. Làm drawer đúng spec (nổi 12dp, bo 4 góc, "N ghế", safe area). Đồng thời cập nhật README: link video, nhật ký AI, và lý do màn ngang dùng side panel thay cho Bottom Sheet.
