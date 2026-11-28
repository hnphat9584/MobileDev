# Ví dụ: brief "website không khí phim sa mạc sử thi" → subtask

Ví dụ này minh hoạ đầu ra của Master prompt (pha P1–P4) cho một brief theme phim. Các giá trị ở đây là **gợi ý khởi đầu**: agent vẫn phải tự nghiên cứu, kiểm tra tương phản và chụp specimen.

## P1 · brief.md (rút gọn)

- **Sản phẩm:** landing page cho một tour trải nghiệm sa mạc 5 ngày. Web, desktop + mobile.
- **Mục tiêu người dùng:** hiểu tour là gì → xem lịch trình → đặt chỗ.
- **Mood nên:** rộng, khô, nặng, im lặng, cổ xưa.
- **Mood tránh:** neon, sci-fi bóng bẩy, vui nhộn, rối mắt.
- **Ràng buộc:** LCP < 2.5s, WCAG AA, `prefers-reduced-motion`.
- **Bản quyền:** lấy cảm hứng không khí phim sa mạc sử thi. **Không** dùng tên phim, logo, ảnh still, font tiêu đề của phim, sinh vật/biểu tượng đặc trưng. Tên theme: **Epic Desert**.

## P2 · moodboard.md (từ vựng trích ra)

Nguồn tham chiếu nên tìm (agent điền link thật): ảnh phong cảnh sa mạc CC0 (Unsplash/Pexels: "dunes aerial", "desert haze"), kiến trúc brutalist/đá nguyên khối, typography poster Thuỵ Sĩ, site du lịch cao cấp trên Awwwards/Godly (từ khoá "desert", "expedition", "monolith").

| Trục | Giá trị |
|---|---|
| Màu | Cát sáng 70%, đá sẫm 20%, bụi trung gian 9%, cam nung 1 điểm nhấn |
| Ánh sáng | Nắng gắt từ trên cao, tương phản cao, bóng cứng; không glow |
| Chất liệu | Grain mịn 3–4% trên nền; ảnh hơi mờ hơi nóng (haze) |
| Typography | Sans rộng, nặng cho tiêu đề, như chữ khắc vào đá; sans trung tính cho đoạn văn. Viết thường kiểu câu |
| Hình khối | Góc vuông (bo 0–2px), đường ngang dài, khung ảnh siêu rộng ~2.39:1 |
| Không gian | Rất thưa, một tiêu điểm mỗi viewport, chữ nhỏ trên ảnh lớn |
| Chuyển động | Chậm và nặng (600–900ms), không bounce. Chỉ một khoảnh khắc được dàn dựng: đường chân trời hiện ra lúc tải trang |

**Tuyên ngôn (rút gọn):** "Epic Desert" là quy mô và sự im lặng. Khoảng trống chiếm phần lớn, con người và chữ nhỏ trước phong cảnh. Màu lấy từ bụi, đá bazan và một vệt nước ốc đảo hiếm hoi. Mọi đường nét nằm ngang như đường chân trời. Không có gì thừa: một yếu tố lớn, phần còn lại lùi lại.

**Ảnh mục tiêu:** một poster tĩnh dựng bằng `canvas-design` (đường chân trời, khối bazan, chữ tiêu đề lớn, không ảnh phim) được lưu ở `design/shots/00_target_poster.png`.

## P3 · theme.md (giá trị khởi đầu)

**Núm vặn:** nền tông trung bình (bụi) cho phần thân, bazan cho hero/footer; bo góc 0 cho ảnh và khối; có grain; gradient chỉ cho lớp haze trên ảnh; chữ viết thường; motion chậm; 2 họ font.

**Điểm táo bạo duy nhất:** chữ tiêu đề hero cực lớn, đặt *trên* đường chân trời của ảnh như một khối đá. Mọi thứ khác đều yên.

**Soát bẫy mặc định (02_FOUNDATIONS §8), những gì đã đổi:**
- Bản đầu dùng nền kem #EDE3D1 + nhấn cam nung #B4501E, trùng cụm bẫy 1. Đã đổi sang nền bụi tông trung bình #D9CDB8 + nhấn xanh nước ốc đảo #1F5F5B. Lý do: ốc đảo là thứ hiếm và quý nhất trong sa mạc, nên hợp làm màu nhấn duy nhất.
- Bản đầu in hoa giãn chữ cho display và overline, và đánh số "01 /" ở mọi section, trùng cụm bẫy 5. Đã đổi sang chữ viết thường; chỉ section Lịch trình được đánh số (Ngày 1–5), vì đó thật sự là một chuỗi.
- Bản đầu nối meta ở hero bằng dấu chấm giữa ("5 ngày · 12 người · từ…"). Đã đổi thành ba cặp số + nhãn xếp cột.
- Bản đầu cho mọi section fade-trượt-lên khi cuộn. Đã đổi thành một khoảnh khắc duy nhất lúc tải trang.
- Giữ lại có chủ đích: đường kẻ mảnh và bo góc 0 (gần cụm bẫy 3). Lý do: đường chân trời *là* chủ đề, và chỉ có một đường, không phải lưới kẻ kiểu báo giấy.

