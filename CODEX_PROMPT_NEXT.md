# Đợt sửa tiếp theo: 4 điểm người dùng nêu tối 28/11

File này có hai phần: Phần A trả lời người dùng, Phần B là prompt cho Codex. Mục nào ghi "CHỜ CHỌN" thì Codex bỏ qua cho đến khi người dùng chọn.

Bản mô phỏng mức sáng nền và icon app: https://claude.ai/artifact/Uvd99kaQNYZ6HSS3HbtorE

Bản prompt trước (B1 popup, B2 dải chú thích, B3 dark theme) đã được Codex làm xong ở các commit `5322683` … `a6ba9c4`. Bản sao nằm ở `tmp/CODEX_PROMPT_prev3.md`.

---

## PHẦN A: Trả lời từng điểm

### 1. Dark theme vẫn rất tối: thông số hiện tại và kỳ vọng (thiết kế, CHỜ CHỌN mức sáng)

**Hiện tại** (`values-night/colors.xml`, đã đổi sang phương án 1 ở lần trước):

| Token | Mã màu | Độ sáng cảm nhận L* |
|---|---|---|
| `bg` (nền trang) | `#1C1814` | khoảng 8,5 |
| `surface_sunken` (khối phòng) | `#231E1A` | khoảng 11 |
| `surface_raised` (khu VIP, tấm nổi, ghế trống) | `#28221D` | khoảng 13 |
| `border_default` (viền ghế) | `#5A5147` | khoảng 35 |

L* là độ sáng mắt người cảm nhận, 0 là đen tuyệt đối, 100 là trắng. Nền đen chuẩn của Material (`#121212`) có L* khoảng 5. Bản đầu tiên của app là `#14110E` (L* khoảng 5). Phương án 1 chỉ nâng lên khoảng 8,5, tức chỉ sáng hơn một chút, nên trên điện thoại vẫn thấy rất tối.

**Lý do thứ hai khiến ảnh bạn gửi trông tối hơn nữa:** ảnh đang lọc "Đôi", nên mọi ghế thường và VIP bị làm mờ còn 30% (`FILTERED_ALPHA = 77`). Trên nền sáng, 30% vẫn thấy được. Trên nền tối, ghế gần như biến mất. Đây là lỗi hành vi, sửa ở mục B2 bất kể chọn mức sáng nào.

**Kỳ vọng:** ba mức để chọn, xem hình trong bản mô phỏng.

| Mức | `bg` / khối phòng / `surface_raised` / viền | L* nền | Ghi chú |
|---|---|---|---|
| 1 (đang dùng) | `#1C1814` / `#231E1A` / `#28221D` / `#5A5147` | 8,5 | Trầm, nhưng tối khi màn hình không sáng tối đa |
| 2 (khuyên dùng) | `#25201B` / `#2C2621` / `#332C26` / `#6A6056` | 12,5 | Vẫn là phòng tối, đọc rõ mọi lớp |
| 3 | `#332C26` / `#3A322B` / `#423930` / `#7A6F63` | 18,5 | Dễ nhìn nhất, nhưng mất cảm giác phòng tối, màu nhấn kém nổi |

Với mức 2, `text_secondary` nên lên `#BDB2A5` và `primary` lên `#E8A497` để giữ tương phản. Test WCAG đã có sẽ kiểm tra lại.

### 2. Không thấy vùng sáng màn chiếu: đổi sang phương án 4 (ĐÃ QUYẾT)

**Vì sao không thấy:**

- Bản gradient hiện tại (`lightConePaint` trong `CinemaMapView`) dùng màu nhấn với alpha 18/255 (7%) ở tâm, giảm về 0 ở bán kính 330 đơn vị.
- Phần đậm nhất chỉ nằm ngay dưới màn chiếu. Tới hàng E gần như đã về 0, nên khi zoom vào khu VIP như trong ảnh thì không còn gì để thấy.
- Khu VIP và khu đôi được tô `surface_raised` đè lên trên vùng sáng.
- Mình chụp lại trên máy ảo: ở góc nhìn có màn chiếu thì vùng sáng có, nhưng rất mờ.

