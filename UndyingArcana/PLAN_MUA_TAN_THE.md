# Plan: Mùa tận thế (Season)

Viết ngày 2026-12-18 trên code 0.31.0. Chưa làm gì trong code. Các con số thưởng và mục tiêu là đề xuất ban đầu, cần chỉnh sau khi chơi thật.

## 1. Mục tiêu

Cả server cùng đi qua 5 chương, kết thúc bằng một đêm thủ thành, rồi có thể bắt đầu chu kỳ khó hơn.

Plan này sửa hai chỗ trong bản hiện tại:

- `EntityUAZombie.week()` dừng ở tuần 12. Một tuần là 168000 tick, tức khoảng 2 giờ 20 phút server chạy, nên khoảng 28 giờ là chạm trần.
- Độ khó chỉ theo đồng hồ. Server chơi chậm bị bỏ lại, server chơi nhanh thì không có gì để đẩy tiếp.

**Không làm trong đợt này:** boss mới, vũ khí mới, chiều không gian mới, tăng số lượng zombie, xóa đồ hay level của người chơi.

## 2. Luật chính

### Tuần hiệu lực

Mỗi chương có tuần thấp nhất và cao nhất. Tuần dùng để tính độ khó là tuần theo lịch, ép vào khoảng đó.

| Chương | Tên | Tuần hiệu lực | Thay đổi thế giới |
|---|---|---|---|
| I | Đêm đầu tiên | 0–2 | Không |
| II | Phe phái trỗi dậy | 2–5 | Nhóm quái phe xuất hiện x1.5; tỉ lệ raid căn cứ 25% → 35% |
| III | Rạn nứt | 4–8 | Cổng hoang vỡ sớm hơn 1 ngày (ít nhất 2 ngày); sự kiện thế giới xảy ra 80% thay vì 60–65% |
| IV | Các chúa tể | 7–12 | Boss lang thang 15% → 30%; champion trong Blood Moon 5% → 10% |
| V | Đêm cuối cùng | 12 | Mở trận cuối |

Server chơi nhanh sẽ gặp quái mạnh sớm hơn. Server chơi chậm không bị vượt quá sức. Số zombie giữ nguyên để không tốn thêm hiệu năng.

### Mục tiêu từng chương

Hoàn thành **3 trong 4** mục tiêu là qua chương, để server không kẹt vì một mục tiêu.

| Chương | Mục tiêu |
|---|---|
| I | Hạ 150 zombie* · Phá 2 trại bandit* · Phá 2 cổng* · Sống qua 1 Blood Moon |
| II | Phá 3 loại hang ổ khác nhau · Hạ 3 boss khác nhau · Thắng 3 sự kiện thế giới* · Phá 4 cổng hạng D trở lên* |
| III | Phá 5 cổng hạng C trở lên* · Hạ 5 boss khác nhau · Hạ boss của 1 cổng đã vỡ · Qua 1 Blood Moon khi có căn cứ và không lõi nào vỡ |
| IV | Hạ đủ Infernal Brute, Thunder Warden, Void Stalker, Fallen Seraph · Phá 3 cổng hạng A trở lên* · Xong Pantheon III hoặc IV · Lên tầng 10 Abyssal Tower |

(*) Nhân theo số người chơi hoạt động trong 7 ngày thực gần nhất: `min(4, 1 + 0.5 x (số người - 1))`. Hệ số được chốt khi chương bắt đầu, nên mục tiêu không đổi giữa chừng.

### Điểm đóng góp và thưởng

- Điểm: zombie 1 (tối đa 100 mỗi ngày trong game), trại 30, sự kiện 40, Blood Moon 50, hang ổ 60, boss 80 (mỗi loại một lần mỗi ngày), cổng 10 x (hạng + 1).
- Người có từ 50 điểm trong chương được nhận thưởng. Ai offline thì nhận khi đăng nhập.
- Thưởng chương I–IV: 150 / 250 / 400 / 600 coin và 1 / 2 / 3 / 4 Mythic Core.
- Bảng xếp hạng theo người và theo clan, lưu kết quả các chu kỳ cũ.

## 3. Trận cuối: Đêm cuối cùng

1. Chủ hoặc phó clan có Base Core từ cấp 3 bấm "Bắt đầu đêm cuối" trong tab Mùa, lúc chiều (tick 9000–12500). Cả server được báo vị trí. Một người chơi là clan một người, nên vẫn làm được.
2. Đêm đó bị ép thành Blood Moon bằng `forcedBloodMoonDay` đã có. Nhờ vậy AI công thành (`AISiege`), máu lõi và thưởng Blood Moon dùng lại nguyên vẹn.
3. Bốn đợt, cách nhau 90 giây: zombie thường → quái phe → elite → champion và Zombie Warlord. Tối đa 60 quái của trận sống cùng lúc, vẫn nằm trong `zombieCap` 250.
4. Giây thứ 360, Undying King xuất hiện với máu x1.25. Máu tính theo số người tham gia thật, không theo số người trong 48 khối lúc boss sinh ra.
5. Quái của trận ngừng sinh lúc bình minh. Boss ở lại đến hết giờ.

