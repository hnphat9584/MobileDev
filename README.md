<p align="center">
  <img src="docs/images/app-icon.png" width="88" alt="Biểu tượng ứng dụng" />
</p>

<h1 align="center">Cinema Spatial Map</h1>

<p align="center">
  Sơ đồ phòng chiếu tương tác cho phim <b>Phi vụ bến cảng</b>: 182 ghế vẽ trên một Canvas duy nhất,<br/>
  kéo, chụm để phóng to, chạm để chọn ghế, lọc và xem tổng tiền trong Bottom Sheet.
</p>

<p align="center">
  <img alt="Android 8.0+ (API 26)" src="https://img.shields.io/badge/Android-API%2026%2B-3d3a35?style=flat-square" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-XML%20Views-3d3a35?style=flat-square" />
  <img alt="Một Canvas, 182 ghế" src="https://img.shields.io/badge/Canvas-182%20gh%E1%BA%BF-9E2A2B?style=flat-square" />
  <img alt="Dữ liệu giả lập" src="https://img.shields.io/badge/D%E1%BB%AF%20li%E1%BB%87u-mock-3d3a35?style=flat-square" />
</p>

<p align="center">
  <a href="#ảnh-chụp-màn-hình">Ảnh chụp</a> ·
  <a href="#video-minh-họa">Video</a> ·
  <a href="#chức-năng">Chức năng</a> ·
  <a href="#cài-đặt-và-chạy">Cài đặt</a> ·
  <a href="#kiến-trúc-mã-nguồn">Kiến trúc</a> ·
  <a href="#kiểm-thử">Kiểm thử</a> ·
  <a href="#nhật-ký-sử-dụng-ai-agent">Nhật ký AI</a>
</p>

---

| | |
|---|---|
| Sinh viên | `Huỳnh Nguyên Phát` · MSSV `24120005` |
| Học phần | Phát triển phần mềm cho thiết bị di động, đề thi giữa kỳ CNTN2024 |
| Đề tài | Số 2: Sơ đồ phòng chiếu rạp phim (Interactive Spatial Map) |
| Repository | https://github.com/hnphat9584/MobileDev |
| Video demo | https://drive.google.com/file/d/1Cabr7MmNhxNvCTlcoiVp_35UmxHUjfQ7/view?usp=sharing |

## Ảnh chụp màn hình

Chụp trên emulator Pixel 7 (1080×2400) từ bản debug hiện tại.

<table>
  <tr>
    <td align="center"><img src="docs/images/portrait-light.png" width="200" alt="Toàn cảnh phòng chiếu, màn dọc, giao diện sáng" /></td>
    <td align="center"><img src="docs/images/portrait-sheet.png" width="200" alt="Bottom Sheet mở rộng với ba ghế đã chọn" /></td>
    <td align="center"><img src="docs/images/filter-empty.png" width="200" alt="Bộ lọc Đôi và Còn trống không có ghế phù hợp" /></td>
    <td align="center"><img src="docs/images/portrait-dark-zoom.png" width="200" alt="Giao diện tối khi phóng to, có minimap và nhãn Màn hình" /></td>
  </tr>
  <tr>
    <td align="center"><sub>Toàn cảnh và chú thích</sub></td>
    <td align="center"><sub>Bottom Sheet mở rộng</sub></td>
    <td align="center"><sub>Lọc không có kết quả</sub></td>
    <td align="center"><sub>Giao diện tối, phóng to</sub></td>
  </tr>
</table>

<p align="center">
  <img src="docs/images/landscape.png" width="820" alt="Màn ngang với minimap, chú thích và inspector thu gọn thành viên thuốc" /><br/>
  <sub>Màn ngang: minimap và chú thích bên trái, inspector thu gọn thành viên thuốc "3 ghế · 350.000 đ" bên phải</sub>
</p>

## Video minh họa

> **Link video:** https://drive.google.com/file/d/1Cabr7MmNhxNvCTlcoiVp_35UmxHUjfQ7/view?usp=sharing

Video (1 đến 5 phút) thể hiện: Pan, Pinch-to-Zoom, chọn và bỏ chọn ghế, bộ lọc (kể cả "Đôi + Còn trống" không có kết quả), Bottom Sheet, đồng bộ hai chiều, Reset View và giữ trạng thái khi xoay màn hình.

