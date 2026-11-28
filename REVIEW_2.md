# Review lần 2: trạng thái sau đợt Codex (27/11/2026, ~23:00)

Chỉ đánh giá, không sửa code. Đối chiếu với prompt 10 bước + "Spec giao diện" trong tài liệu "Tài nguyên UI miễn phí + prompt Codex cho màn chọn ghế" và với `REVIEW.md` (lần 1).

## Kết luận

**Chưa ổn để nộp.** Codex mới làm xong bước 1–3 (đã commit) và đang dở bước 4 (chưa commit). Có thêm một lỗi mới nghiêm trọng: **app crash khi xoay từ ngang sang dọc**. Lỗi này nằm sẵn trong commit bước 3. Các lỗi chính trong REVIEW.md (hit-test chọn nhầm ghế, mất tap) vẫn còn nguyên, vì prompt không yêu cầu sửa chúng.

## Đã chạy và chỉ đọc code

**Đã chạy:**
- `scripts/verify.ps1`:
  - Unit + Robolectric: PASS (31 test).
  - Screenshot regression: **FAIL 5/5** (`defaultPortrait`, `defaultLandscape`, `landscapeSelectionPanel`, `darkPortrait`, `darkLandscape`). Các bước sau đó không chạy vì script dừng ở đây.
- Chạy riêng `lintDebug assembleDebug`: PASS, 0 lỗi, 39 cảnh báo, không có `DrawAllocation`.
- Emulator Pixel 7:
  - Mở ở ngang và dọc.
  - Xoay dọc→ngang: OK. Xoay ngang→dọc: **crash** (tái hiện 2/2).
  - Thử hit-test ở mép ghế; chạm nhanh 2 ghế liên tiếp.

**Chỉ đọc code:**
- Pinch-zoom.
- Thẻ "Không có ghế phù hợp": với dữ liệu mock không bộ lọc nào ra 0 ghế, nên không hiện được trên máy.
- Màu ở dark mode.

Ảnh bằng chứng nằm trong `tmp/review2/` (thư mục này đã được gitignore).

## Tiến độ 10 bước (8 bước làm + motion + docs)

| Bước | Trạng thái | Ghi chú |
|---|---|---|
| 1. SeatRenderer + trạng thái ghế | Xong (`c0fc8f1`) | Trống/VIP/Đôi/Đang chọn/Đã đặt/Bị khóa đúng spec. Bị khóa đã khác hẳn Đã đặt (viền đứt nét + ổ khóa so với dấu X). Ghế đang chọn dùng `colorPrimary` + tick |
| 2. Nền, màn hình, nhãn, mức chi tiết, zoom mặc định | Xong một phần (`9989312`) | Có sàn, vệt sáng gradient, nền khu, lối đi đứt nét, nhãn khu; số ghế chỉ hiện khi ≥ 22dp. **Lỗi: nền khu ghế đôi bị đổ đặc** (xem bảng) |
| 3. Legend | Xong nhưng gây crash (`8e1efee`) | Dọc: hàng cuộn ngang. Ngang: chip "Chú thích" (đã hết bị panel che). **Gây crash khi xoay ngang→dọc**; ở hàng legend dọc, ô mẫu "Ghế đôi" chạm vào mục "Đang chọn" |
| 4. Bộ lọc + thông báo không kết quả | Đang dở, chưa commit | Có chip "Xóa lọc", thẻ thông báo, style FilterChip 32dp. **Chữ trong chip bị cắt**. Vẫn chỉ chọn được một bộ lọc |
| 5. Bottom sheet + nút Reset FAB | Chưa làm | Sheet vẫn như cũ (mở hết đè thanh trạng thái; tay nắm panel ngang chỉ hiện số "0") |
| 6. Motion | Chưa làm | |
| 7. Xoay màn hình + test hit-test | Chưa làm | Đây là bước sẽ bắt được crash |
| 8. THIRD_PARTY_NOTICES + README | Chưa làm | Link video, nhật ký AI vẫn chưa có |

## Bảng vấn đề