**Thắng:** hạ boss trong 20 phút kể từ lúc trận bắt đầu. Thưởng 1500 coin, 5 Mythic Core, 2 Calamity Essence, cúp boss và danh hiệu chu kỳ.

**Thua:** lõi vỡ, hết 20 phút, hoặc không còn ai trong 96 khối suốt 60 giây. Căn cứ không mất. Người tham gia nhận 40% coin, thử lại sau 2 ngày trong game.

**Cần làm riêng:**

- Lõi cấp 5 chặn quái sinh trong vùng kể cả Blood Moon. Các đợt phải sinh ở vành ngoài, cách lõi từ `radius + 8` đến `radius + 28`, vì `siegeTarget` chỉ nhận zombie trong `radius + 32`.
- `ZombieDirector` bỏ qua người đang tham gia, tránh hai nguồn quái cùng lúc.
- Chặn ngủ trong lúc trận diễn ra. Mod hiện chưa có xử lý nào cho việc ngủ.
- Trận có thể kéo dài qua ngày mới, mà `Clans.newDay()` lúc đó hồi đầy lõi và AI công thành cũng đã dừng. Vì vậy điều kiện "lõi vỡ" chỉ tính trong đêm; sau bình minh chỉ còn đánh boss.
- Tạm dừng sự kiện thế giới, boss lang thang và Boss Night trong đêm đó.

**Nối với cốt truyện** (xem `PLAN_COT_TRUYEN.md`, mục 5):

- Trận này là đêm nghi lễ lặp lại với cả server. Mỗi chu kỳ mới là một lần nhà vua thử lại. Trong truyện, thương nhân đã nói trước điều đó sau khi người chơi trả xong nợ.
- Mùa tính theo server, truyện tính theo từng người. Hạ vua trong trận này đi qua `BossBestiary.credit` như bình thường, nên ai đủ điều kiện vẫn có cái kết của riêng mình, còn ai đã xem kết rồi thì chỉ là một trận đánh.
- Nell không tới trong đêm đó: đêm bị ép thành Blood Moon nên luật sẵn có đã chặn.

## 4. Sau khi thắng

- Ba ngày yên bình: không có Blood Moon, Boss Night hay boss lang thang.
- Sau đó quá nửa số người hoạt động bỏ phiếu thì bắt đầu chu kỳ mới. Op có lệnh thay thế. Không ai bầu thì thế giới giữ nguyên ở chương V.
- Chu kỳ mới giữ mọi đồ đạc, căn cứ và level. Chương quay về I, nhưng tuần hiệu lực luôn là 12.
- Mỗi chu kỳ: quái +20% máu, +10% sát thương, +10% coin, tối đa 5 chu kỳ.

## 5. Thiết kế kỹ thuật

### Lớp mới

- `Season.java`: `Data extends WorldSavedData`, khóa `ua_season`, lấy từ world 0 như `WorldEvents.data`. Giữ chương, chu kỳ, tiến độ, điểm, thưởng chờ nhận, phiếu bầu, trạng thái trận cuối.
- `SeasonFinale.java`: các đợt quái, boss, thanh máu, thắng và thua.
- `SeasonConfig`: file `config/undyingarcana/season.json`, nạp cùng `/uareload`.
- `SeasonSelfTest.java`: nối vào chuỗi trong `ClanSelfTest`.

### Móc vào code có sẵn

| Việc | Chỗ móc |
|---|---|
| Tuần hiệu lực | `EntityUAZombie.week()`. Đổi luôn hai bản tính riêng ở `EntityArcanist` (dòng 216) và `EntityLSBoss.scaleOnce()` (dòng 330), vẫn giữ trần 10 của chúng |
| Hạ zombie | `LivingDeathEvent`, như `Quests.onKill` |
| Sống qua Blood Moon | `ZombieDirector.announce(w, false)`, trong nhánh trả thưởng |
| Lõi vỡ trong Blood Moon | `Clans.hitShrine()`, ghi cờ ngay lúc vỡ, vì `newDay()` xóa trạng thái vỡ khi sang ngày mới |
| Trại bandit, hang ổ | Hàm xử lý thủ lĩnh chết trong `BanditCamps`; `FactionLairs.bossDied()` |
| Boss | `BossBestiary.onDeath()`, đã loại boss phụ |
| Cổng, cổng vỡ | `Gates.cleared()`, sau nhánh tower; `GateBreak.onBossDeath()` |
| Sự kiện | Các nhánh thắng trong `endRiftStorm`, `endMeteor`, `endEclipse`, `endObelisk` |
| Pantheon, tháp | `BossPantheon.complete()`; `AbyssTower.onFloorCleared()` |