## Chức năng

Bảng dưới đối chiếu chức năng với các mục chấm điểm trong đề.

| Mục trong đề | Ứng dụng làm gì |
|---|---|
| Canvas, bố cục | 182 ghế (75 thường, 75 VIP, 32 ghế đôi) trên một `CinemaMapView`, chia ba khu có nhãn, lối đi dọc và màn hình chiếu. Không có View riêng cho từng ghế. |
| Trạng thái ghế | Trống, đang chọn, đã đặt, bị khoá. Phân biệt bằng hình dạng và icon, không chỉ bằng màu (xem [Ký hiệu ghế](#ký-hiệu-ghế)). |
| Pan | Kéo một ngón tay, có giới hạn biên nên sơ đồ không bị kéo hẳn ra khỏi màn hình. |
| Pinch-to-Zoom | Phóng to và thu nhỏ quanh tâm hai ngón tay, tỷ lệ giới hạn từ 0,82 đến 4,2 lần mức vừa khít. Có thêm nút phóng to và thu nhỏ. |
| Hit-testing | Đổi điểm chạm từ toạ độ màn hình sang toạ độ bản đồ, nên đúng sau mọi lần pan và zoom. Ghế chứa điểm chạm luôn được ưu tiên. |
| Chọn, bỏ chọn | Chạm ghế trống để chọn (tô màu nhấn và dấu tick), chạm lại để bỏ chọn. Ghế đã đặt hoặc bị khoá không đổi trạng thái và hiện thẻ thông báo. |
| Bảng chú thích | Hàng chú thích rút gọn dưới sơ đồ; nút (i) mở popover gồm Loại ghế (kèm giá) và Trạng thái. |
| Bộ lọc | Chọn nhiều loại ghế (Thường, VIP, Đôi) kết hợp công tắc "Còn trống". Ghế không khớp bị làm mờ, dòng điều kiện có nút "Xoá", không có kết quả thì hiện "Không có ghế phù hợp". |
| Reset View | Đưa sơ đồ về toàn cảnh bằng animation lò xo, không xoá bộ lọc hay ghế đã chọn. |
| Bottom Sheet | Thu gọn: số ghế, mã ghế và tổng tiền. Mở rộng (tối đa 60% chiều cao): danh sách cuộn được, chạm một mục để định vị ghế trên Canvas, nút xoá từng ghế. |
| Đồng bộ hai chiều | Canvas, bộ lọc và Bottom Sheet đọc chung một `CinemaViewModel`, nên thao tác ở bên nào cũng cập nhật bên kia ngay. |
| Xoay màn hình | Giữ ghế đã chọn, bộ lọc, trạng thái sheet và góc nhìn. Màn ngang dùng inspector nổi bên phải thay cho Bottom Sheet. |

Ngoài yêu cầu của đề:

- Nút mặt trời/mặt trăng ở header chuyển giao diện sáng và tối. Ứng dụng theo cài đặt hệ thống cho tới lần chạm đầu tiên, sau đó nhớ lựa chọn cho lần mở sau.
- Nút "Gợi ý 2 ghế" chọn một cặp ghế trống liền nhau.
- Minimap cho biết vùng đang xem khi một phần phòng nằm ngoài màn hình. Nhãn "Màn hình" hiện ở mép trên khi màn chiếu bị cuộn khuất; chạm nhãn để đưa màn chiếu trở lại mà không đổi tỷ lệ.
- TalkBack đọc từng ghế (mã, loại, trạng thái, giá) qua `ExploreByTouchHelper`.

### Ký hiệu ghế

| Ký hiệu | Ý nghĩa |
|---|---|
| Ô vuông viền xám | Ghế thường, 90.000 đ |
| Viền đậm, icon vương miện | Ghế VIP, 130.000 đ. Khi phóng to, vương miện nằm ở góc và số ghế ở giữa (F3). |
| Viên thuốc có vạch chia | Ghế đôi, 220.000 đ, đánh số theo cặp (K1-2 … N15-16) |
| Màu nhấn và dấu tick | Đang chọn |
| Nền xám và dấu X | Đã đặt |
| Viền đứt nét và ổ khoá | Bị khoá |

> [!NOTE]
> Khu ghế đôi được chủ ý đặt là đã bán hết (đã đặt hoặc bị khoá) để minh hoạ trạng thái không có kết quả: chọn "Đôi" và bật "Còn trống" sẽ ra 0 ghế. Vì vậy trong bản demo không chọn được ghế đôi. `CinemaLayoutGeneratorTest` và `MainActivityUiTest` khẳng định tổ hợp này ra 0 ghế.

## Cài đặt và chạy

**Yêu cầu:** Windows 10/11, Android Studio có JBR 17 trở lên, Android SDK Platform 37 và Build Tools 36.0.0. Thiết bị hoặc emulator Android 8.0 (API 26) trở lên.

**Bằng Android Studio:** mở thư mục dự án, chờ Gradle Sync xong, chọn thiết bị rồi chạy cấu hình `app`.

**Bằng PowerShell** tại thư mục dự án. Nếu máy chưa có `JAVA_HOME`, dòng đầu trỏ nó tới JDK đi kèm Android Studio (chỉ có hiệu lực trong cửa sổ PowerShell đó):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug
```

APK debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Cài lên thiết bị đang kết nối:

```powershell
.\gradlew.bat installDebug
```

## Kiến trúc mã nguồn

```mermaid
flowchart LR
    Gen["CinemaLayoutGenerator<br/>182 ghế mock"] --> VM
    VM["CinemaViewModel<br/>StateFlow + SavedStateHandle"] -->|CinemaUiState| Map["CinemaMapView<br/>Canvas"]
    VM -->|CinemaUiState| Sheet["Bottom Sheet / inspector"]
    VM -->|CinemaUiState| Filter["Thanh lọc"]
    Map -->|chạm ghế| VM
    Sheet -->|xoá, định vị| VM
    Filter -->|đổi bộ lọc| VM
```

```text
app/src/main/java/com/example/cinemamap/
├── MainActivity.kt                 Điều phối UI: bộ lọc, sheet/inspector, chú thích
├── model/
│   ├── CinemaModels.kt             Model, trạng thái, loại ghế và bộ lọc kết hợp
│   ├── CinemaLayoutGenerator.kt    Sinh mock data và hình học 182 ghế
│   ├── CoordinateMath.kt           Phép đổi toạ độ và focal zoom thuần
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
    ├── SelectionPresentation.kt    Dữ liệu hiển thị của sheet/inspector
    ├── FilterAlpha.kt              Độ mờ của ghế không khớp bộ lọc
    ├── ThemePreference.kt          Lưu lựa chọn sáng/tối
    └── ThemeSwitchSnapshot.kt      Crossfade khi đổi giao diện
```

`CinemaViewModel` là nguồn dữ liệu thống nhất cho lựa chọn và bộ lọc. `CinemaMapView` chỉ nhận state để vẽ và phát sự kiện ghế được chạm. Bottom Sheet (dọc) và inspector (ngang) đọc cùng state, vì vậy thao tác từ Canvas và từ danh sách được đồng bộ hai chiều.

Giao diện dùng token trong `res/values/colors.xml`, `dimens.xml` và `styles.xml`: phần lớn là màu trung tính ấm với một màu nhấn đỏ nhung, lưới 4dp, font Geist và icon Lucide.

## Tổ chức dữ liệu

Mỗi `Seat` có:

- ID, hàng, số ghế và khu vực.
- Loại `STANDARD`, `VIP` hoặc `COUPLE`.
- Trạng thái gốc `AVAILABLE`, `BOOKED` hoặc `LOCKED`.
- `WorldRect` mô tả hình học trong hệ toạ độ bản đồ.

Trạng thái đang chọn không ghi đè trạng thái gốc mà được quản lý bằng `Set<String> selectedIds`. Nhờ đó, bỏ chọn luôn trả ghế về đúng trạng thái ban đầu và không tạo phần tử trùng.

## Chuyển đổi toạ độ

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

Công thức giữ nguyên điểm world nằm dưới tâm hai ngón tay trước và sau khi zoom. Nút phóng to/thu nhỏ dùng cùng công thức, với tâm là giữa vùng sơ đồ đang nhìn thấy. `minScale` và `maxScale` lần lượt bằng 0,82 và 4,2 lần tỷ lệ vừa khít toàn phòng.

Pan bị giới hạn trong vùng nhìn thấy. Vùng này là kích thước view trừ phần bị sheet hoặc inspector che (`setViewportInsets`), nên sơ đồ không thể bị kéo ra khỏi màn hình.

## Hit-testing

Điểm chạm được đổi từ screen coordinates về world coordinates rồi đưa vào `SeatHitTester`:

1. Nếu có ghế chứa điểm chạm, chọn ghế đó (không dùng dung sai). Vì vậy chạm sát mép một ghế không bao giờ chọn nhầm ghế bên cạnh.
2. Nếu điểm chạm rơi vào khe giữa các ghế, chọn ghế gần nhất. Dung sai được giới hạn tối đa bằng nửa khe giữa hai ghế:

```text
worldTolerance = min(touchSlopPx / scale, SEAT_GAP / 2)
```

Ghế được chọn ở `onSingleTapUp` và tắt nhận diện double-tap, nên hai lần chạm nhanh lên hai ghế liền nhau đều được ghi nhận. Ở màn ngang, nếu thu nhỏ đến mức ghế còn dưới 22dp, chạm lần đầu sẽ phóng tới ghế, chạm lần nữa mới chọn.

Sơ đồ chỉ có 182 đối tượng nên hit-test duyệt tuyến tính qua danh sách ghế.

## Quy tắc lọc

```text
ghế khớp = (tập loại rỗng HOẶC loại ghế ∈ tập loại) VÀ (không bật "Còn trống" HOẶC ghế đang trống)
```

- Các loại ghế được chọn kết hợp với nhau bằng HOẶC. Ví dụ chọn "Thường" và "VIP" sẽ hiện cả hai loại.
- Công tắc "Còn trống" kết hợp với phần loại ghế bằng VÀ.
- Lọc không xoá lựa chọn. Ghế đã chọn nhưng không khớp bộ lọc vẫn nằm trong danh sách và được làm mờ.
- "Xoá" ở dòng điều kiện lọc, hoặc "Xoá bộ lọc" ở thông báo không có kết quả, đưa bộ lọc về rỗng.

## Quản lý trạng thái

- `StateFlow<CinemaUiState>` cung cấp state cho Activity.
- `SavedStateHandle` giữ `selectedIds`, tập loại ghế đang lọc và `availableOnly` qua configuration change và process recreation.
- Trạng thái mở/thu gọn của sheet và inspector được lưu trong `onSaveInstanceState`.
- Transform của Canvas là view state cục bộ, được lưu qua activity recreation và khôi phục sau khi viewport sẵn sàng; đổi theme không làm mất scale/offset hiện tại.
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
- Animation:
  - Camera (reset, zoom, định vị ghế) dùng `SpringAnimation` không nảy và bị huỷ ngay khi người dùng chạm.
  - Lọc mờ dần trong 180ms, chọn/bỏ chọn crossfade 120ms, ghế đang chạm thu về 0.94.
  - Tất cả bị bỏ qua khi hệ thống tắt animation (`areAnimatorsEnabled()`).

## Kiểm thử

Chạy toàn bộ quality gate:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

Script tự tìm JBR của Android Studio và Android SDK mặc định, rồi chạy lần lượt: unit test và UI test Robolectric, screenshot regression (Roborazzi), Android lint, báo cáo coverage JaCoCo, build APK debug và kiểm tra whitespace. Báo cáo được ghi vào `build/verification/verification-report.md`. Thêm `-Connected` để chạy cả test trên thiết bị hoặc emulator đang kết nối.

Có 73 test JVM trong `app/src/test`. Các nhóm chính:

- `worldToScreen()` và `screenToWorld()` là hai phép nghịch đảo; điểm world dưới focal point không đổi sau zoom.
- Hit-test: chạm sát mép phải/dưới vẫn chọn đúng ghế; chạm vào khe chọn ghế gần nhất; chạm vào lối đi không chọn gì; đúng sau nhiều cặp pan/zoom.
- Hai lần chạm nhanh lên hai ghế liền nhau chọn đủ cả hai.
- Mock data có đúng 182 ID duy nhất, đủ loại ghế và trạng thái, hình học nằm trong world.
- Logic lọc kết hợp và tổ hợp "Đôi + Còn trống" ra 0 ghế.
- Lựa chọn và bộ lọc khôi phục từ `SavedStateHandle`.
- Xoay dọc → ngang và ngang → dọc → ngang không crash, giữ ghế đã chọn, bộ lọc và trạng thái sheet/inspector.
- Reset View về toàn cảnh mà không xoá bộ lọc hay lựa chọn; sheet mở rộng tối đa 60% chiều cao.
- Ảnh golden cho màn dọc, ngang, sáng/tối, sheet mở và thông báo không có kết quả.

Chiến lược và lệnh chạy từng gate riêng: [docs/testing.md](docs/testing.md). CI GitHub Actions chạy cùng script: [.github/workflows/android-quality.yml](.github/workflows/android-quality.yml).

**Kết quả lần chạy gần nhất (29/11/2026):**

| Gate | Kết quả |
|---|---|
| Unit và UI test Robolectric | Pass |
| Screenshot regression | Pass |
| Lint | Pass |
| Coverage JaCoCo | Pass |
| Build APK debug | Pass |
| Whitespace | Pass |
| Test trên thiết bị (`-Connected`) | Không chạy lần này |

<details>
<summary>Checklist kiểm thử thủ công</summary>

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

</details>

### Hạn chế đã biết

- Ở màn ngang trên Pixel 7, khi mở inspector, danh sách ghế chỉ hiện khoảng một dòng phía trên nút "Tiếp tục"; phải cuộn để xem các ghế còn lại.
- Giao diện mới chỉ được kiểm tra trên emulator Pixel 7 và bằng Robolectric, chưa thử trên thiết bị thật, TalkBack thật hay cỡ chữ lớn.

## Nhật ký sử dụng AI Agent

| Công cụ | Nhiệm vụ | Kết quả được sử dụng | Kiểm tra và điều chỉnh |
|---|---|---|---|
| OpenAI Codex | Phân tích đề và thang điểm | Chọn sơ đồ rạp phim, 182 đối tượng và thứ tự triển khai theo rủi ro | Đối chiếu lại toàn bộ checklist và chọn 182 để thỏa cả yêu cầu 50–250 lẫn rubric 150–250 |
| OpenAI Codex | Đề xuất kiến trúc | Custom View/Canvas, ViewModel/StateFlow, world coordinates và Bottom Sheet | Tách model, state và renderer thành các package riêng |
| OpenAI Codex | Sinh và chỉnh sửa mã nguồn | Canvas, gesture, hit-testing, filter, Bottom Sheet và state restoration | Build bằng Android SDK trên Windows; sửa compileSdk và dependency theo kết quả build |
| OpenAI Codex | Viết kiểm thử | Kiểm thử phép đổi toạ độ, focal zoom và mock data | Chạy `testDebugUnitTest`; tất cả kiểm thử phải pass trước khi nộp |
| OpenAI Codex | Giao diện bước 1–4 | `SeatRenderer`, lớp nền phòng chiếu, legend theo hướng màn hình, chip lọc + thông báo không có kết quả | Tôi chạy thử trên emulator, so với spec thiết kế và ghi lại các chỗ chưa ổn (màu, legend, chip lọc) để nhờ sửa tiếp ở các bước sau. Sau mỗi bước tôi chạy lại verify.ps1. |
| OpenAI Codex | Hoàn thiện chuyển theme và phân cấp Canvas | Snapshot crossfade khi đổi sáng/tối; giữ camera/filter/lựa chọn; minimap có viền+bóng nhẹ; ghế đã bán chìm hơn, ghế chọn có vòng nhấn; nhãn hướng màn hình khi zoom; nút Tiếp tục chuyển màu 120ms; bổ sung test và golden | Tôi bấm đổi sáng/tối liên tục ở cả màn dọc và ngang, kiểm tra góc nhìn, bộ lọc và ghế đã chọn vẫn giữ nguyên. Tôi duyệt từng ảnh golden mới trước khi chấp nhận. |
| OpenAI Codex | Hoàn thiện B1–B3 | Popup chỉ hướng có TalkBack và camera reveal; legend strip thống nhất dọc/ngang; dark palette có kiểm tra WCAG; light cone dark-only; phân lớp phòng, khu ghế và bậc sàn; cập nhật test, golden và tài liệu | Tôi xem bảng màu tối trên emulator và chọn mức màu nền tối cuối cùng. Tôi kiểm tra nhãn "Màn hình" khi phóng to và chạy lại test tương phản WCAG cùng verify.ps1. |
| Claude (Claude Code) | Sửa lỗi theo bản review lỗi và hoàn thiện giao diện theo spec, làm song song với Codex | Sửa crash xoay ngang→dọc; hit-test ưu tiên ghế chứa điểm chạm; giữ hai lần chạm nhanh; bộ lọc kết hợp + "Còn trống"; giao diện tối giản (token, Geist, Lucide, sheet/inspector, nút zoom, popover chú thích); motion; TalkBack; cập nhật kiểm thử, README và `THIRD_PARTY_NOTICES.md`. File chính: `CinemaMapView.kt`, `SeatRenderer.kt`, `SeatHitTester.kt`, `MainActivity.kt`, `CinemaModels.kt`, `CinemaViewModel.kt`, layout dọc/ngang, `res/values/*` | Khi dùng thử, tôi gặp ba lỗi: crash khi xoay từ ngang sang dọc, chạm sát mép ghế thì chọn nhầm ghế bên cạnh, chạm nhanh hai ghế liền nhau thì chỉ nhận một ghế. Tôi nhờ sửa, sau đó thử lại cả ba trường hợp trên emulator và chạy verify.ps1. Tôi đổi bảng màu tím sang tông ấm vì thấy hợp hơn. |
| Claude (Claude Code) | Icon app, thông báo trong app, đánh số ghế, motion | Icon adaptive tự vẽ (màn hình + ghế, nền đỏ nhung); thay Toast hệ thống bằng thẻ thông báo cùng kiểu thẻ "Không có ghế phù hợp"; đánh số VIP (vương miện góc + số) và ghế đôi theo cặp (K1-2); hiệu ứng vào màn, Bottom Sheet và đổi lọc (không dùng skeleton vì dữ liệu là local). Cập nhật kiểm thử và golden ngang sau khi duyệt diff | Tôi chọn mẫu icon và kiểm tra thẻ thông báo khi chạm ghế đã đặt. Khi dùng thử tôi thấy Bottom Sheet đang mở thì bị thu gọn sau khi xoay ngang rồi xoay dọc lại; tôi nhờ sửa rồi thử lại. Lỗi inspector màn ngang chỉ hiện khoảng một dòng vẫn còn và được ghi ở mục Hạn chế đã biết. |
| Claude (Claude Code) | Trình bày lại README cho GitHub | Bố cục mới (badge, bảng ảnh chụp, bảng chức năng theo mục chấm điểm, sơ đồ Mermaid), ảnh chụp mới trên emulator trong `docs/images/`, sửa mô tả chế độ sáng/tối và mục kiểm thử cho khớp với app | Tôi đọc lại README, tự điền họ tên, MSSV và các link, chạy thử lệnh build (gặp lỗi JAVA_HOME nên bổ sung hướng dẫn) và bỏ các câu thừa. |

### Hạn chế của kết quả AI và cách xử lý

- Mã sinh tự động có thể đúng về biên dịch nhưng chưa phản ánh đầy đủ cảm giác gesture trên mọi thiết bị. Cần kiểm thử trên emulator và ít nhất một thiết bị thật nếu có.
- Màu sắc và kích thước vùng chạm cần được kiểm tra trực quan ở chế độ sáng/tối và các mật độ màn hình khác nhau.
- Phần giao diện do Claude làm mới chỉ được kiểm tra trên emulator Pixel 7 (API 35) và bằng Robolectric, chưa kiểm tra trên thiết bị thật, TalkBack thật hay cỡ chữ lớn.
- Dữ liệu ghế đôi được chủ ý đặt là đã bán hết để minh hoạ thông báo không có kết quả. Vì vậy không thể chọn ghế đôi trong bản demo.
- Sinh viên chịu trách nhiệm hiểu công thức transform, luồng trạng thái và từng phần mã được nộp.

## Giấy phép và tài nguyên bên thứ ba

Mã nguồn của bài làm hiện chưa kèm tệp giấy phép. Tài nguyên bên thứ ba được liệt kê trong [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md): Material Components và AndroidX (Apache 2.0), font Geist (SIL OFL 1.1), icon Lucide (ISC, một phần MIT từ Feather).
