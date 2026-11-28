# Cinema Spatial Map

Ứng dụng Android Native minh họa sơ đồ phòng chiếu tương tác cho bài thi giữa kỳ môn Phát triển phần mềm cho thiết bị di động. Toàn bộ 182 ghế được vẽ trên một `Custom View/Canvas` (`CinemaMapView`); không tạo View riêng cho từng ghế.

## Chức năng

- 182 đối tượng: 75 ghế thường, 75 ghế VIP và 32 ghế đôi.
- Trạng thái trống, đang chọn, đã đặt và bị khoá. Loại và trạng thái ghế được phân biệt bằng hình dạng và icon, không chỉ bằng màu:
  - Ghế thường: ô vuông viền xám.
  - Ghế VIP: viền đậm và icon vương miện. Khi phóng to đủ để đọc số, vương miện nhỏ nằm ở góc và số ghế ở giữa (ví dụ F3).
  - Ghế đôi: hình viên thuốc có vạch chia giữa. Mỗi ghế đôi được đánh số theo cặp (K1-2, K3-4, …, N15-16); khi phóng to, số cặp hiện ở mọi trạng thái, icon trạng thái chuyển sang đầu trái.
  - Đang chọn: tô màu nhấn và có dấu tick.
  - Đã đặt: nền xám và dấu X.
  - Bị khoá: viền đứt nét và ổ khoá.
- Pan một ngón tay có giới hạn biên. Pinch-to-zoom quanh tâm hai ngón tay, có giới hạn tỷ lệ. Ngoài ra có nút phóng to, thu nhỏ và Reset View.
- Hit-testing chính xác sau pan/zoom: ghế chứa điểm chạm luôn được ưu tiên.
- Bộ lọc kết hợp: chọn nhiều loại ghế (Thường, VIP, Đôi) và công tắc "Còn trống".
  - Ghế không khớp được làm mờ 30%.
  - Dòng điều kiện đang lọc có nút "Xoá".
  - Khi không có ghế nào khớp, sơ đồ hiện thông báo "Không có ghế phù hợp" kèm nút "Xoá bộ lọc".
- Chú thích:
  - Màn dọc có một hàng trạng thái rút gọn dưới sơ đồ.
  - Màn ngang có cùng hàng trạng thái ở dưới minimap; hàng này chỉ hiện ở toàn cảnh hoặc khi thu nhỏ rộng hơn toàn cảnh.
  - Chạm hàng trạng thái ở cả hai hướng đều mở chú giải đầy đủ.
  - Nút (i) mở popover gồm hai nhóm: Loại ghế (kèm giá) và Trạng thái.
- Khi zoom làm đường màn hình ra khỏi viewport, nhãn chỉ hướng "Màn hình" xuất hiện ở mép trên. Chạm nhãn đưa đường màn hình trở lại mà không đổi tỷ lệ hoặc lựa chọn.
- Reset View có animation lò xo và không xoá bộ lọc hay danh sách ghế đã chọn.
- Bottom Sheet (màn dọc) hiển thị ghế đã chọn, tổng tiền, định vị và xoá từng ghế.
  - Khi thu gọn: cao 120dp.
  - Khi mở rộng: tối đa 60% màn hình, nên không bao giờ che kín sơ đồ.
- Lựa chọn và bộ lọc được giữ khi xoay màn hình bằng `SavedStateHandle`. Trạng thái mở/đóng của sheet và inspector cũng được giữ.
- Màn ngang dùng inspector nổi bên phải thay cho Bottom Sheet.
  - Inspector cách mép 16dp, bo góc 28dp, rộng 320dp.
  - Khi thu gọn, inspector thành một viên thuốc "N ghế · tổng tiền".
  - Lý do: màn ngang thấp, nên Bottom Sheet sẽ che gần hết sơ đồ. Panel bên phải giữ sơ đồ luôn nhìn thấy, và hai bề mặt dùng chung một nguồn state.
  - Sơ đồ mở ở chiều rộng dễ đọc: vừa khít bề ngang giữa hai lề (chừa chỗ cho minimap bên trái và nút bên phải), bắt đầu từ màn hình chiếu. Kéo xuống để xem các hàng sau; minimap cho biết đang ở đâu.
  - Nếu thu nhỏ đến mức ghế còn dưới 22dp, chạm lần đầu sẽ phóng tới ghế, chạm lần nữa mới chọn.