Mỗi chỗ chỉ gọi một dòng `Season.progress(...)`. Đếm một lần cho cả nhóm, không đếm theo từng người, vì `Quests.recordAction` chạy lặp cho mỗi người ở gần.

### An toàn

- **Lỗi không được làm sập server lặp lại.** Ngày 17/12, server sập trong tick của sự kiện thế giới, rồi sập lại cùng một chỗ sau 53 giây. Tick của Season phải bắt lỗi, ghi log, hủy trận cuối và cho server chạy tiếp.
- Server tắt giữa trận cuối: lần mở sau hủy trận, dọn quái có tag `ua_season`, không tính thua, không bắt chờ.
- Quái có tag đó mà không có trận nào đang chạy thì bị xóa khi chunk nạp lại.
- Tuần hiệu lực được nhớ sẵn và cập nhật mỗi giây, không đọc dữ liệu lưu cho từng con quái.
- Client không biết dữ liệu mùa, nên mọi phép tính độ khó chỉ chạy ở server.

### Giao diện

- Thêm mục "Mùa" trong màn Quests, không thêm nút thứ 10 vào thanh K vì thanh đã có 9 mục.
- Nội dung: chương hiện tại, 4 mục tiêu có thanh tiến độ, điểm của mình, top 10, thay đổi thế giới, nút trận cuối hoặc bỏ phiếu.
- Gói tin mới: 39 (dữ liệu mùa, gửi khi mở màn hoặc đạt mốc) và 40 (bấm nút). Mã 38 dành cho cutscene trong `PLAN_AM_THANH_CUTSCENE.md`. Server kiểm tra lại mọi quyền.
- Ngoài màn: chỉ báo khi đạt 25 / 50 / 75 / 100% và khi qua chương.
- Chữ mới có đủ tiếng Anh và tiếng Việt, thêm một chương trong Guide Book.

### Lệnh op

`/uaseason info | start | stop | chapter <1-5> | goal <số> <giá trị> | finale start|stop | cycle`

## 6. Thế giới đang chơi

- Thế giới mới: bật sẵn. Thế giới cũ: tắt cho đến khi op gõ `/uaseason start`, để cập nhật mod không tự đổi độ khó.
- Khi bật trên thế giới cũ, chương đầu là chương thấp nhất có trần bằng hoặc cao hơn tuần hiện tại. Ví dụ tuần 6 vào chương III. Không trả thưởng các chương bị bỏ qua.
- Khi tắt, mọi phép tính phải cho kết quả giống hệt 0.31.0.

## 7. Thứ tự làm

| Đợt | Bản | Nội dung | Xong khi |
|---|---|---|---|
| 1 | 0.32.0 | `Season` + config + lệnh + tuần hiệu lực | Tắt mùa: kết quả giống 0.31.0 ở tuần 0, 5, 10, 12, 20. Bật: đúng khoảng của cả 5 chương |
| 2 | 0.32.0 | Mục tiêu, điểm, thưởng, tab Mùa, Guide | Cả 16 mục tiêu tăng đúng một lần mỗi việc; thưởng offline nhận đúng một lần; lưu và nạp lại không mất |
| 3 | 0.32.0 | Thay đổi thế giới theo chương | Từng chỉ số đổi đúng và trở lại bình thường khi tắt mùa |
| 4 | 0.33.0 | Trận cuối | Thắng, 3 kiểu thua, tắt server giữa trận, lõi cấp 5, 1 người và 5 người đều chạy đúng |
| 5 | 0.34.0 | Chu kỳ, bỏ phiếu, bảng xếp hạng cũ | Qua 2 chu kỳ liên tiếp, đồ và căn cứ còn nguyên |

Đợt 1–3 phát hành được riêng và đã có ích. Chơi thật xong 0.32.0 rồi mới làm trận cuối, vì máu và thưởng của trận phụ thuộc vào sức mạnh thật của người chơi.

Mỗi đợt chạy toàn bộ self-test cũ. Riêng đợt 4 đo thời gian tick trong trận cuối và so với một Blood Moon thường trên cùng máy.

## 8. Việc cần trước

- Commit phần 0.31.0 còn treo: số phiên bản và changelog.
- Cài 0.31.0 lên server, sau khi sao lưu thế giới.
- Chơi qua ít nhất một Blood Moon và vài cổng để có số liệu cho mục tiêu chương I và II.

## 9. Quyết định

**Đã chốt (2026-12-18)**

- Trận cuối đánh ở căn cứ clan, dùng lại hệ công thành. Zombie có thể phá khối của căn cứ đó như trong Blood Moon, nên màn xác nhận bắt đầu trận phải ghi rõ điều này.

**Còn chờ chốt**

1. **Thế giới cũ:** đề xuất tắt sẵn, op tự bật.
2. **Chu kỳ mới:** đề xuất giữ toàn bộ tiến trình. Xóa level hoặc đồ sẽ công bằng hơn cho người mới nhưng dễ làm người chơi cũ bỏ server.
