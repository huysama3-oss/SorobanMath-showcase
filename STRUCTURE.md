# Cấu trúc code Soroban Math

Code chia theo **chức năng**: mỗi màn hình / tính năng một package trong
`app/src/main/java/com/nguyenvanhuy/sorobanmath/`.

```
sorobanmath/
├── MainActivity.java        Activity duy nhất: ảnh chào, mở trang chủ, chừa chỗ cho thanh hệ thống
│
├── home/                    Trang chủ
│   └── HomeFragment         Các nút chức năng, hỏi trước khi thoát app
│
├── practice/                Luyện tập (Trang chủ → Luyện tập)
│   ├── ModeFragment         4 thẻ chế độ chơi; bấm thẻ thì sang trang cấp độ (thẻ Tùy chọn hỏi số câu / số phút trước)
│   ├── LevelFragment2       Trang cấp độ: chọn level, phép tính, xem kỷ lục, bật/tắt bàn tính
│   ├── OperatorPicker       Danh sách phép tính co/mở ở trang cấp độ
│   ├── PracticeSettings     Cài đặt đang chọn và hàm dùng chung cho trang cấp độ, màn chơi, kết quả, biểu đồ
│   ├── PlayFragment         Màn chơi, trả lời bằng bàn tính hoặc bàn phím số
│   ├── PracticeAbacus       Số cột của bàn tính theo phép tính của từng câu
│   ├── SummaryFragment      Kết quả (MitoriSummaryFragment: kết quả tính chuỗi)
│   ├── ProgressCard         Dòng đầu trang kết quả: phép và độ khó của ván vừa chơi
│   ├── AnswerFeedback       Hiệu ứng đúng / sai
│   └── HistoryItem          Một câu đã làm (để hiện ở trang kết quả)
│
├── question/                Sinh câu hỏi cho app (dùng chung cho Luyện tập và In phiếu)
│   ├── QuestionMaker        Level 1–4 (theo LevelStages), Tùy chỉnh, Tổng hợp → gọi sinhde/
│   ├── QuestionSetup        Cài đặt sinh câu (phép, level, số chữ số, kỹ năng, các phép của Tổng hợp)
│   ├── Question             Một câu đã sinh, các dạng hiển thị (một dòng, xếp dọc, cho phiếu in)
│   ├── LevelStages          Giai đoạn trong ván của level 1–4, theo số câu đã làm đúng
│   └── LevelRamp            Độ khó tăng dần trong ván Tùy chỉnh "Tất cả kỹ năng"
│
├── sinhde/                  Bộ sinh đề theo kỹ năng soroban (Java thuần, test JUnit)
│   ├── Operation (CauHoi)          Một câu: đề, đáp án, số dư, các số trong đề, lời giải
│   ├── BuocGay, BuocTinh           Lời giải: từng lần gảy hạt; từng bước tính của nhân/chia (tích riêng, chữ số thương)
│   ├── PhepCong, PhepTru, Chuoi    Theo kỹ năng: trực tiếp, bạn nhỏ, bạn lớn, kết hợp (BanTinhAo, KyNang)
│   ├── ChonCot                     Phần chọn cột dùng chung cho PhepCong, PhepTru: cột nào dùng kỹ năng mục tiêu, đặt bạn ưu tiên ở đâu
│   ├── PhepNhan, PhepChia          Theo bẫy: tích riêng 06, số 0, sửa thương… (Bay)
│   ├── MatDo, CheDo                Mật độ kỹ năng trong câu, cách gảy bước nhớ/mượn
│   └── BoDe, HoSoHocSinh, DiemLuyen   Ra bộ đề theo tỉ trọng, theo dõi điểm yếu của học sinh (mỗi bạn / bẫy là một điểm luyện)
│
├── progress/                Quá trình luyện tập (lưu trên máy)
│   ├── StepTracker          Chẩn đoán bước gảy sai từ những gì em gảy trên bàn tính
│   ├── LevelProgress        20 câu gần nhất của một level, tiêu chí thành thạo (đúng ≥ 18, đủ nhanh)
│   ├── PracticeStore        Lưu hồ sơ điểm yếu và tiến độ level (SharedPreferences)
│   └── ProfileCodec         Đổi hồ sơ học sinh thành chuỗi và đọc lại
│
├── abacus/                  Bàn tính
│   ├── AbacusView           Bàn tính gảy được, dùng chung: màn Luyện tập (kiểu practice) và Bàn tính tự do (kiểu board)
│   ├── WavePatternDrawable  Nền hoa văn sóng của thanh bên
│   └── AbacusFragment       Trang Bàn tính tự do (màn ngang, ẩn thanh hệ thống)
│
├── games/                   Mini game
│   ├── GamesFragment        Trang Game (từ trang chủ): Soi Bàn Tính, Cặp Bạn Thân, Flash Anzan
│   ├── pairs/               Cặp Bạn Thân: điền số thiếu trong phép đổi bù 5 (Anh Bạn Nhỏ), bù 10 (Anh Bạn Lớn)
│   │   ├── PairsStartFragment Bật Nhỏ / Lớn / cả hai, xem kỷ lục
│   │   ├── PairsPlayFragment  Ván 20 câu, phím 1–9, màn kết quả
│   │   ├── PairsMaker         Ra câu, hỏi lại câu sai (Java thuần, test JUnit)
│   │   └── PairsStore         Chỉ lưu kỷ lục tốt nhất (SharedPreferences)
│   ├── flash/               Flash Anzan: số chớp lần lượt, cộng nhẩm rồi nhập tổng
│   │   ├── FlashStartFragment Thang bậc Nhật Bản (20 kyu → 8 dan) hoặc Tự chọn (chữ số, số lượng số, thời gian, phép tính)
│   │   ├── FlashPlayFragment  Ván 10 câu: đếm 3-2-1 – "Bắt đầu!", chớp số theo khung hình (Choreographer), bàn phím số, kết quả đỗ/trượt
│   │   ├── FlashLevels        Bảng 28 bậc theo kiểm định Nhật, dừng ở 8 dan (chậm hơn 3 lần/giây) (Java thuần)
│   │   ├── FlashMaker         Ra dãy số bằng sinhde/Chuoi theo kỹ năng của bậc, tránh số lặp (Java thuần, test JUnit)
│   │   └── FlashStore         Điểm tốt nhất từng bậc, lựa chọn lần trước (SharedPreferences)
│   └── soi/                 Soi Bàn Tính: nhìn hạt chọn số, nhìn số chọn bàn tính, hoặc trộn cả hai
│       ├── SoiStartFragment Chọn cách chơi + số cột 1–4, xem kỷ lục
│       ├── SoiPlayFragment  Ván 10 câu, giải thích khi chọn sai, màn kết quả
│       ├── SoiMaker         Ra số và đáp án nhiễu theo lỗi đọc hạt (Java thuần, test JUnit)
│       └── SoiStore         Lựa chọn lần trước, kỷ lục (SharedPreferences)
│
├── scores/                  Kết quả các ván đã chơi, chỉ lưu trên máy
│   └── LocalScores          Lưu và đọc kết quả (SQLite), cho ô kỷ lục và biểu đồ
│
├── chart/                   Biểu đồ tiến bộ (ChartFragment, ProgressChartView)
│
├── guide/                   Hướng dẫn (Trang chủ → Hướng dẫn)
│   ├── GuideFragment        Trang chọn bài: 5 thẻ Cơ bản, Cộng, Trừ, Nhân, Chia (Nhân, Chia đang khoá)
│   ├── GuideLessonFragment  Màn học một bài: bàn tính, hội thoại Sóc – Nhím, mục lục ☰
│   ├── GuideLessons         Nội dung các bài, mỗi bài là một chuỗi bước
│   ├── GuideOverlayView     Lớp chú thích vẽ đè lên bàn tính (khoanh cột, hạt nháy, ngón tay)
│   ├── GuideIllustrationView   Hình minh hoạ của bài Giới thiệu
│   └── GridPaperDrawable, ScrollPaperDrawable, StepDotsView   Nền giấy, khung giấy cuộn, chấm trang
│
├── print/                   In phiếu bài tập ra PDF
│   ├── PrintDialog          Cửa sổ chọn tuỳ chọn in
│   ├── WorksheetPdf         Vẽ phiếu bài tập
│   └── WorksheetPreview, ZoomLayout   Xem trước, phóng to
│
├── settings/                Cài đặt
│   ├── SettingsDialog       Cửa sổ Cài đặt
│   ├── AppSettings          Âm thanh, rung, ngôn ngữ… (lưu trên máy)
│   └── AppFormat            Kiểu hiển thị số, ngày giờ, dấu phép tính
│
└── common/                  Thành phần dùng chung nhiều nơi
    ├── Dialogs              Tạo cửa sổ nổi, ô chọn có vạch ngăn
    ├── SoundDialog          Dialog có tiếng bấm
    ├── SubPageTopBar        Thanh trên (tên trang + nút Đóng) cho trang mở từ trang chủ
    ├── KeypadManager        Bàn phím số nhập đáp án
    ├── QuestionTexts        Tên phép, kỹ năng, level để hiện ra màn hình
    ├── CustomDigitPicker    Chọn số chữ số và kỹ năng (cấp Tuỳ chỉnh)
    └── AppSounds, ClickSound   Âm thanh
```

