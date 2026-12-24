# Plan polish: nâng tính năng đã có lên mức 10/10

Lập ngày 2026-12-24 từ ảnh chụp trong game (19 màn hình, 13 boss, đòn Z và X của 8 vũ khí, 2 hầm ngục) và số đo.
Không thêm tính năng mới, không làm phần dịch giao diện. Điểm là nhận định của người rà, chưa phải của người chơi.

## Bảng điểm

| Mảng | Trước | Hiện giờ | Vì sao chưa 10 |
|---|---|---|---|
| Hiệu ứng phép, kết giới | 9 | 9 | Chưa thấy lỗi đáng kể |
| Hầm ngục (không gian, map, đèn) | 8,5 | 8,5 | Phòng còn tối, mới xem 2 trên 8 chủ đề |
| Màn hình, chữ | 7 | 8,5 | Chữ thu nhỏ còn hơi răng cưa ở GUI scale 2 |
| HUD khi đánh boss | 5 | 8,5 | Chưa thử nhiều boss cùng lúc và chơi nhiều người |
| Boss: nhìn và máu | 6 | 9 | Chưa thử với nhiều người chơi, chưa xem boss đi trong phòng hầm ngục có tường |
| Boss: âm thanh | 4 | 9 | Chưa nghe khi nhiều boss cùng lên tiếng |
| Đòn đánh thường | 7 | 7 | Khựng khi trúng chỉ có ở kỹ năng và đỡ đòn |
| Võ thuật, biến hình | ? | ? | Chưa xem hoạt ảnh trong game |
| Quái phe phái, cướp, căn cứ | ? | ? | Chưa xem trong đợt này |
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

## Đợt 3: cảm giác đòn đánh
- [ ] Đòn thường: khựng nhẹ, đẩy lùi theo loại vũ khí.
- [ ] Xem và sửa hoạt ảnh của 4 võ phái (Tiger Claw, Stone Fist, Flowing Palm, Arcane Fist) và các dạng biến hình.
- [ ] Xem kỹ năng cuối (C) của các vũ khí; đợt 1 chỉ chụp được Z và X.

## Đợt 4: thế giới
- [ ] Xem đủ 8 chủ đề hầm ngục, sửa phòng quá tối.
- [ ] Quái phe phái, trại cướp, sào huyệt, căn cứ clan.
- [ ] Thử nhiều người chơi: HUD đồng đội, kết giới đụng nhau.