| Token | Giá trị |
|---|---|
| `bg` | #D9CDB8 (bụi) · section tối #2B2A28 (bazan) |
| `surface_sunken` | #CFC2AB |
| `border_subtle` / `border_default` | #C6B89F / #8F8270 |
| `text_primary` / `text_secondary` | #231E18 (10.5:1) / #4A4136 (6.4:1). Trên bazan: #E6DCCB (10.6:1) / #A9A08F (5.5:1) |
| `accent` / `on_accent` | #1F5F5B (ốc đảo; 4.7:1 trên nền bụi) / #FFFFFF (7.4:1). Trên bazan: #6FB3A8 (5.9:1) |
| `texture` | noise đơn sắc, opacity 0.035, tự tạo bằng SVG/canvas |
| Font | `display`: một sans rộng và nặng có license OFL (vd. Unbounded, Syne), viết thường, letter-spacing âm nhẹ · `body`: một sans trung tính OFL có tiếng Việt. Agent chọn cuối cùng ở P3 và ghi lý do |
| Thang chữ | display clamp(48px, 9vw, 128px)/1.0 · title 32/1.2 · body 18/1.6 (≤ 70 ký tự/dòng) · body_small 15/1.5 |
| Lưới | 12 cột, gutter 24px, `container_max` 1280px, lưới cơ sở 8px, `section_gap` 160px (desktop) / 96px (mobile) |
| Bo | 0 cho ảnh/khối; `radius_full` cho nút |
| Độ nổi | level_1 = nền + viền 1px `border_default`, không bóng |
| Motion | Khoảnh khắc duy nhất: đường chân trời vẽ từ trái sang phải 900ms, sau đó tiêu đề hiện (opacity) 600ms, cubic-bezier(0.16,1,0.3,1) · phản hồi: hover/nhấn nút 200ms · không reveal theo cuộn, không parallax |

## P4 · layout_plan.md (rút gọn)

**Phần tử xuyên suốt:** một đường chân trời mảnh (1px `border_default`) chạy ngang ở cùng độ cao tương đối trong mọi section. Không có nhãn hay số thứ tự section.

**Nhịp:** tối (thưa) → sáng (vừa) → sáng (dày) → tối (thưa) → sáng (vừa) → tối (footer).

| # | Section | Hero | Mật độ | 3 tiêu điểm |
|---|---|---|---|---|
| 1 | Hero | Ảnh cồn cát full-bleed 100vh, chữ `display` 2 dòng | Thưa, nền tối | Tên tour → một dòng giá trị → nút "Đặt chỗ" |
| 2 | Tuyên ngôn | Một câu chữ `title` lớn, căn trái cột 2–8 | Rất thưa | Câu → ảnh siêu rộng 2.39:1 bên dưới |
| 3 | Lịch trình 5 ngày | Dải ngang cuộn theo ngày, mỗi ngày ảnh + 2 dòng | Dày | Ngày → tên chặng → chi tiết |
| 4 | Trải nghiệm | Ảnh lớn chồng lên ranh giới sáng/tối, 3 khối chữ không khung | Thưa, chuyển sang tối | Ảnh → 3 tiêu đề → mô tả |
| 5 | Giá + đặt chỗ | Bảng 2 gói, không card, phân cách bằng khoảng trắng; sticky CTA trên mobile | Vừa | Gói → giá → nút |
| 6 | Footer | Đường chân trời + liên hệ | Thưa, tối | – |

Wireframe hero (expanded):
```
┌──────────────────────────────────────────────┐
│ LOGO TOUR                     Lịch trình  Đặt│  ← chrome, trong suốt trên ảnh
│                                              │
│            [ ảnh cồn cát full-bleed ]        │
│                                              │
│ Vượt qua                                     │  ← display, nằm trên chân trời
│ biển cát                                     │
│ ──────────────────────────────── chân trời ──│
│ 5        12        24 tr                     │
│ ngày     người     từ           (Đặt chỗ)    │
└──────────────────────────────────────────────┘
```

## Danh sách subtask

| # | Subtask | Phụ thuộc | Tiêu chí đạt riêng |
|---|---|---|---|
| 0 | Specimen + token CSS + grain | – | Tương phản AA mọi cặp chữ/nền; grain không làm mờ chữ |
| 1 | Chrome (nav + footer) + nút + đường chân trời | 0 | Nav trong suốt trên hero, đặc khi cuộn; nút 48px; chân trời cùng độ cao ở mọi breakpoint |
| 2 | Hero | 1 | Chữ display không tràn ở 360px; LCP ảnh < 2.5s (AVIF, `fetchpriority`) |
| 3 | Tuyên ngôn + ảnh siêu rộng | 1 | Khoảng trắng ≥ `section_gap`; ảnh đúng 2.39:1 |
| 4 | Lịch trình | 1 | Cuộn ngang bằng bàn phím được; snap theo ngày; mobile thành danh sách dọc |
| 5 | Trải nghiệm | 3 | Ảnh chồng ranh giới đúng; không khung quanh khối chữ |
| 6 | Giá + đặt chỗ | 1 | Một nút accent mỗi viewport; sticky CTA không che nội dung |
| 7 | Motion: khoảnh khắc tải trang + phản hồi | 2–6 | Chỉ một chuỗi không do người dùng kích hoạt; tắt hết khi reduced motion; chỉ animate transform/opacity |
| 8 | QA tổng | tất cả | Theo 03_PROMPTS.md §4 |

Mỗi dòng trên đem vào **Subtask prompt** (03_PROMPTS.md §2), kèm `theme.md`, `layout_plan.md` và handoff của các subtask trước.