## Quy tắc khi thêm code

- **Tính năng mới** → tạo package mới cùng cấp với `practice/`, `games/`…
  Không bỏ vào `common/` trừ khi có từ hai tính năng trở lên dùng chung.
- **Thêm nút ở trang chủ**: thêm nút trong `res/layout/fragment_home.xml`
  (style `HomeSmallButton` hoặc `HomeRoundButton`), gán trong `HomeFragment.onCreateView`.
  Nếu là một trang: mở bằng `openPage(new XxxFragment())`.
- **Trang mới mở từ trang chủ**: trong layout thêm
  `<include layout="@layout/layout_sub_top_bar" .../>`, trong `onCreateView` gọi
  `SubPageTopBar.setup(this, view, R.string.ten_trang)` để có tên trang và nút Đóng.
- **Mini game mới**: tạo package `games/<tengame>/`, thêm thẻ game trong
  `res/layout/fragment_games.xml` và gán trong `GamesFragment`.
- **Dialog mới**: dùng `Dialogs.create(...)` (cao vừa nội dung) hoặc
  `Dialogs.createFramed(...)` (khung gỗ).
- **Chữ hiển thị**: luôn để trong `res/values/strings.xml` và dịch cho mọi thư mục
  `values-xx` (vi, es, fr, ja, ko, lo, ru, zh, b+zh+Hant).

## Tài nguyên (res/)

Android không cho tạo thư mục con trong `res/layout`, nên tên file theo tiền tố:
`activity_` (Activity), `fragment_` (một trang), `dialog_` (cửa sổ nổi), `item_` (một dòng trong danh sách),
`layout_` (phần dùng chung được `<include>`).

## Test

Test JUnit nằm ở `app/src/test`, chia package giống code chính: `sinhde/`, `question/`, `progress/`,
`games/`, `settings/`. Chạy bằng `gradlew :app:testDebugUnitTest`; nên chạy trước mỗi lần phát hành,
vì build APK không biên dịch test.
