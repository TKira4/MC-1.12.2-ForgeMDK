# Plan polish: nâng tính năng đã có lên mức 10/10

Lập ngày 2026-12-24 từ ảnh chụp trong game (19 màn hình, 13 boss, đòn Z và X của 8 vũ khí, 2 hầm ngục) và số đo.
Không thêm tính năng mới, không làm phần dịch giao diện. Điểm là nhận định của người rà, chưa phải của người chơi.

## Bảng điểm

| Mảng | Trước | Hiện giờ | Vì sao chưa 10 |
|---|---|---|---|
| Hiệu ứng phép, kết giới | 9 | 9 | Chưa thấy lỗi đáng kể |
| Hầm ngục (không gian, map, đèn) | 8,5 | 9 | Hai loại phòng giải đố vẫn còn góc tối (10% và 23% sàn) |
| Màn hình, chữ | 7 | 8,5 | Chữ thu nhỏ còn hơi răng cưa ở GUI scale 2 |
| HUD khi đánh boss | 5 | 9 | Đã thử 2 boss và 2 người; chưa thử nhóm đông hơn |
| Boss: nhìn và máu | 6 | 9 | Đo ở cả 8 chủ đề hầm ngục, boss không kẹt tường; chưa có người chơi thật thử |
| Boss: âm thanh | 4 | 9 | Chưa nghe khi nhiều boss cùng lên tiếng |
| Đòn đánh thường | 7 | 9 | Cần người chơi cầm thử để chỉnh độ khựng |
| Võ thuật, biến hình | ? | 9 | Chưa xem dạng biến hình ở góc nhìn thứ nhất |
| Quái phe phái, cướp, căn cứ | ? | 8,5 | Cảnh quanh trại mới xem trên đất phẳng, chưa xem trên núi và đầm lầy |
| Tốc độ khung hình | 9 | 9 | 55 đến 60 FPS trong hầm ngục, đo trên một máy |

## Đợt 1: đánh boss và màn hình (xong)
- [x] Máu boss không còn bị game chặn ở 1024.
- [x] Boss nhìn rõ ban đêm.
- [x] Tên hầm ngục, sự kiện, kết giới dùng chung một thẻ, nằm dưới thanh máu.
- [x] Danh sách nhiệm vụ trượt ra khi đánh boss; boss không bị liệt kê hai lần.
- [x] Chữ bị cắt ở Elements, Bestiary, Gate Boon, Forms, Journal, Domain, Stats, Grimoire hiện đủ.
- [x] 47 trên 130 tiếng của boss chuyển sang bộ tiếng đã duyệt.

## Đợt 2: boss có cá tính riêng (xong)
- [x] Giọng riêng cho 13 boss (gầm gừ, gầm lớn, lúc chết; 12 con có thêm tiếng báo đòn) và 6 tiếng phụ; không boss nào còn dùng tiếng gốc của game.
  Tất cả đã được nghe duyệt ngày 2026-12-24.
- [x] Đi vòng, áp sát, nhìn theo người chơi giữa hai đòn (`BossFootwork`). Chỉ còn đứng yên một nhịp sau mỗi đòn, để người chơi đánh trả.
- [x] 12 màn ra sân và 13 màn chết riêng (`BossStage`, `tools/boss_stage_clips.py`); xác vỡ vụn rồi mới nổ.
- [x] Hoạt ảnh của boss, Zombie Warlord và zombie chạy theo đồng hồ của máy người chơi: trước đây ai tới sau hoặc vào lại game thì thấy đòn lệch nhịp.

## Đợt 3: cảm giác đòn đánh (xong)
- [x] Đòn thường: khựng nhẹ, đẩy lùi và tiếng theo loại vũ khí (`HitFeel`). Vũ khí nhanh giờ trúng đủ mọi nhát.
- [x] Xem và sửa hoạt ảnh của 4 võ phái và 6 dạng biến hình: Flowing Palm có đòn chưởng riêng, golem đấm thẳng tay, dạng bão phóng sét thật.
- [x] Xem kỹ năng cuối (C) của 13 vũ khí; sửa các hiệu ứng tia, sét, lướt bay sai hướng.

## Đợt 4: thế giới (xong)
- [x] Xem đủ 8 chủ đề hầm ngục. Trước: 20 đến 65% sàn nhiều phòng tối dưới mức 7; giờ gần 0%, trừ hai loại phòng giải đố.
- [x] Trại cướp và 4 sào huyệt có cảnh riêng xung quanh (`Grounds`), tù nhân nhìn thấy được trong lồng, quái có tiếng riêng, căn cứ clan có vòng rune lớn dần theo cấp.
- [x] Thử hai máy cùng lúc: thanh giằng co của kết giới từng bị thanh máu boss đè kín; đồng đội từng được mời bấm phím không có tác dụng;
  máy khách từng mất thanh nước và nhiệt độ sau khi đổi độ khó; bảng đồng đội từng biến mất trong hầm ngục. Đã sửa cả bốn.