- Light và dark mode theo cài đặt hệ thống. Mọi màu lấy từ token theo vai trò.
- TalkBack đọc từng ghế qua `ExploreByTouchHelper`: mã ghế, loại, trạng thái, giá, đang chọn hay không.

### Dữ liệu mẫu

Khu ghế đôi được đặt là đã bán hết (đã đặt hoặc bị khoá). Vì vậy khi chọn bộ lọc "Đôi" và bật "Còn trống", sơ đồ không còn ghế nào khớp, và thông báo "Không có ghế phù hợp" sẽ hiện ra để có thể minh hoạ trong video. Kiểm thử `CinemaLayoutGeneratorTest` và `MainActivityUiTest` khẳng định tổ hợp này ra 0 ghế.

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
├── MainActivity.kt                 Điều phối UI: bộ lọc, sheet/inspector, chú thích
├── model/
│   ├── CinemaModels.kt             Model, trạng thái, loại ghế và bộ lọc kết hợp
│   ├── CinemaLayoutGenerator.kt    Sinh mock data và hình học 182 ghế
│   ├── CoordinateMath.kt           Phép đổi tọa độ và focal zoom thuần
│   ├── SeatHitTester.kt            Hit-test thuần trong world coordinates
│   ├── SeatGuidance.kt             Gợi ý cặp ghế liền nhau
│   └── PriceFormat.kt              Định dạng giá "90.000 đ"
└── ui/
    ├── CinemaViewModel.kt          Nguồn trạng thái thống nhất (StateFlow + SavedStateHandle)
    ├── CinemaMapView.kt            Canvas, gesture, hit-testing, motion, TalkBack
    ├── SeatRenderer.kt             Vẽ ghế dùng chung cho sơ đồ, chú thích và danh sách
    ├── LucidePaths.kt              Path data icon Lucide dùng trong Canvas
    ├── SeatLegendView.kt           Chú thích (hàng rút gọn và popover)
    ├── SeatSwatchView.kt           Mẫu ghế nhỏ trong danh sách đã chọn
    └── SelectionPresentation.kt    Dữ liệu hiển thị của sheet/inspector