**Sửa:** bỏ gradient, dùng phương án 4 như bạn chọn. Đó là một hình thang tô phẳng màu `text_primary`, cạnh trên trùng hai đầu màn chiếu, loe xuống hết khu ghế thường (khoảng y = 290). Alpha 6% ở mức 1, 8% nếu chọn mức 2. Vì là màu phẳng nên thấy rõ đến tận hàng E. Bỏ luôn đoạn "Ngoại lệ … radial light cone" trong design-system, vì không còn gradient nào.

### 3. Popup "Màn hình" có icon không? (hành vi: bản mới nhất đã có, cần cài lại app)

- Popup gồm một mũi tên lên (Lucide `chevron-up`, 12dp) bên trái và chữ "Màn hình" 12sp.
- Mình build từ commit mới nhất (`d986eb1`), cài lên máy ảo Pixel 7 và chụp. Mũi tên hiện rõ ở cả light lẫn dark, chữ đủ to.
- Popup trong ảnh bạn gửi có chữ nhỏ hơn và không thấy mũi tên. Mình không tái hiện được lỗi đó trên bản mới nhất, nên có thể máy bạn đang chạy một APK cũ hơn `d986eb1`. Hãy cài lại bằng `.\gradlew.bat installDebug` rồi kiểm tra. Nếu vẫn không thấy mũi tên, gửi mình ảnh kèm mã commit đang chạy.
- Dù vậy, mũi tên 12dp màu `text_secondary` khá nhỏ và nhạt. Mục B3 tăng lên 16dp, màu `text_primary`, và thêm test để icon không bao giờ biến mất mà không ai biết.

### 4. Ý tưởng khác cho icon app (thiết kế, CHỜ CHỌN)

Bản mô phỏng có 6 ý tưởng. Mỗi ý có ba hình: icon trên launcher, icon theme đơn sắc, và cỡ nhỏ 48px.

| Ý tưởng | Ưu | Nhược |
|---|---|---|
| A. Hiện tại: màn chiếu + 6 ghế | Kể đúng chức năng | Ở cỡ nhỏ dễ nhìn thành lưới ứng dụng |
| B. Một ghế rạp nhìn chính diện (khuyên dùng) | Một hình, đọc được ở mọi cỡ, khớp icon ghế trong app | Ít nói về "bản đồ" |
| C. Vé xem phim có lỗ bấm | Gợi ngay "đặt vé" | Rất phổ biến |
| D. Ghim bản đồ hình ghế | Nói đúng "Spatial Map" | Dễ nhầm với app bản đồ |
| E. Hàng ghế cong về màn chiếu | Có chiều sâu không gian | Cỡ nhỏ các đoạn dính lại |
| F. Một ghế được chọn, nền giấy (đảo màu) | Khác đa số icon nền đậm | Dễ chìm trên hình nền sáng |

---

## PHẦN B: Prompt cho Codex

BỐI CẢNH
Dự án Cinema Spatial Map (Kotlin, XML Views, một Canvas trong `CinemaMapView`), Windows + PowerShell, `.\gradlew.bat`. Đọc `AGENTS.md`, `docs/testing.md`, `design-system/themes/quiet-canvas-android.md` và code hiện tại trước khi sửa.

Quy tắc giữ nguyên:

- Một Canvas, không cấp phát object trong `onDraw()`. Không thay ghế bằng View.
- Reset View không xoá lọc hay ghế đã chọn. Đổi lọc và đổi theme không đổi góc nhìn.
- Màu, kích thước, thời lượng chỉ lấy từ token.
- Mỗi mục là một commit riêng. Không push.
- Trước mỗi commit: `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1` phải PASS (gate connected được phép SKIPPED, ghi lý do).
- Golden: chạy `verifyRoborazziDebug`, mở `*_compare.png`, mô tả khác biệt, rồi mới `recordRoborazziDebug`. Không record chỉ để test pass.

### B1. Vùng sáng màn chiếu: gradient sang mảng phẳng (đã quyết, làm ngay)

File: `ui/CinemaMapView.kt`, `design-system/themes/quiet-canvas-android.md`.