| Mức | Vấn đề | File:dòng | Bằng chứng | Đề xuất |
|---|---|---|---|---|
| Nghiêm trọng | **Crash khi xoay ngang→dọc**: `ClassCastException: AbsSavedState$1 cannot be cast to HorizontalScrollView$SavedState` | `res/layout/activity_main.xml:80-93` và `res/layout-land/activity_main.xml:151-196` | Chạy thử 2/2 lần, logcat. Cùng id `legendContainer` (và `legendCard`) nhưng dọc là `HorizontalScrollView`/`SeatLegendView`, ngang là `FrameLayout`/`MaterialCardView` | Đặt id khác nhau cho hai hướng (hoặc `android:saveEnabled="false"`); thêm test Robolectric xoay ngang→dọc |
| Nghiêm trọng | Hit-test vẫn chọn nhầm ghế bên cạnh, và nặng hơn vì khe giữa ghế giờ chỉ ~7px | `ui/CinemaMapView.kt:457-468` | Chạy thử: chạm trong E2 sát mép phải thì E3 được chọn; chạm trong D2 sát mép dưới thì E2 được chọn (`tmp/review2/v2_hit_crop.png`) | Chỉ trả về ghế chứa điểm chạm; nếu không có ghế nào chứa thì mới chọn ghế gần nhất trong dung sai ≤ nửa khe |
| Nghiêm trọng | Chạm nhanh 2 ghế liên tiếp thì mất 1 lần chạm | `CinemaMapView.kt:235` | Chạy thử: A9 rồi A10 nhanh thì chỉ A10 được chọn | Xử lý chọn ghế trong `onSingleTapUp`, hoặc `gestureDetector.setOnDoubleTapListener(null)` |
| Nghiêm trọng | Cổng screenshot của verify.ps1 đang FAIL; các commit bước 1–3 không cập nhật golden | `app/src/test/screenshots/*` | verify.ps1: 5/5 FAIL | Sau khi giao diện ổn định: xem ảnh trong `app/build/outputs/roborazzi*` rồi mới `recordRoborazziDebug` có chủ đích |
| Nên sửa | Nền khu ghế đôi đổ đặc màu tertiary (lẽ ra alpha 8%); nhãn hàng K–N và "GHẾ ĐÔI" gần như không đọc được | `CinemaMapView.kt:342-347` | `tmp/review2/v2_couple.png`. `fillPaint.color = colorTertiary` đặt lại alpha về 255 sau khi đã set `ZONE_ALPHA` | Gán `alpha = ZONE_ALPHA` sau mỗi lần đổi `color` (hoặc dùng `ColorUtils.setAlphaComponent`) |
| Nên sửa | Chữ trong FilterChip bị cắt trên/dưới; nền chip chỉ cao ~16dp | `res/values/styles.xml`, `res/layout/view_filter_chips.xml` | `tmp/review2/v2_chips.png` | Bỏ `android:layout_height` trong style, giữ `chipMinHeight=32dp` và để chip `wrap_content`; kiểm lại `ensureMinTouchTargetSize` |
| Nên sửa | Chỉ lọc được một loại; không kết hợp được "loại + Chỉ ghế trống" | `model/CinemaModels.kt:39-47`, `view_filter_chips.xml` (`singleSelection=true`) | Đọc code | `Set<SeatType>` + `availableOnly` trong ViewModel/SavedStateHandle |
| Nên sửa | Thẻ "Không có ghế phù hợp" không bao giờ hiện được với dữ liệu hiện tại | `MainActivity.kt` (`showEmptyFilterState`) | Mọi bộ lọc đơn đều có ghế | Sau khi lọc kết hợp được, đảm bảo có tổ hợp ra 0 ghế để quay video (vd. đôi + trống ở một khu) hoặc nói rõ trong README |
| Nên sửa | Màn dọc có cả nút "Loại ghế" (popup) lẫn hàng chip, trùng chức năng | `res/layout/activity_main.xml:58-78` | `tmp/review2/v2_port1.png` | Giữ một cách lọc (chip), bỏ popup hoặc đổi nút thành "Xóa lọc" |
| Nên sửa | Legend dọc: ô mẫu "Ghế đôi" chạm vào "Đang chọn"; "Bị khóa" bị cắt cuối | `ui/SeatLegendView.kt` | `tmp/review2/v2_port1.png` | Tính độ rộng mục theo chiều rộng thật của swatch ghế đôi (62dp) |
| Nên sửa | Bước 5 chưa làm: sheet mở hết vẫn đè thanh trạng thái; panel ngang chưa nổi; tay nắm chỉ hiện "0" | `activity_main.xml`, `layout-land/activity_main.xml`, `MainActivity.kt` | Như REVIEW.md | Làm bước 5 theo spec F/G |
| Nhỏ | Chuỗi hardcode trong Kotlin ("M À N H Ì N H", "VIP", "GHẾ ĐÔI") | `CinemaMapView.kt:622-624` | Đọc code | Đưa vào `strings.xml`, đọc một lần khi khởi tạo |
| Nhỏ | Minimap ở màn dọc che nhãn hàng A và đầu màn hình chiếu | `CinemaMapView.kt:583-590` | `tmp/review2/v2_port1.png` | Ẩn minimap ở toàn cảnh, hoặc dời vị trí |
| Nhỏ | `REVIEW.md` đã bị commit vào repo (`7a88869`) | git | `git show --stat 7a88869` | Cân nhắc có nên để file review trong bài nộp |