```

`CinemaViewModel` là nguồn dữ liệu thống nhất cho lựa chọn và bộ lọc. `CinemaMapView` chỉ nhận state để vẽ và phát sự kiện ghế được chạm. Bottom Sheet (dọc) và inspector (ngang) đọc cùng state, vì vậy thao tác từ Canvas và từ danh sách được đồng bộ hai chiều.

Giao diện dùng token trong `res/values/colors.xml`, `dimens.xml` và `styles.xml`. Nguyên tắc thiết kế nằm trong `design-system/themes/quiet-canvas-android.md`:

- 90% màu trung tính và một màu nhấn.
- Lưới 4dp, bo góc theo cỡ thành phần.
- Font Geist, icon Lucide.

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

Công thức giữ nguyên điểm world nằm dưới tâm hai ngón tay trước và sau khi zoom. Nút phóng to/thu nhỏ dùng cùng công thức, với tâm là giữa vùng sơ đồ đang nhìn thấy.

Pan bị giới hạn trong vùng nhìn thấy. Vùng này là kích thước view trừ phần bị sheet hoặc inspector che (`setViewportInsets`), nên sơ đồ không thể bị kéo ra khỏi màn hình.

## Hit-testing

Điểm chạm được đổi từ screen coordinates về world coordinates rồi đưa vào `SeatHitTester`:

1. Nếu có ghế chứa điểm chạm, chọn ghế đó (không dùng dung sai). Vì vậy chạm sát mép một ghế không bao giờ chọn nhầm ghế bên cạnh.
2. Nếu điểm chạm rơi vào khe giữa các ghế, chọn ghế gần nhất. Dung sai được giới hạn tối đa bằng nửa khe giữa hai ghế:

```text
worldTolerance = min(touchSlopPx / scale, SEAT_GAP / 2)
```

Ghế được chọn ở `onSingleTapUp` và tắt nhận diện double-tap. Nhờ vậy hai lần chạm nhanh lên hai ghế liền nhau đều được ghi nhận.

Vì sơ đồ chỉ có 182 đối tượng, duyệt tuyến tính vẫn phản hồi nhanh và tránh độ phức tạp không cần thiết của spatial index.

## Quy tắc lọc

```text
ghế khớp = (tập loại rỗng HOẶC loại ghế ∈ tập loại) VÀ (không bật "Còn trống" HOẶC ghế đang trống)
```

- Các loại ghế được chọn kết hợp với nhau bằng HOẶC. Ví dụ chọn "Thường" và "VIP" sẽ hiện cả hai loại.
- Công tắc "Còn trống" kết hợp với phần loại ghế bằng VÀ.
- Lọc không xoá lựa chọn. Ghế đã chọn nhưng không khớp bộ lọc vẫn nằm trong danh sách và được làm mờ.
- "Xoá" ở dòng điều kiện lọc, hoặc "Xoá bộ lọc" ở thông báo không có kết quả, sẽ đưa bộ lọc về rỗng.

## Quản lý trạng thái

- `StateFlow<CinemaUiState>` cung cấp state cho Activity.
- `SavedStateHandle` giữ `selectedIds`, tập loại ghế đang lọc và `availableOnly` qua configuration change và process recreation.
- Trạng thái mở/thu gọn của sheet và inspector được lưu trong `onSaveInstanceState`.
- Transform của Canvas là view state cục bộ, được lưu qua activity recreation và khôi phục sau khi
  viewport sẵn sàng; đổi theme không làm mất scale/offset hiện tại.
- Layout dọc và ngang dùng id khác nhau khi loại view khác nhau. Trước đây hai layout dùng chung id cho `HorizontalScrollView` và `FrameLayout`, gây crash `ClassCastException` khi xoay từ ngang sang dọc.
- Reset View chỉ thay đổi transform, không xoá lựa chọn hoặc bộ lọc.

## Tối ưu hiệu năng

- Không cấp phát object trong `onDraw()`:
  - `Paint`, `Path`, `RectF`, `Matrix`, `Typeface` và các animator được tạo một lần.
  - Path icon Lucide được parse một lần bằng `PathParser` rồi scale sẵn.
  - Lint không báo `DrawAllocation`.
- Không gọi `VectorDrawable.draw` cho từng ghế; mọi ghế vẽ bằng `SeatRenderer` với path dựng sẵn.
- Chuỗi trong Canvas ("Màn hình", "Khu VIP", "Khu ghế đôi") đọc từ `strings.xml` một lần khi khởi tạo.
- Chỉ gọi `invalidate()` khi transform, state hoặc animation thay đổi.
- Hình học world của từng ghế được lưu sẵn thay vì tính lại mỗi frame.
- Pan/zoom bị giới hạn để tránh transform không hợp lệ.
- Animation:
  - Camera (reset, zoom, định vị ghế) dùng `SpringAnimation` không nảy và bị huỷ ngay khi người dùng chạm.
  - Lọc mờ dần trong 180ms, chọn/bỏ chọn crossfade 120ms, ghế đang chạm thu về 0.94.
  - Tất cả bị bỏ qua khi hệ thống tắt animation (`areAnimatorsEnabled()`).

## Kiểm thử

Chạy:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

Quality gate kiểm tra:

- `worldToScreen()` và `screenToWorld()` là hai phép nghịch đảo; world coordinate dưới focal point không đổi sau zoom.
- Hit-test:
  - Chạm sát mép phải/dưới vẫn chọn đúng ghế đó.
  - Chạm vào khe chọn ghế gần nhất; chạm vào lối đi không chọn ghế nào.
  - Đúng sau nhiều cặp pan/zoom.
- Hai lần chạm nhanh lên hai ghế liền nhau chọn đủ cả hai (Robolectric).
- Mock data có đúng 182 ID duy nhất, đủ loại ghế và trạng thái, hình học nằm trong world.
- Logic lọc kết hợp và tổ hợp "Đôi + Còn trống" ra 0 ghế.
- Lựa chọn và bộ lọc khôi phục từ `SavedStateHandle`.
- Xoay:
  - Dọc → ngang và ngang → dọc → ngang không crash.
  - Giữ ghế đã chọn, bộ lọc và trạng thái sheet/inspector.
- Reset View về toàn cảnh mà không xoá bộ lọc hay lựa chọn.
- Sheet mở rộng tối đa 60% chiều cao.
- Screenshot regression dọc, ngang, sáng/tối, sheet mở và thông báo không có kết quả (Roborazzi).
- Android lint, JaCoCo coverage và APK assembly.

Xem chiến lược và các lệnh chi tiết tại `docs/testing.md`. Skill kiểm chứng riêng của dự án nằm tại `.agents/skills/android-midterm-quality`.

Checklist kiểm thử thủ công:

- [ ] Pan theo mọi hướng và không kéo sơ đồ hoàn toàn ra khỏi viewport.
- [ ] Zoom tại giữa và bốn góc màn hình.
- [ ] Chọn đúng ghế sau nhiều lần pan/zoom, kể cả chạm sát mép ghế.
- [ ] Chạm ghế đã đặt/khoá không làm thay đổi lựa chọn.
- [ ] Bộ lọc không xoá lựa chọn; "Đôi + Còn trống" hiện "Không có ghế phù hợp".
- [ ] Reset View không xoá bộ lọc hoặc lựa chọn.
- [ ] Xoá ghế từ sheet/inspector cập nhật Canvas ngay.
- [ ] Chạm mục trong danh sách định vị đúng ghế (có vòng sáng).
- [ ] Xoay dọc/ngang nhiều lần không làm mất lựa chọn hoặc bộ lọc.
- [ ] Kiểm tra text scale lớn, dark mode và TalkBack.

## Video minh họa

Cập nhật đường dẫn video 1–5 phút trước khi nộp. Video cần thể hiện: pan, pinch-to-zoom, chọn/bỏ chọn, bộ lọc (kể cả "Đôi + Còn trống" ra không có kết quả), Bottom Sheet, đồng bộ hai chiều, Reset View và giữ trạng thái khi xoay màn hình.

Link video:

## Nhật ký sử dụng AI Agent

| Công cụ | Nhiệm vụ | Kết quả được sử dụng | Kiểm tra và điều chỉnh |
|---|---|---|---|
| OpenAI Codex | Phân tích đề và thang điểm | Chọn sơ đồ rạp phim, 182 đối tượng và thứ tự triển khai theo rủi ro | Đối chiếu lại toàn bộ checklist và chọn 182 để thỏa cả yêu cầu 50–250 lẫn rubric 150–250 |
| OpenAI Codex | Đề xuất kiến trúc | Custom View/Canvas, ViewModel/StateFlow, world coordinates và Bottom Sheet | Tách model, state và renderer thành các package riêng |
| OpenAI Codex | Sinh và chỉnh sửa mã nguồn | Canvas, gesture, hit-testing, filter, Bottom Sheet và state restoration | Build bằng Android SDK trên Windows; sửa compileSdk và dependency theo kết quả build |
| OpenAI Codex | Viết kiểm thử | Kiểm thử phép đổi tọa độ, focal zoom và mock data | Chạy `testDebugUnitTest`; tất cả kiểm thử phải pass trước khi nộp |
| OpenAI Codex | Giao diện bước 1–4 | `SeatRenderer`, lớp nền phòng chiếu, legend theo hướng màn hình, chip lọc + thông báo không có kết quả | |
| OpenAI Codex | Hoàn thiện chuyển theme và phân cấp Canvas | Snapshot crossfade khi đổi sáng/tối; giữ camera/filter/lựa chọn; minimap có viền+bóng nhẹ; ghế đã bán chìm hơn, ghế chọn có vòng nhấn; nhãn hướng màn hình khi zoom; nút Tiếp tục chuyển màu 120ms; bổ sung test và golden | |
| OpenAI Codex | Hoàn thiện B1–B3 | Popup chỉ hướng có TalkBack và camera reveal; legend strip thống nhất dọc/ngang; dark palette có kiểm tra WCAG; light cone dark-only; phân lớp phòng, khu ghế và bậc sàn; cập nhật test, golden và tài liệu | |
| Claude (Claude Code) | Sửa lỗi theo `REVIEW_2.md` và hoàn thiện giao diện theo spec, làm song song với Codex | Sửa crash xoay ngang→dọc; hit-test ưu tiên ghế chứa điểm chạm; giữ hai lần chạm nhanh; bộ lọc kết hợp + "Còn trống"; giao diện tối giản (token, Geist, Lucide, sheet/inspector, nút zoom, popover chú thích); motion; TalkBack; cập nhật kiểm thử, README và `THIRD_PARTY_NOTICES.md`. File chính: `CinemaMapView.kt`, `SeatRenderer.kt`, `SeatHitTester.kt`, `MainActivity.kt`, `CinemaModels.kt`, `CinemaViewModel.kt`, layout dọc/ngang, `res/values/*` | |
| Claude (Claude Code) | Icon app, thông báo trong app, đánh số ghế, motion | Icon adaptive tự vẽ (màn hình + ghế, nền đỏ nhung); thay Toast hệ thống bằng thẻ thông báo cùng kiểu thẻ "Không có ghế phù hợp"; đánh số VIP (vương miện góc + số) và ghế đôi theo cặp (K1-2); hiệu ứng vào màn, Bottom Sheet và đổi lọc (không dùng skeleton vì dữ liệu là local). Cập nhật kiểm thử và golden ngang sau khi duyệt diff | |

### Hạn chế của kết quả AI và cách xử lý

- Mã sinh tự động có thể đúng về biên dịch nhưng chưa phản ánh đầy đủ cảm giác gesture trên mọi thiết bị. Cần kiểm thử trên emulator và ít nhất một thiết bị thật nếu có.
- Màu sắc và kích thước vùng chạm cần được kiểm tra trực quan ở chế độ sáng/tối và các mật độ màn hình khác nhau.
- Phần giao diện do Claude làm mới chỉ được kiểm tra trên emulator Pixel 7 (API 35) và bằng Robolectric, chưa kiểm tra trên thiết bị thật, TalkBack thật hay cỡ chữ lớn.
- Dữ liệu ghế đôi được chủ ý đặt là đã bán hết để minh hoạ thông báo không có kết quả. Vì vậy không thể chọn ghế đôi trong bản demo.
- Sinh viên chịu trách nhiệm hiểu công thức transform, luồng trạng thái và từng phần mã được nộp.

## Tài nguyên bên thứ ba

Xem `THIRD_PARTY_NOTICES.md`: Material Components và AndroidX (Apache 2.0), font Geist (SIL OFL 1.1), icon Lucide (ISC, một phần MIT từ Feather). Không dùng font hay icon của Apple.
