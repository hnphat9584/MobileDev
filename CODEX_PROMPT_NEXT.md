# Đợt sửa tiếp theo: 5 điểm người dùng nêu ngày 28/11

File này có hai phần. Phần A trả lời người dùng. Phần B là prompt cho Codex.

**Quyết định của người dùng (28/11):**
- Dark theme: dùng phương án 1 (nền nâu ấm sáng hơn một bậc), 5 (vùng sáng màn chiếu mờ dần, gradient, ngoại lệ đã được duyệt) và 6 (nền có hình phòng chiếu).
- Dải chú thích: dùng lựa chọn A.

Codex làm cả B1, B2 và B3, theo thứ tự đó.

Bản mô phỏng các phương án dark theme (để chọn ở điểm 1–3): https://claude.ai/artifact/Uvd99kaQNYZ6HSS3HbtorE

---

## PHẦN A: Trả lời từng điểm

### 1. Dark theme quá tối (thiết kế, ĐÃ CHỌN phương án 1)

Đúng là quá tối. Các giá trị hiện tại trong `values-night/colors.xml`:

- nền `bg #14110E`, tấm nổi `surface_raised #1F1B17`, khu VIP `surface_sunken #1A1613`;
- ba lớp này chỉ chênh nhau khoảng 3–5% độ sáng, nên nền, khu VIP, minimap và nút nổi gần như dính vào nhau;
- Material khuyên nền tối là xám đậm có pha màu (khoảng #121212 trở lên) và mỗi lớp nổi phải sáng hơn thấy rõ.

Ba hướng, xem hình trong bản mô phỏng:

| Phương án | Nền / tấm nổi / khu | Ghi chú |
|---|---|---|
| 1. Nâu ấm sáng hơn một bậc (khuyên dùng) | `#1C1814` / `#28221D` / `#231E1A`, viền `#5A5147` | Giữ tông ấm của bản sáng, chỉ đổi màu |
| 2. Than chì trung tính | `#1A1A1C` / `#252527` / `#202022` | Gần chuẩn Material, nhưng mất chất ấm |
| 3. Nền pha đỏ nhung | `#1E1517` / `#2B2023` / `#251B1D` | Có cá tính nhất, nhưng màu nhấn đỏ bớt nổi |

### 2. Vùng sáng phía trước màn chiếu ở dark theme (thiết kế, ĐÃ CHỌN phương án 5, ngoại lệ gradient đã được người dùng duyệt)

Nên có. Ở dark theme, màn chiếu chính là nguồn sáng của căn phòng. Một vùng sáng nhẹ cho người dùng biết ghế quay về hướng nào mà không phải đọc chữ "Màn hình". Hai cách làm đẹp mà không phá design-system:

- **Phương án 4, mảng phẳng (hợp design-system):** một hình thang tô phẳng màu `text_primary` với alpha 5%. Hình thang bắt đầu ở hai đầu màn chiếu và loe dần xuống hết khu ghế thường. Không có gradient, chỉ bật ở dark.
- **Phương án 5, mờ dần (ngoại lệ design-system):** một `RadialGradient` đặt ở giữa màn chiếu, alpha 7% giảm về 0. Trông giống rạp thật nhất, nhưng là gradient, nên phải ghi một ngoại lệ vào `design-system/themes/quiet-canvas-android.md`.

Cả hai đều vẽ trong world space, ngay sau nền và trước ghế. Shader hoặc Path được tạo một lần trong constructor hoặc `onSizeChanged`, không tạo trong `onDraw`. Alpha phải đủ thấp để tương phản giữa ghế và nền vẫn giữ nguyên.

### 3. Nền chỉ có một màu có ổn không (thiết kế, ĐÃ CHỌN phương án 6)

Nền trơn vẫn là lựa chọn thanh lịch, nhưng hiện tại sơ đồ trông như "ghế trôi trên giấy". Có thể giữ nền phẳng mà vẫn có không gian:

- **Phương án 6, nền có hình phòng chiếu:** một khối phòng bo góc màu `surface_sunken` bao quanh toàn bộ ghế, thêm vạch bậc sàn 1dp màu `border_subtle` cứ mỗi 2 hàng, và lối đi để trống. Dùng được cho cả light lẫn dark. Khi zoom, người dùng thấy được mép phòng nên không bị lạc.
- Phương án 6 kết hợp được với 1–3 và 4–5. Gợi ý: chọn 1 + 4 + 6 (đều hợp design-system).
- Không đề xuất texture, ảnh hay hạt nhiễu: chúng làm bẩn nền của một Canvas có 182 vật thể nhỏ.

### 4. Popup "↑ Màn hình" quá nhỏ (hành vi: là lỗi, đã có cách sửa)

**Mục đích:** khi zoom vào, đường màn chiếu trôi ra khỏi khung và người dùng mất hướng. Popup báo "màn chiếu ở phía trên". Mục này được thêm ở commit `577c7f5`.

**Vì sao nhỏ (lỗi):** popup được vẽ trong toạ độ màn hình (pixel), nhưng lại dùng chung `mapLabelPaint`. Paint đó có `textSize = 12f * fontScale`, tức 12 đơn vị world, vốn để vẽ trong world matrix. Ra ngoài world matrix, con số đó thành 12 pixel, khoảng 4,6dp trên Pixel 7. Icon và khung thì đã nhân `density` nên trông bình thường, chỉ chữ là bé tí.

**Lỗi đi kèm:**

- Popup nằm đè lên ghế, ví dụ A8 trong ảnh chụp. `onSingleTapUp` lại nuốt mọi lần chạm trong vùng popup, nên ghế nằm dưới popup không chọn được ở góc nhìn đó.
- Popup không làm gì khi chạm, nên người dùng không biết dùng nó để làm gì.

**Cách sửa (giao cho Codex, mục B1).** Trước và sau:

| Hành vi | Trước | Sau |
|---|---|---|
| Cỡ chữ "Màn hình" trên popup | khoảng 4,6dp, gần như không đọc được | 12sp, cùng cỡ với legend strip, theo cỡ chữ hệ thống |
| Chạm vào popup | không làm gì, ghế dưới nó không chọn được | camera lướt lên (spring hiện có) vừa đủ để thấy màn chiếu, giữ nguyên scale, rồi popup tự ẩn |
| Ghế nằm ngay dưới popup | không chọn được | popup nằm trong dải đệm trên cùng của vùng bản đồ; nếu vẫn đè thì chạm ngoài khung popup phải chọn được ghế |
| Popup ở màn ngang | căn giữa toàn bộ chiều rộng, có thể chạm vùng minimap hoặc pill | căn giữa vùng nhìn thấy (trừ `insetRight`), không đè minimap hay pill "N ghế" |
| TalkBack | không đọc | là một node ảo "Màn hình ở phía trên, chạm hai lần để xem", hành động click là lướt lên |

### 5. Dải chú thích chỉ hiện ở màn dọc (hành vi: là chủ ý, nhưng thiếu nhất quán, ĐÃ CHỌN lựa chọn A)

**Hành vi hiện tại, đọc từ `MainActivity.updateLegendStrip()`:**

- Màn dọc có một dải chú thích nằm ngay trên Bottom Sheet. Dải này chỉ ghi 4 trạng thái ghế: Trống, Đang chọn, Đã đặt, Bị khoá. Nó không ghi loại ghế hay giá.
- Dải chỉ hiện khi bản đồ đang ở đúng góc nhìn mặc định và sheet đang thu gọn. Zoom vào, zoom ra quá mức mặc định, kéo bản đồ hoặc kéo sheet lên thì dải mờ đi. Lý do: để dải không bao giờ nằm đè lên ghế.
- Nút Reset đưa bản đồ về góc nhìn mặc định, nên dải hiện lại. Đó là điều bạn thấy.
- Màn ngang không có dải này. Layout ngang không có view `legendStrip`.
- Nút "i" ở cả hai màn mở popover đầy đủ: loại ghế, trạng thái và giá.

Vậy đây không phải lỗi mà là chủ ý ("tổng quan thì có chú thích nhanh, zoom vào thì nhường chỗ cho ghế"). Tuy vậy nó đang gây khó hiểu vì ba chỗ:

1. Dải chỉ có ở màn dọc.
2. Zoom ra quá mức mặc định cũng làm dải biến mất, dù lúc đó chỗ trống còn nhiều hơn.
3. Dải và popover trùng một phần nội dung mà không có liên hệ gì với nhau.

**Ba lựa chọn:**

| Lựa chọn | Thay đổi | Kết quả |
|---|---|---|
| A. Giữ, làm cho nhất quán (khuyên dùng) | Dải hiện khi `scale <= defaultScale` (không chỉ khi đúng bằng mặc định). Màn ngang thêm dải tương tự ở góc dưới trái, dưới minimap. Chạm vào dải mở popover "i". | Cùng một quy tắc ở cả hai màn: tổng quan thì có chú thích nhanh, zoom vào thì ẩn. Dải thành lối tắt vào chú thích đầy đủ. |
| B. Bỏ dải, chỉ dùng nút "i" | Xoá `legendStrip` khỏi layout dọc. | Gọn nhất. Nhưng chú thích không còn hiện sẵn: người chấm phải tự bấm "i" để biết ký hiệu (rubric chỉ yêu cầu "có thể truy cập", nên vẫn đạt). |
| C. Luôn hiện dải | Dải không ẩn khi zoom. | Dễ đoán nhất, nhưng dải đè lên ghế ở hàng dưới khi zoom. Không khuyên dùng. |

---

## PHẦN B: Prompt cho Codex

BỐI CẢNH
Dự án Cinema Spatial Map (Kotlin, XML Views, một Canvas trong `CinemaMapView`), Windows + PowerShell, `.\gradlew.bat`. Đọc `AGENTS.md`, `docs/testing.md`, `design-system/themes/quiet-canvas-android.md` và code hiện tại trước khi sửa.

Quy tắc giữ nguyên:

- Một Canvas, không cấp phát object trong `onDraw()`. Không thay ghế bằng View.
- Reset View không xoá lọc hay ghế đã chọn. Đổi lọc và đổi theme không đổi góc nhìn.
- Màu, kích thước, thời lượng chỉ lấy từ token. Không gradient, glow hay blur, trừ khi mục dưới đây ghi rõ là ngoại lệ đã được duyệt.
- Mỗi mục là một commit riêng. Không push.
- Trước mỗi commit: `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1` phải PASS (gate connected được phép SKIPPED, ghi lý do).
- Golden: chạy `verifyRoborazziDebug`, mở `*_compare.png`, mô tả khác biệt, rồi mới `recordRoborazziDebug`. Không record chỉ để test pass.

### B1. Sửa popup "↑ Màn hình" (đã quyết, làm ngay)

File: `ui/CinemaMapView.kt` (`drawScreenDirection`, `updateScreenDirection`, gesture listener, `SeatAccessibilityHelper`).

1. Tạo một Paint riêng cho popup, ví dụ `screenDirectionTextPaint`, với `textSize = 12f * resources.displayMetrics.scaledDensity` (12sp), màu `text_secondary`, typeface Geist. Không dùng `mapLabelPaint` (paint đó tính theo đơn vị world) ở ngoài world matrix nữa. Kích thước khung, padding, icon giữ theo dp như hiện tại. Kiểm tra lại chiều cao khung đủ chứa chữ 12sp ở cỡ chữ hệ thống 1.3x.
2. Tính `screenDirectionRect` một lần mỗi khi kích thước view hoặc inset đổi (`onSizeChanged`, `setViewportInsets`), không tính lại trong `onDraw`. Căn giữa theo vùng nhìn thấy `visibleWidth` (đã trừ `insetRight`). Đặt mép trên cách mép trên view 8dp. Popup không được giao với `minimapRect`. Nếu giao (màn hẹp), đẩy popup sang phải minimap.
3. Chạm vào popup: gọi một hàm mới `revealScreen()`. Hàm này dùng `animateCameraTo(scale, offsetX, targetOffsetY)`: giữ scale và offsetX, chọn `targetOffsetY` sao cho `SCREEN_BASELINE` nằm cách mép trên khoảng 24dp, rồi kẹp bằng `clampedOffsetY`. Khi camera tới nơi, `updateScreenDirection()` tự ẩn popup.
4. Chạm ngoài khung popup vẫn chọn ghế bình thường. Chỉ những lần chạm nằm trong `screenDirectionRect` và khi `screenDirectionAlpha > 0.5f` mới bị popup nhận.
5. Thêm node ảo cho TalkBack trong `SeatAccessibilityHelper`: mô tả "Màn hình ở phía trên", hành động click gọi `revealScreen()`. Node chỉ có khi popup đang hiện.
6. Nếu cần, thêm vào `strings.xml` chuỗi `screen_direction_a11y` = "Màn hình ở phía trên. Chạm hai lần để xem".

Kiểm thử bắt buộc:

- `CoordinateMathTest`: giữ test `isAboveViewport`. Thêm test cho hàm tính `targetOffsetY` của `revealScreen` (sau khi lướt, `SCREEN_BASELINE * scale + offsetY` nằm trong khoảng [0, 48dp]).
- `MainActivityUiTest`, chạy ở dọc `w400dp-h800dp` và ngang `w914dp-h411dp-land`:
  - zoom vào (`focusOnSeat("E8")`, `idle()`), kiểm tra popup đang hiện;
  - kiểm tra chiều cao chữ của popup ≥ 12sp × density (thêm accessor `internal` nếu cần);
  - chạm vào giữa `screenDirectionRect`, `idle()`: scale không đổi (sai số 0.001), màn chiếu nằm trong khung, popup đã ẩn, không ghế nào được chọn;
  - chạm vào một ghế ngay dưới popup nhưng ngoài khung popup: ghế đó được chọn;
  - Reset View sau khi chạm popup vẫn đưa về góc nhìn mặc định và không xoá ghế đã chọn.
- Golden: cập nhật `portraitZoomedVip` sau khi duyệt diff (chữ to lên là thay đổi mong muốn).
- Chạy trên máy ảo `emulator-5554`: chụp popup ở dọc và ngang để xác nhận chữ đọc được và không đè minimap hay pill.

Họ hành vi liên quan phải kiểm tra lại, không được đổi:

- hai lần chạm nhanh vào hai ghế cạnh nhau vẫn chọn cả hai;
- chạm vào minimap vẫn Reset View;
- màn ngang: chạm ghế khi đang zoom nhỏ vẫn chỉ phóng tới ghế trước khi chọn;
- đổi lọc và đổi theme vẫn giữ góc nhìn;
- vòng highlight sau "định vị ghế" vẫn hiện.

### B2. Dải chú thích (đã quyết: lựa chọn A)

1. `MainActivity.updateLegendStrip()`: thay điều kiện `!mapTransformed` bằng "đang ở tổng quan". Thêm `internal val isOverviewOrWider: Boolean` trong `CinemaMapView` (`scale <= defaultScale + SCALE_EPSILON`) và một callback báo khi giá trị này đổi.
2. Layout ngang: thêm `SeatLegendView` `legendMode="strip"`, cùng id `legendStrip`, cùng lớp View với màn dọc (test `layouts never reuse an id for different view classes` phải pass). Đặt ở góc dưới trái vùng bản đồ, lề 16dp. Không đè minimap, và không đè vùng ghế ở góc nhìn mặc định: tăng `insetBottom` nếu cần.
3. Chạm vào dải mở cùng popover với nút "i" (`showLegendPopover`). Dải có `contentDescription` "Chú thích trạng thái ghế. Chạm để xem đầy đủ".

Kiểm thử, ở cả dọc và ngang:

- mở app: dải hiện;
- zoom vào: dải ẩn;
- zoom ra quá mặc định: dải vẫn hiện (trước đây bị ẩn: đây là thay đổi mong muốn);
- Reset: dải hiện;
- màn dọc: kéo sheet lên quá nửa thì dải ẩn;
- chạm vào dải mở popover;
- xoay màn hình giữ đúng trạng thái hiện hoặc ẩn.

Cập nhật golden `defaultLandscape`, `darkLandscape`, `landscapeSelectionPanel` sau khi duyệt diff.

### B3. Dark theme, vùng sáng màn chiếu, nền phòng chiếu (đã quyết: 1 + 5 + 6)

Làm theo thứ tự dưới đây, mỗi ý một commit. Phương án 5 là gradient: người dùng đã duyệt ngoại lệ này. Thêm đoạn "Ngoại lệ: vùng sáng màn chiếu ở dark theme" vào `design-system/themes/quiet-canvas-android.md` (chỉ ở dark, chỉ cho vùng sáng màn chiếu, alpha tối đa 7%, mọi chỗ khác vẫn không dùng gradient).

- **Độ sáng nền (phương án 1):** trong `values-night/colors.xml` đặt `bg #1C1814`, `surface_raised #28221D`, `surface_sunken #231E1A`, `border_subtle #3A332C`, `border_default #5A5147`. Nếu test tương phản dưới đây báo thiếu thì chỉnh nhẹ `text_secondary`/`icon_muted`, không đổi màu nhấn. Kiểm tra tương phản bằng một test đơn vị tính WCAG giữa `text_primary`/`text_secondary`/`icon_muted` và `bg`/`surface_raised`/`surface_sunken`: chữ thường ≥ 4.5:1, icon ≥ 3:1. Cập nhật golden dark sau khi duyệt diff.
- **Vùng sáng (phương án 5, mờ dần):** một `RadialGradient` tâm ở giữa màn chiếu (`SCREEN_CENTER`, `SCREEN_BASELINE`), màu `text_primary` alpha 7% ở tâm giảm về 0, bán kính khoảng 330 đơn vị world (gần hết khu ghế thường), chỉ tô phần dưới màn chiếu. Tạo shader một lần (đơn vị world, nên không phụ thuộc zoom). Vẽ trong `CinemaMapView.drawRoom`, trước ghế, chỉ khi đang ở chế độ tối (đọc `uiMode` một lần lúc khởi tạo). Path hoặc shader tạo sẵn. Minimap không vẽ vùng sáng.
- **Nền phòng chiếu (phương án 6):** vẽ trong `drawRoom`, trước các dải khu. Khối phòng `surface_sunken`; khu VIP và khu đôi chuyển lên `surface_raised` để vẫn tách khỏi khối phòng; vạch bậc sàn 1dp `border_subtle`. Hit-test không đổi (khối phòng không phải ghế). Áp dụng cho cả theme sáng lẫn tối. Thứ tự vẽ: khối phòng, rồi vùng sáng (chỉ ở tối), rồi dải khu, rồi ghế. Ghế trống cũng tô `surface_raised`, nên khi khu VIP/đôi lên `surface_raised` thì phải kiểm tra trên ảnh rằng ghế vẫn tách khỏi khu nhờ viền. Nếu không đủ, giữ khu ở `surface_sunken` và cho khối phòng một màu trung gian mới (thêm token, ví dụ `surface_room`, cho cả hai theme).
- Kiểm tra lại `drawAllocation` (lint), 182 ghế, và test hit-test sau pan/zoom vẫn pass.

### Báo cáo cuối

- Mỗi mục: commit, file, test thêm.
- Bảng gate của `build/verification/verification-report.md` lần chạy cuối.
- Danh sách golden đổi và mô tả khác biệt.
- Ảnh máy ảo cho B1 (dọc và ngang), và cho B2/B3 nếu đã làm.
- Cập nhật `docs/testing.md` và thêm một dòng vào bảng "Nhật ký sử dụng AI Agent" trong `README.md`. Để trống ô "Kiểm tra và điều chỉnh".