## So với REVIEW.md lần 1

- **Đã sửa:**
  - Bị khóa không ra gạch chéo: đã thay bằng viền đứt nét + ổ khóa.
  - Nút chú giải bị panel che (màn ngang).
  - Mã ghế luôn hiện: đã có mức chi tiết.
  - Màu lấy từ theme.
  - Đã có gradient vệt sáng và vạch chia giữa ghế đôi.
  - Đã có chip "Xóa lọc" và thông báo không có kết quả (chưa commit).
- **Vẫn còn:**
  - Hit-test chọn nhầm ghế; mất tap.
  - Chỉ lọc được một loại.
  - Drawer chưa nổi 12dp/bo 4 góc/"N ghế".
  - Sheet đè thanh trạng thái.
  - Chưa có ExploreByTouchHelper.
  - README (video, nhật ký AI).
  - Màn ngang dùng side panel thay vì Bottom Sheet.
- **Mới phát sinh:**
  - Crash khi xoay ngang→dọc.
  - Nền khu ghế đôi bị đổ đặc.
  - Chữ trong chip bị cắt.
  - Cổng screenshot FAIL.

## Prompt tiếp cho Codex (copy nguyên khối)

```text
BỐI CẢNH
Tiếp tục dự án Cinema Spatial Map (Kotlin, XML Views, Material 3, một Canvas trong CinemaMapView). Đọc AGENTS.md, REVIEW_2.md và code hiện tại trước khi sửa. Bước 1–3 của kế hoạch trước đã commit; bước 4 (bộ lọc) đang dở trong working tree. Giữ nguyên các quy tắc cũ: một Canvas, không cấp phát trong onDraw, Reset View không xoá lọc/lựa chọn, mỗi bước một commit, build + test phải pass sau mỗi bước. Không tải asset từ internet.

LÀM THEO THỨ TỰ (mỗi mục một commit)

0. Sửa crash khi xoay ngang→dọc (ưu tiên cao nhất).
   - Lỗi: ClassCastException AbsSavedState$1 → HorizontalScrollView$SavedState. Nguyên nhân: id legendContainer/legendCard trùng nhau giữa layout dọc (HorizontalScrollView/SeatLegendView) và layout ngang (FrameLayout/MaterialCardView).
   - Đặt id riêng cho từng hướng (hoặc saveEnabled=false cho container legend) và cập nhật MainActivity.
   - Thêm test Robolectric xoay ngang→dọc khi đã có ghế chọn và bộ lọc, kiểm tra không crash và state còn nguyên.

1. Sửa nốt và commit bước 4 (bộ lọc).
   - Sửa chữ trong FilterChip bị cắt: bỏ android:layout_height khỏi style Widget.Cinema.FilterChip, chip để wrap_content, chipMinHeight 32dp, vùng chạm vẫn ≥ 48dp.
   - Cho phép chọn nhiều loại ghế kết hợp "Chỉ ghế trống": thay SeatFilter đơn bằng state gồm Set<SeatType> + availableOnly: Boolean, lưu trong SavedStateHandle. ChipGroup bỏ singleSelection. Ghế khớp khi (loại thuộc tập đã chọn hoặc tập rỗng) và (không bật availableOnly hoặc ghế trống).
   - Màn dọc chỉ giữ một cách lọc (hàng chip); bỏ popup "Loại ghế" hoặc đổi thành nút "Xóa lọc".
   - Thẻ "Không có ghế phù hợp" hiện khi số ghế khớp = 0. Cập nhật unit test cho logic lọc mới.

2. Sửa nền khu ghế đôi bị đổ đặc trong CinemaMapView.drawRoom: gán lại alpha 8% sau khi đổi màu sang colorTertiary (paint.color đặt alpha về 255). Kiểm tra nhãn hàng K–N và "GHẾ ĐÔI" đọc được.

3. Sửa hit-test trong CinemaMapView.findSeatAt.
   - Ưu tiên ghế chứa điểm chạm (không dung sai). Chỉ khi không ghế nào chứa mới chọn ghế có khoảng cách tới điểm chạm nhỏ nhất, trong dung sai không vượt nửa khe giữa hai ghế (tính theo world).
   - Xử lý chọn ghế ở onSingleTapUp (hoặc setOnDoubleTapListener(null)) để chạm nhanh hai ghế liền nhau không bị mất.
   - Thêm unit test: chạm trong ghế sát mép phải/dưới vẫn chọn đúng ghế đó ở mức zoom mặc định dọc và ngang; chạm vào khe chọn ghế gần nhất.

4. Bước 5 cũ: bottom sheet và Reset View theo spec F, G.
   - Sheet dọc: bo góc trên 28dp, handle 32×4dp, nền colorSurfaceContainerLow, peek 112dp hiển thị "Đã chọn N ghế · A3, A4", tạm tính và nút Tiếp tục; mở rộng tối đa 60% chiều cao; nút Tiếp tục dính đáy; không đè thanh trạng thái (xử lý insets).
   - Panel ngang: nổi cách mép trên, dưới, phải 12dp, bo 4 góc, rộng tối đa 480dp, cao tối đa 85%, tay nắm giữa cạnh trái ghi "N ghế" (plurals), tôn trọng safe area/cutout ở cả rotation 90° và 270°.
   - Reset View: FAB small 40dp, icon center_focus_strong, góc dưới phải sơ đồ, luôn nằm trên sheet.

5. Bước 6 cũ: motion theo spec H (chọn/bỏ chọn, lọc, Reset 400ms PathInterpolator(0.05,0.7,0.1,1), định vị ghế từ sheet + vòng sáng nhấp nháy, đếm tổng tiền). Tôn trọng areAnimatorsEnabled().

6. Truy cập: thêm ExploreByTouchHelper cho CinemaMapView để TalkBack đọc từng ghế (mã, loại, trạng thái, đang chọn hay không). Chuyển chuỗi hardcode "M À N H Ì N H", "VIP", "GHẾ ĐÔI" vào strings.xml.

7. Screenshot golden: chỉ sau khi giao diện ở các bước trên ổn định, chạy verifyRoborazziDebug, MỞ và mô tả từng ảnh khác biệt, rồi mới recordRoborazziDebug. Không record chỉ để test pass.

8. Bước 8 cũ: THIRD_PARTY_NOTICES.md; cập nhật README (bỏ mô tả "rail công cụ bên trái", quy tắc lọc, tối ưu hiệu năng, lý do màn ngang dùng side panel, một mục mới trong "Nhật ký sử dụng AI Agent": việc giao cho Codex, file đã sửa, hạn chế). Để trống link video và phần "cách sinh viên kiểm tra, điều chỉnh".

ĐỊNH NGHĨA XONG
- powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1 PASS toàn bộ (dán bảng kết quả).
- Xoay dọc↔ngang nhiều lần không crash, giữ ghế đã chọn, bộ lọc, trạng thái sheet/panel.
- Báo cáo sau mỗi bước: file đã sửa, yêu cầu nào đạt, object khởi tạo ở đâu, cảnh báo lint DrawAllocation (nếu có), mô tả ảnh dọc và ngang.
```

## Ba việc nên làm trước

1. Sửa crash khi xoay ngang→dọc (bước 0). Bài nộp mà crash khi xoay là mất luôn tiêu chí "giữ trạng thái khi xoay".
2. Sửa hit-test chọn nhầm ghế và lỗi mất tap.
3. Hoàn thiện bộ lọc (chữ chip bị cắt, chọn nhiều loại + chỉ ghế trống) rồi commit bước 4.