1. Xoá `lightConePaint`, `RadialGradient`, `LIGHT_CONE_RADIUS`, `LIGHT_CONE_ALPHA` và các import không còn dùng.
2. Thêm `screenLightPath` (tạo một lần ở constructor) là một hình thang trong world space:
   - cạnh trên: (`SCREEN_LEFT`, `SCREEN_BASELINE`) đến (`SCREEN_RIGHT`, `SCREEN_BASELINE`);
   - cạnh dưới: (`roomBounds.left + 16`, `SCREEN_LIGHT_BOTTOM`) đến (`roomBounds.right - 16`, `SCREEN_LIGHT_BOTTOM`), với `SCREEN_LIGHT_BOTTOM` là mép dưới hàng E cộng 12 đơn vị (khoảng 290).
3. `screenLightPaint`: FILL, màu `text_primary`, alpha 15/255 (6%). Nếu người dùng chọn mức sáng 2 ở B4 thì dùng 20/255 (8%). Đặt hằng số `SCREEN_LIGHT_ALPHA`.
4. Thứ tự vẽ trong `drawRoom` giữ nguyên: khối phòng, vùng sáng (chỉ khi `isDarkTheme`), khu VIP/đôi, bậc sàn, màn chiếu, nhãn. Minimap không vẽ vùng sáng.
5. Trong design-system, xoá dòng "Ngoại lệ duy nhất: dark mode của bản đồ rạp được dùng một radial light cone …" và thay bằng: "Vùng sáng màn chiếu (chỉ dark): hình thang tô phẳng `text_primary` 6–8%, không gradient."

Trước và sau:

| Hành vi | Trước | Sau |
|---|---|---|
| Dark, góc nhìn mặc định | vệt hồng rất mờ ngay dưới màn chiếu, tới hàng C thì mất | vùng sáng phẳng thấy rõ từ màn chiếu đến hết hàng E |
| Dark, zoom vào hàng C–E | gần như không thấy | vẫn thấy nền sáng hơn sau ghế |
| Light | không có | không có |
| Zoom, pan, hit-test | không đổi | không đổi (vùng sáng không phải ghế) |

Kiểm thử:

- Thêm accessor `internal val debugScreenLightBounds: RectF` (tính sẵn bằng `computeBounds`). Unit test: cạnh trên nằm ở `SCREEN_BASELINE`, cạnh dưới ≥ mép dưới hàng E, rộng không vượt `roomBounds`.
- Test Robolectric ở dark: `isDarkTheme` thì vùng sáng được vẽ; ở light thì không. Cách làm: một cờ `internal val debugDrewScreenLight` được gán mỗi lần vẽ.
- Lint không có `DrawAllocation`.
- Golden `darkPortrait`, `darkLandscape`: duyệt diff, rồi record.
- Máy ảo: chụp dark ở góc nhìn mặc định và khi zoom vào hàng D để xác nhận thấy vùng sáng.

### B2. Ghế ngoài bộ lọc gần như biến mất ở dark (lỗi, làm ngay)

File: `ui/CinemaMapView.kt` (`seatAlpha`, `FILTERED_ALPHA`).

1. Đổi `FILTERED_ALPHA` thành giá trị theo theme: light giữ 77 (30%), dark dùng 115 (45%). Đọc một lần lúc khởi tạo, dùng `isDarkTheme` đã có. Đặt tên rõ, ví dụ `filteredAlpha`.
2. Nhãn hàng (A, B, …) và chữ trên ghế cũng dùng cùng alpha cho ghế ngoài bộ lọc (kiểm tra `SeatRenderer.drawSeat` nhận `alpha` và áp vào chữ).

Trước và sau:

| Hành vi | Trước | Sau |
|---|---|---|
| Dark, lọc "Đôi" | ghế thường và VIP chỉ còn 30%, gần như vô hình trên nền tối | ghế còn 45%, vẫn thấy hình và vị trí, rõ ràng là "không thuộc bộ lọc" |
| Light, lọc "Đôi" | 30% | 30% (không đổi) |
| Ghế khớp bộ lọc | 100% | 100% |
| Bỏ lọc | ghế trở lại 100% bằng crossfade 180ms | không đổi |

Kiểm thử:

- Unit test cho hàm tính alpha: light 77, dark 115, ghế khớp 255.
- Họ hành vi liên quan phải giữ: "Đôi + Còn trống" vẫn hiện "Không có ghế phù hợp"; đổi lọc không đổi góc nhìn; xoá lọc giữ ghế đã chọn; ghế đang chọn nhưng nằm ngoài bộ lọc vẫn mờ trong sheet (`FILTERED_ROW_ALPHA`) như cũ.
- Golden: thêm `darkPortraitCoupleFilter` (dark, lọc "Đôi"), duyệt rồi record.

### B3. Popup "↑ Màn hình": icon rõ hơn và được test (làm ngay)

File: `ui/CinemaMapView.kt` (`screenDirectionIcon`, `screenDirectionIconPaint`, `drawScreenDirection`, tính `screenDirectionRect`).

1. Tăng `DIRECTION_ICON_SIZE` từ 12 lên 16 (dp). Đổi màu icon và chữ của popup sang `text_primary`. Khung giữ `surface_raised` và viền `border_subtle`.
2. Căn icon theo tâm dọc của khung bằng bounds thật của path (chevron chỉ cao 6/24 khung icon), để mũi tên không bị lệch lên trên.
3. Tính lại chiều rộng khung theo icon mới. Chiều cao khung tối thiểu 32dp, padding ngang 10dp.
4. Thêm accessor `internal val debugScreenDirectionIconBounds: RectF` (bounds của path sau khi scale, tính một lần).

Trước và sau:

| Hành vi | Trước (`d986eb1`) | Sau |
|---|---|---|
| Mũi tên | 12dp, `text_secondary`, hơi lệch lên | 16dp, `text_primary`, căn giữa theo chiều dọc |
| Chữ | 12sp `text_secondary` | 12sp `text_primary` |
| Chạm vào popup | lướt camera lên thấy màn chiếu | không đổi |
| Chạm ghế ngoài khung popup | chọn ghế | không đổi |

Kiểm thử:

- Unit/Robolectric: `debugScreenDirectionIconBounds` có chiều rộng ≥ 15dp × 0,6 và chiều cao > 0 (chevron), để icon không thể bị scale về 0 mà không ai biết.
- Test hiện có cho popup (cỡ chữ, chạm lướt lên, chạm ghế dưới popup) phải vẫn pass ở dọc và ngang.
- Golden `portraitZoomedVip`: duyệt rồi record.
- Máy ảo: cài bằng `installDebug`, chụp popup ở light và dark, dọc và ngang. Ghi rõ commit đã cài.

### B4. Mức sáng nền tối (CHỜ CHỌN, khuyên mức 2)

Chỉ làm khi người dùng đã chọn. Nếu chọn mức 2:

- `values-night/colors.xml`: `bg #25201B`, `surface_sunken #2C2621`, `surface_raised #332C26`, `border_subtle #443C34`, `border_default #6A6056`, `text_secondary #BDB2A5`, `primary #E8A497`. Giữ `text_primary`, `on_accent`, `icon_muted` nếu test WCAG vẫn đạt; nếu không, chỉnh nhẹ `icon_muted`.
- Đổi `SCREEN_LIGHT_ALPHA` ở B1 thành 20.
- Test tương phản WCAG đã có phải pass. Golden dark: duyệt rồi record.

### B5. Icon app mới (CHỜ CHỌN, khuyên ý B: một ghế rạp nhìn chính diện)

Chỉ làm khi người dùng đã chọn. Nếu chọn B:

- Sửa `res/drawable/ic_launcher_foreground.xml`: khung 108dp, mọi nét trong vùng an toàn 66dp (toạ độ 21–87). Một ghế rạp nhìn chính diện, gồm lưng ghế bo góc (nét 3.2), đệm ngồi tô đặc, hai chân, và một vệt cong mờ phía trên (màn chiếu, alpha 55%). Màu `#FBF8F3`, nền giữ `ic_launcher_background #9E2A2B`.
- Lớp `monochrome` dùng cùng drawable.
- Chụp launcher trên máy ảo (icon thường và themed icon nếu bật được trên API 35).
- Không có test tự động cho icon; ghi rõ là kiểm tra bằng mắt.

### Báo cáo cuối

- Mỗi mục: commit, file, test thêm.
- Bảng gate của `build/verification/verification-report.md` lần chạy cuối.
- Danh sách golden đổi và mô tả khác biệt.
- Ảnh máy ảo cho từng mục đã làm, kèm commit đã cài.
- Cập nhật `docs/testing.md` và thêm một dòng vào bảng "Nhật ký sử dụng AI Agent" trong `README.md`. Để trống ô "Kiểm tra và điều chỉnh".
