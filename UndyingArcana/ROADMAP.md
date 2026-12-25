# Undying Arcana – Lộ trình (cập nhật 2026-12-07, bản 0.6.0)

Gộp từ plan cũ (chat "Xử lí lỗi", project Tool) và yêu cầu mới: căn cứ, thành viên, liên minh, thuê NPC đều nằm trong Soul Shrine.
Trạng thái đã đối chiếu với code ngày 2026-12-07.

## Thứ tự làm

| Giai đoạn | Nội dung | Phụ thuộc |
|---|---|---|
| 0 | Vận hành + nền tảng: pregen, loot.json, file config | – |
| 1 | Soul Shrine = lõi căn cứ: clan, liên minh, bảo vệ, độ bền khối, NPC chức năng | Mockup GUI |
| 2 | Phe Bandit (trại, raid căn cứ, lính đánh thuê) + zombie theo biome | GĐ 1 (raid cần căn cứ) |
| 3 | Võ thuật M1, M2, M3, M5, M6 | Độc lập, làm song song được |
| 4 | Cult of the Undying, Bone Legion, thú đột biến + boss phe, hang ổ, Boss Compass + manual theo phe (M4) | GĐ 0 (loot.json) |
| 5 | Rogue Mage thành phe, Wraith, quái dưới lòng đất | GĐ 4 |
| Xuyên suốt | Gỡ mod quái ngoài theo từng phe thay thế; concept art trước mỗi đợt quái | – |

## Giai đoạn 0 – Vận hành và nền tảng
- [ ] Pregen world bằng Chunk-Pregenerator (Overworld ~3000 block, Nether ~1000), xem SERVER_CHANGES mục 45.
- [x] `config/undyingarcana/loot.json` (0.6.0): bảng drop zombie theo loại + bảng cho Bandit, phe, boss phe, trại; tự thêm bảng mới khi cập nhật; `/uareload`.
- [x] `config/undyingarcana/balance.json` (0.6.0): giới hạn zombie, mục tiêu spawn ngày/đêm/Blood Moon, tăng theo tuần, elite, máu boss, Bandit, zombie biome, phe, hang ổ.

## Giai đoạn 1 – Soul Shrine thành lõi căn cứ
Kế thừa plan cũ (Base Core 5 cấp, độ bền khối theo cấp, danh sách tin cậy, 5 NPC chức năng, GUI lõi cần mockup), nhưng gắn vào Soul Shrine
và đổi "danh sách tin cậy" thành clan + liên minh. Chơi một mình = clan 1 người.

**Tiến độ**
- [x] 0.5.0: clan, lập/dời căn cứ ở Shrine, 5 cấp lõi + nâng cấp, bảo vệ vùng (khóa hết với người ngoài, nổ không phá khối), chặn spawn, độ bền khối,
  vai trò + bảng quyền, liên minh + quyền khách, không đánh nhau, kho clan + log, `/clan`, `/c`, `/ac`, GUI 5 tab, chương Guide.
- [x] Công thành Blood Moon: 1/3 zombie gần căn cứ nhắm Shrine, thanh máu kiểu boss, vỡ thì mất chặn spawn và độ bền khối tới sáng.
- [x] NPC: Lính gác, Cung thủ, Pháp sư hồi máu, Thợ rèn, Thương nhân, Nông dân, Thợ mỏ; tab NPC, phí thuê + lương ngày từ kho, chết thì sáng hôm sau quay lại.
- [x] HUD đồng minh (tên, máu, khoảng cách, hướng).
- [x] `/uaselftest`: 43 bước kiểm tra tự động, đạt 43/43 trên server dev.
- [ ] Thử thật với nhiều người chơi trên server (HUD đồng minh chỉ test được khi có 2 người thật).

**Lõi (Soul Shrine)**
- Mỗi clan 1 lõi. Đặt Shrine rồi bấm "Lập căn cứ" (đặt tên, tốn Soul Coin). Shrine chưa ai nhận vẫn chỉ là trạm phước lành như hiện tại.
- 5 cấp, nâng bằng Soul Coin + vật liệu: bán kính 16 / 24 / 32 / 40 / 48; số NPC 1 – 5; độ bền khối x1.5 / 2 / 3 / 4 / 5.
- Chặn zombie spawn trong vùng: đêm thường từ cấp 1; Blood Moon giảm 50% từ cấp 3, chặn hẳn ở cấp 5.
- Công thành Blood Moon (đã chốt): Shrine có máu, zombie trong vùng nhắm vào Shrine; Shrine vỡ = mất chặn spawn tới sáng, không mất căn cứ.

**Độ bền khối**
- Khối trong vùng căn cứ chịu đòn lâu hơn theo cấp (nhân thời gian phá của AIBreakThrough và của Bandit sau này).
- Lưu ý: server có Zombie Proof Doors; AI phá khối của mod hiện vẫn phá được cửa gỗ, cần thống nhất.

**Thành viên và liên minh**
- Vai trò: Chủ, Phó, Thành viên. Quyền: phá/đặt khối, mở rương, nâng cấp lõi, thuê/sa thải NPC, rút kho.
- Kho clan (Soul Coin) dùng trả lương NPC và nâng cấp.
- Liên minh clan – clan: đồng minh vào căn cứ theo quyền khách, không gây sát thương nhau, thấy nhau trên HUD, kênh chat chung.
- Chat clan `/c`, chat liên minh `/ac`.

**NPC**
- NPC chức năng thuê tại Shrine, trả lương Soul Coin mỗi ngày từ kho clan, hết tiền thì bỏ đi. Đã chốt 6 loại:
  Lính gác, Cung thủ, Pháp sư hồi máu, Thợ rèn (sửa đồ), Thương nhân (bán vật tư), Nông dân/Thợ mỏ (bỏ đồ vào rương căn cứ).
  Số NPC theo cấp lõi vẫn 1 – 5 (chọn loại nào tùy clan). Nông dân/Thợ mỏ làm sau cùng vì AI phức tạp nhất.
- Lính đánh thuê từ trại Bandit: thêm ở Giai đoạn 2 (mục Kinh tế của plan cũ).

**GUI**
- Mockup trước khi code. Tab: Căn cứ | Thành viên | Liên minh | NPC | Kho | Phước lành (tab hiện tại giữ nguyên, vẫn toàn server).

## Giai đoạn 2 – Bandit và zombie theo biome
- [x] Phe Bandit (0.6.0): trại nhỏ trong 1 chunk, cấp 1-3 theo khoảng cách spawn; raid căn cứ lúc chập tối (đánh Base Core, phá cửa gỗ/rào/kính theo độ bền khối); trại hồi lại sau 7 ngày; `/uabandits`.
- [x] Lính đánh thuê: hạ thủ lĩnh trại thì có 1 Mercenary, chuột phải thuê 120 coin / 3 ngày (gia hạn được), đi theo và đánh giúp.
- [x] Zombie theo biome: Frost (làm chậm), Husk (đói, không cháy nắng), Bog (độc), Cinder (Nether, đốt, kháng lửa); là dạng phủ lên 9 loại, có drop riêng.
- Đã test bằng `/uaselftest` trên server ẩn (145/145 đạt, gồm trại, raid, lính đánh thuê, zombie biome, võ thuật, thực phẩm, stamina, phe, hang ổ, Boss Compass). Chưa thử trên client thật và nhiều người chơi: hình model/texture, anim, kim Boss Compass, màn Martial.
- [ ] Gỡ mod khi đã có thay thế: Mad Villagers, IllagersPlus, Pillage & Plunder (Bandit); Fish's Undead Rising, Zombie Players, More Zombie Villagers, zombiehorsespawn (zombie biome).

## Giai đoạn 3 – Võ thuật
Đã có: Hand Wraps 4 tier; anim Brawler và Iron Leg; parry dùng chung, tính cả tay không.
- [x] M1: finisher theo tư thế (Rushing Strike / Sky Drop / Low Sweep); phím N đổi style + Flow (+20% 4 s); manual trùng: Sneak + chuột phải = Insight (+250).
- [x] M2: II cửa sổ combo dài hơn, III finisher ở đòn 3, IV passive mạnh hơn theo style, V finisher +25% và bật Flow.
- [x] M3: Iron Greaves (giày): đòn Iron Leg +2 rồi x1.2, finisher tư thế x1.25; công thức trong Guide.
- [x] M5: màn hình Martial (nút trên bảng Character K): 6 style, mastery, thưởng mốc, finisher tư thế, Greaves. Chưa xem trên client thật.
- [x] M6: anim đòn thường + finisher riêng cho Tiger Claw, Stone Fist, Flowing Palm, Arcane Fist. Chưa xem trên client thật.
- [x] M4: manual theo phe: thủ lĩnh Bandit Iron Leg, Cult Arcane Fist, Bone Legion Stone Fist, thú đột biến Tiger Claw, Rogue Mage Flowing Palm; boss phe rơi chắc chắn.

## Giai đoạn 4 – Phe mới và boss
- [x] Cult of the Undying (Cultist, Priest), Bone Legion (Legionary, Bone Archer, Standard-Bearer), thú đột biến (Mutant Boar, Mutant Spider); spawn theo nhóm, theo biome và ngày/đêm.
- [x] Boss phe + hang ổ: Undying Sanctum (High Priest), Legion Fort (Bone Legate), Mutant Den (Alpha Ravager), Renegade Tower (Archmage Renegade); boss dậy khi người chơi tới gần, chết thì hang nghỉ 7 ngày; Boss Compass; `/ualairs`.
- [ ] Gỡ mod: MutantBeasts, Better Animals Plus (phần quái), Multimob, Primitive Mobs khi có thay thế.

## Giai đoạn 5 – Rogue Mage, Wraith, dưới lòng đất
- [x] Rogue Mage thành phe (nguyên tố theo biome, dịch chuyển né), hang Renegade Tower + boss Archmage. Wandering Mage cũ giữ nguyên.
- [x] Wraith (bay xuyên tường, hút máu, cháy nắng) và Deep Burrower (dưới Y 45, độn thổ trồi lên cạnh mục tiêu).
- [ ] Gỡ mod: Spiders 2.0, End Spectre, Harvester's Night, Swamp, Deadly World (xem lại).

## Thể lực và thức ăn (0.6.0)
- [x] Chạy (5/s), nhảy (5), vung đòn trúng mục tiêu (4-10 theo vũ khí) tốn stamina; đánh trúng không còn hồi +6. Hết stamina thì "thở dốc" tới khi hồi lại 30%: không chạy nhanh, nhảy thấp, đòn đánh yếu 50% và chậm hơn.
- [x] Đói làm giảm stamina tối đa và tốc độ hồi; ăn đủ 5 nhóm thì +20 stamina tối đa và hồi nhanh hơn.
- [x] Buff Well Fed (6 loại, mỗi lúc 1 buff) từ đồ nấu chín, món nấu nồi, và 7 công thức nồi có tên. Nồi nhận thêm đường, trứng, lúa mì, nấm, cacao.
- [x] Đồ ăn cùng loại tự gộp stack trong túi đồ và Icebox (hạn dùng lấy trung bình).
- [ ] Cân lại số liệu sau khi chơi thật (mức tốn stamina, thời gian buff).

## Kinh tế, quest clan và relic (0.6.0)
- [x] Cân lại Soul Coin: zombie thường 1-2, elite +5-8, bandit 2-5 (chief 15-25), lính phe 2-4, boss phe 35-50 (chia mọi người gần), wraith 3-5, boss 40-60, King 120-160; +5%/tuần (tối đa +50%), x1.5 trong Blood Moon. Núm chỉnh trong `balance.json` (`coinMult`, `coinPerWeek`, `coinWeekMax`, `bloodMoonCoinMult`, `eventCoins`).
- [x] Căn cứ rẻ hơn: lập 300, nâng cấp 600/1200/2000/3200; lương NPC 8-18/ngày.
- [x] Quest dùng chung trong clan: mọi tiến độ cộng cho cả clan (kể cả người offline), mỗi người tự nhận đủ thưởng.
- [x] 105 relic mới (tổng 158): 45 relic hiệu ứng, 12 relic clan, 15 relic bị nguyền, 18 relic huyền thoại rơi từ boss, 15 relic active. Engine hiệu ứng theo dữ liệu (RelicFx).
- [x] 17 set relic (14 set mới), thưởng 2/3/4 món; 3 set cũ có thêm mốc 4 món.
- [ ] Cân lại số liệu relic và coin sau khi chơi thật.

## Vũ khí (0.7.0)
- [x] 14 nhóm vũ khí (Blade, Iai, Fencer, Dual, Heavy, Crusher, Reach, Lance, Chain, Fist, Thrown, Caster, Bow, Gun), mỗi nhóm có số đòn combo, hệ số từng đòn, đòn kết và nội tại riêng. Stance Agile +1 đòn, Breaker -1 đòn nhưng stagger và +8% vào mục tiêu có giáp.
- [x] Giáo, glaive, halberd, scythe, trident, pike, gậy, roi và lance đánh xa hơn 3 ô (tối đa +2,5 ô với roi).
- [x] Vũ khí ném (dao, chakram, boomerang, javelin, rìu ném): chuột phải để ném, món đồ vẫn nằm trong tay và có thời gian hồi. Chỉ ném được khi tay phụ trống hoặc cầm catalyst.
- [x] Vũ khí phép: chuột trái bắn phép tốn mana (wand bắn nhanh, staff nổ AoE, orb tự đuổi, scepter nảy xích, rune đặt bẫy); phát thứ 4 mạnh hơn.
- [x] Shortbow kéo nhanh và vừa chạy vừa bắn; longbow kéo chậm, mạnh hơn, xuyên mục tiêu và zoom; crossbow phải nạp rồi mới bắn (bolt xuyên 2); repeater nạp 1 lần bắn 3 phát.
- [x] Cấp vũ khí 1-10 lưu trong item (giết quái, elite, boss, đòn kết), +2% sát thương mỗi cấp, chọn talent ở cấp 3/6/9 bằng phím J (mỗi nhóm vũ khí 9 lựa chọn).
- [x] Tier chỉ quyết định sát thương gốc và độ bền; chất lượng roll ngẫu nhiên. Vũ khí có affix theo chất lượng; reforge ở Relic Forge (coin + 1 relic shard, 10% lên 1 bậc chất lượng). Tab Combine nhận cả vũ khí: 3 vũ khí cùng chất lượng thành món đầu +1 bậc (tới Legendary), giữ affix cũ và thêm dòng mới.
- [x] Rèn ngay trong thế giới: nung phôi ở Lò Rèn, gõ Búa Rèn 6 nhịp trên Đe Rèn, tôi trong Thùng Tôi (nước, dầu hạt, muối, lapis). Điểm canh nhịp quyết định tỉ lệ chất lượng (tối đa Legendary), chất tôi chọn affix đầu tiên; rèn hỏng vẫn ra món đồ phẩm thấp. Ghép ở bàn chế tạo tối đa Uncommon; nâng tier vẫn giữ chất lượng cũ.
- [x] Súng có tier Iron -> Soulforged (lưu trong NBT, ghép thêm nguyên liệu); băng đạn +1 mỗi tier.
- [x] 83 animation riêng cho từng nhóm vũ khí (góc nhìn thứ ba và thứ nhất) cùng tư thế cầm; dữ liệu ở `assets/undyingarcana/anim/weapons.json`, sinh và xem trước bằng `tools/weapon_anim.py --preview <thư mục>`.
- [x] Hit-stop: đòn kết trúng đích khựng lại 2–4 tick tại điểm chạm (nặng thì lâu hơn).
- [x] Cầm vũ khí ở tay phụ khi có Better Combat Rebirth: animation vũ khí nhường cho Better Combat.
- [x] Sửa đồ bằng bàn chế tạo (ghép 2 món cùng loại) không còn xoá dữ liệu: món tốt hơn giữ chất lượng, affix, cấp, talent, enchant; ngọc của món kia được trả lại.
- [x] Cân bằng theo bảng DPS đo bằng selftest (`ua_dps.txt`): cận chiến đơn mục tiêu nằm trong 10,7–18,6; giảm Dual/Fist, tăng Heavy/Crusher, halberd, scythe, nỏ, repeater, cannon; cung thường tăng theo cấp.
- [x] Cân bằng ở cấp cao (Soulforged cấp 30/60): tier nhân theo tỉ lệ thay vì cộng phẳng; Strength cho wraps/gauntlets/claws còn +0,7%/điểm; đòn thường tầm xa không ăn bonus rank của kỹ năng và tăng theo cấp theo tỉ lệ; longbow ×1,75; súng giảm nhẹ. Cận chiến giữ 0,78–1,32× trung vị ở mọi mốc.
- [ ] Chơi thử: cảm giác combo, độ trễ khi đánh xa, animation trong game, cân bằng talent và affix.

## Phép: nền tảng và tinh thông nguyên tố (0.8.0)
- [x] Sửa xung đột op 25: thả gồng phép không còn bị hiểu thành đòn tầm với (đòn tầm với chuyển sang op 28; entity id gửi bằng chuỗi nên không tràn).
- [x] Power có trần `20 + Magic/2` (tối đa 70), kẹp khi lưu và khi cast; cost của power tăng tuyến tính. Mỗi vòng gồng +25% mana, bằng mức +25% sát thương.
- [x] Nguyên tố thứ 2 của cùng một lần cast không tự phản ứng với nguyên tố 1; cần phép khác hoặc vũ khí.
- [x] Ultimate chung tính theo vai trò hình dạng (đơn mục tiêu 11, diện rộng 9, còn lại 10) thay vì sát thương gốc.
- [x] Phép On Parry tốn 50% mana.
- [x] Thưởng đa dạng: đổi phép +6%/bước (tối đa +30%), lặp lại −8%/lần (tối thiểu −32%), reset sau 8 s; hiện trên HUD.
- [x] Học đủ 8 nguyên tố từ Magic 0, miễn phí, vĩnh viễn.
- [x] Tinh thông riêng từng nguyên tố (cấp 1–10, XP = sát thương phép thực lên quái/boss; đường cong ở `balance.json` `masteryCurve`). Mỗi cấp +3% sát thương, −1,5% mana cho nguyên tố đó.
- [x] 72 nhánh (8 nguyên tố × cấp 3/6/9 × 3 lựa chọn) áp lên mọi phép của nguyên tố đó; đổi nhánh 150 coin/nhánh.
- [x] 8 Ultimate nguyên tố ở cấp 10: Sun Core, Ice Age, Thunder God, Eye of the Storm, Earthquake, Eclipse Night, Judgement, Pandemic.
- [x] Giao diện cây tinh thông (click nguyên tố đã học trong Grimoire); ô nguyên tố hiện cấp và thanh XP; tooltip phép hiện cấp và nhánh.
- [x] Zombie của mod nhận Poison (trước đây là undead nên miễn Poison vanilla, nguyên tố Độc gần như vô dụng với chúng).
- [ ] Chơi thử: giao diện, hình ảnh các nhánh và 8 Ultimate, cân bằng nhánh, tốc độ lên cấp thật.
- [x] Cơ chế 2: kẻ địch học phép và Lich Gương (0.9.0, mục dưới).
- [x] Cơ chế 3: vũ khí khắc phép (0.10.0, mục dưới).
- [x] Cơ chế 4: cuộn phép và Thư viện phép (0.11.0, mục dưới).
- [x] Cơ chế 5: bành trướng lãnh địa / luật vùng (0.12.0, mục dưới).
- [ ] Cơ chế tiếp theo (mỗi cái một plan riêng): ma pháp trận, thời gian, hợp phép, biến hình.

## Kẻ địch học phép và Lich Gương (0.9.0)
- [x] Thích nghi theo từng người chơi: sát thương phép lên zombie/boss được nhớ theo nguyên tố, giảm một nửa sau mỗi 5 phút. Từ 1.500 sát thương gần đây, nguyên tố chiếm >40/55/70% thì horde kháng nó 15/30/45% (mức I/II/III), và nhận +20% từ nguyên tố khắc chế (Lửa↔Băng, Sét↔Đất, Gió↔Độc, Bóng tối↔Ánh sáng). Đòn vũ khí không bị kháng. Cấu hình `adapt*` trong `balance.json`.
- [x] Hiển thị: dòng "⚠ Horde adapted" trên HUD, chat khi lên/xuống mức, `/uazombie info`, hạt kháng và hạt khắc chế khi trúng đòn.
- [x] Boss Lich Gương (id 19, `mirror_lich`, 340 HP): P1 mảnh gương, vòng băng, dịch chuyển; P2 chép phép cast nhiều nhất của người chơi gần đó và niệm lại (17 hình dạng diễn lại thành đòn boss có cảnh báo, chỉ trúng người chơi, hiệu ứng theo nguyên tố); P3 chép phép thứ hai, phép 10 vòng thành Ultimate (cảnh báo 3 s, ×2, 30 s một lần), phản 30% sát thương của nguyên tố đã chép.
- [x] Mirror Sigil (ban đêm, cần một phép đã cast 20 lần), có trong Boss Night; rơi thêm 1–2 Arcane Scroll.
- [ ] Chơi thử: hình và màu Lich, độ dễ đọc của cảnh báo, độ khó P3, cảm giác "phải đổi nguyên tố" khi farm.

## Vũ khí khắc phép (0.10.0)
- [x] Khắc 1 phép của Grimoire lên vũ khí cận chiến (nút ⚒ trong Grimoire: bấm đúp để khắc, giá 150 coin; Shift-click để xoá, miễn phí). Vũ khí giữ bản chụp graph, tên phép và người khắc; đổi chủ vẫn dùng được, nhưng luôn tính mana, Magic, mastery và trần power của người cầm. Không cho khắc Restore Mana, Cast Spell, event khác On Cast, và cung/súng/catalyst/vũ khí ném.
- [x] Mỗi nhát gồng ≥ 90% sinh phép theo hình nhát (35% sát thương, 12% mana): Chém (cung 140° + sóng lưỡi liềm 6 ô), Chém rộng (220°), Đâm (tia 8 ô), Nện (nổ phía trước, hất lên), Xoay (nova), Lướt. Kiểu nhát theo archetype và bước combo; scythe/glaive/halberd/staff kết liễu bằng Xoay.
- [x] Đòn kết liễu bung cả graph đã khắc vào mục tiêu phía trước (70% sức mạnh, 50% mana, hồi riêng 3 s, không tính mastery slot).
- [x] Phép 2 nguyên tố đổi nguyên tố từng nhát nên combo tự kích phản ứng. Sát thương là sát thương phép: cộng XP tinh thông, bị horde thích nghi.
- [x] Tooltip "⚒ Engraved", gợi ý thứ tự nhát; hạt nguyên tố quanh tay; chương GuideBook "Spell Engraving". Cấu hình `engrave*` trong `balance.json`.
- [ ] Chơi thử: Fx có khớp animation vung không, tần suất và mana mỗi nhát, độ mạnh so với cast thường, nút Khắc trong Grimoire.

## Cuộn phép và Thư viện phép (0.11.0)
- [x] Cuộn trắng (3 giấy + lapis + túi mực → 3 cuộn; Shop 15 coin). Cầm cuộn trắng, mở Grimoire, bấm đúp ✎ để viết phép thành Cuộn niệm: 3 lần dùng, tốn 30 coin và 150% mana một lần cast.
- [x] Cuộn niệm: chuột phải để cast ngay, không cần Grimoire, nguyên tố, mana hay gồng; hồi 1 s; hết lượt thì cháy thành tro. Sức mạnh của người viết được "đóng băng" (Magic, tinh thông, trần power, ×0.85), nên ai đọc cũng gây cùng sát thương. Người đọc không nhận XP tinh thông. Không cho Ultimate, Arcane Art, Restore Mana, Cast Spell và trigger On Hit/Kill/Hurt; cho phép Every X s.
- [x] Chia sẻ thiết kế dùng Spell Blueprint có sẵn (nút Print), không thêm item mới.
- [x] Thư viện phép (tab Library của Soul Exchange): đăng phép kèm giá 0–1000 (phí 20, tối đa 5 phép mỗi người), người mua nhận Blueprint, tác giả nhận 90% kể cả khi offline (trả lúc đăng nhập). Lưu ở `ua_library`.
- [x] Cổ cuộn: boss rơi 40%, là cuộn niệm của các combo mẫu (Steam Reaction, Shatterflame, Vortex Meteor…) ở Magic 60. Shift + chuột phải để nghiên cứu thành Blueprint.
- [x] Chương GuideBook "Spell Scrolls & the Spell Library". Cấu hình `scroll*`, `library*`, `ancientChance` trong `balance.json`.
- [ ] Chơi thử: tab Library, nút ✎, texture cuộn, giá và cân bằng (×0.85, 3 lượt, 30 coin cộng mana).

## Bành trướng lãnh địa (0.12.0)
- [x] Mọi role đều dùng được, mở khoá khi một mastery lên tối đa: nguyên tố Mastery 10 (lãnh địa phép), vũ khí đang cầm Level 10 (lãnh địa vũ khí), võ phái Mastery V (lãnh địa võ). Phím Y (gồng 1 s), Shift + Y đổi luật; hồi 90 s.
- [x] Lãnh địa kín bán kính 12, 15 s; quái bên trong không ra được. Mở ra thì rút hết Mana + Thể lực (cần ≥ 50%): sức mạnh = (mana + 4 × thể lực) × (1 + chỉ số chính/100).
- [x] 5 luật: Tất trúng (đạn bám mục tiêu, +20%, +2 tầm với), Đảo trọng lực (quái lơ lửng +20% sát thương, hết vùng thì rơi đập), Quỹ đạo (bắt đạn địch, bolt của mình bay thêm 3 s), Nổ dây chuyền (quái chết nổ 25% máu tối đa), Chia đau (người chơi trong vùng nhận 50%, phần còn lại chia cho quái).
- [x] Bonus theo nguồn: phép giữ -40% mana/+1 vòng và gắn nguyên tố; vũ khí hồi skill gấp đôi, +15%; võ +15%, hồi máu và thể lực mỗi đòn.
- [x] Boss dưới 50% máu bành trướng lãnh địa (cảnh báo 3 s, 45 s một lần): nhốt người chơi, mỗi 2 s gây 6% máu tối đa. Đấu lãnh địa 2 s: bên mạnh hơn nuốt bên kia (+3 bán kính, +5 s); boss thua bị choáng 3 s và +25% sát thương nhận 8 s; người thua bị Domain Broken (hồi gấp đôi).
- [x] Sách: chương "Domain Expansion", thêm dòng ở phím tắt, cấp vũ khí, mastery võ và nguyên tố; thông tin Awakening chi tiết của cả 31 class. Cấu hình `domain*`, `bossDomain*` trong `balance.json`.
- [x] Hiệu ứng mở: quả cầu phình nở dần từ người mở trong 0,8 s (ease-out-back, vượt nhẹ rồi ổn định), vỏ sáng dày hơn khi đang nở, vòng sóng lan trên mặt đất.
- [x] Lãnh địa to hơn và nhốt thật: bán kính 30 (Tier II 33, Tier III 35; tự dệt 6–32); ai ở trong (quái, người chơi, đồng minh, cả chủ) không ra được đến khi lãnh địa vỡ, kể cả pearl, lướt, bay, portal; bên ngoài vẫn đi vào được. `domainRadius` cũ (12 / 18) trong `balance.json` tự đổi sang 30.
- [ ] Chơi thử: phím Y và HUD, hình quả cầu phình nở và hiệu ứng đấu, cảm giác bị nhốt trong lãnh địa boss, cân bằng.

## Biến hình: role Shapeshifter (0.13.0)
- [x] Chỉ số thứ 8 **Primal (PRI)**: +1% sát thương và thời gian dạng thú mỗi điểm, +0,5 thể lực. Bảng chỉ số 8 hàng, radar 8 cạnh. Save cũ đọc được (PRI = 0); người chơi cũ respec nếu muốn dồn PRI.
- [x] 8 build mới 31–38: Shapeshifter (Pure PRI), Behemoth, Druid, Ravager, Skinwalker, Stalker, Thornhide, Wildcard (lai PRI). Id 1–30 giữ nguyên. Savant vẫn chỉ xét 7 chỉ số cũ để Savant hiện có không mất build. Awakening thứ 8 "Primal Rage".
- [x] 6 dạng: Sói (PRI 10), Nhện (25), Golem địa hình (40, 9 vật liệu theo block dưới chân), Bão, Đàn dơi, Blaze (linh hồn boss Thunder Warden / Void Stalker / Infernal Brute: lần giết đầu chắc chắn rơi, sau đó 35%).
- [x] Phím M biến / trở về, Shift + M đổi dạng, nút Forms trong K. Thời gian 30 s × (1 + PRI%); trở về sớm hồi 40% thời gian đã dùng (tối thiểu 5 s), hết giờ hồi 20 s. Ở dạng thú không dùng item, vũ khí, phép.
- [x] Mỗi dạng có đòn thường riêng và 3 chiêu Z / X / C; tinh thông I–V (200 / 600 / 1500 / 3000 / 6000 đòn, +5% mỗi cấp); Mastery V mở lãnh địa nguồn Primal.
- [x] Sách: chương "Shapeshifting", cập nhật chương chỉ số, build, lãnh địa, loot. Cấu hình `form*`, `soulDropChance` trong `balance.json`. Selftest FormSelfTest.
- [ ] Chơi thử: hình các dạng (tỉ lệ, golem khối, đàn dơi, mây bão), góc nhìn thứ nhất, leo tường, bay, GUI 8 hàng và GuiForms, cân bằng.

## Polish hệ chiến đấu (0.13.1)
- [x] Crash và exploit: turret / vortex / mirage không còn làm crash world khi On Kill sinh construct mới; Restore Mana không hoàn quá số đã trả; size phép tối đa 24; cooldown skill giữ qua khi chết; Skinwalker chỉ reset khi đã ở dạng thú ≥ 10 s (30 s một lần); Execution lên boss / mini-boss chỉ 30 + 8% máu tối đa; pet dạng thú không còn tồn tại vĩnh viễn; task theo lịch dừng khi chủ chết, thoát hoặc đổi world.
- [x] Dạng thú: không phá / đặt block, không dùng item; vũ khí, Martial, khắc phép không cộng bonus khi đang biến hình; hết giờ giữa không trung thì được miễn rơi; cảnh báo còn 5 s; chết khi biến hình vẫn tính hồi; linh hồn boss chỉ cho người đã đánh boss; giữ máu Behemoth khi relog.
- [x] Lãnh địa boss: không bay hay pearl ra được; Sure-Hit gỡ tầm với khi đổi dimension. Ultimate chỉ đào hố khi có rune Breaker.
- [x] HUD / GUI: dòng trạng thái xếp trên thanh mana / thể lực; ô phép nhanh không tràn màn hình; Grimoire, Stats, Forms, Martial thu nhỏ vừa màn hình 240; GuiWeave chia 2 cột template, "Saved" chỉ khi server nhận, ước tính mana đúng công thức; 18 icon chiêu dạng thú; tên phím động (Y, M, U).
- [x] Cân bằng dạng thú: sát thương nhân thêm (1 + 1,2% × cấp, tối đa Lv 41); `formBasic` mới {3.5, 4.25, 7, 4.25, 3.5, 10}: mọi dạng đạt 1,2–1,4 lần trung vị cận chiến ở L0 / L30 / L60. `balance.json` còn giá trị cũ thì tự đổi sang giá trị mới.
- [x] Chữ: 39 build, ghi chú phím C trùng Zoom của OptiFine, On Parry / Cast Spell "50% mana", ngưỡng mở skill 9 / 47 điểm, mô tả vật liệu golem. Nametag cho người đang biến hình, dạng Bão có mô hình mây. Selftest PolishSelfTest.
- [ ] Chơi thử: bố cục HUD mới, icon dạng thú, GUI thu nhỏ, cảm giác cân bằng dạng thú, mây Bão.

## Lãnh địa tự dệt: Domain Weave (0.14.0)
- [x] Dệt lãnh địa bằng node như dệt phép: K > Domain chọn luật hoặc ô dệt, nút Edit mở GuiWeave ở chế độ lãnh địa. Mỗi đường đã max (nguyên tố, vũ khí, võ, dạng thú) mở 1 ô, tối đa 3. Shift + Y xoay 5 luật rồi tới các bản dệt.
- [x] Node Shell: 5 hình (Cầu, Vòm, Cột, Hộp, Vành), bán kính 6–18, 8–25 s, màu, hoa văn sàn (rune / lục giác / gai), âm nền, rào (nhốt địch / mở / đẩy địch ra). Tên bản dệt thành title "Domain Expansion: <tên>" cho người trong 48 khối.
- [x] 10 luật + Terrain: Bend, Gravity (nâng / đè), Time Flow, Amplify, Shared Pain, Chain, Sanctuary, Reach, Seal, Element Tick. 5 luật cũ thành preset của cùng bộ luật; template dựng lại 5 luật + 3 mẫu mới (Frozen Arena, Stone Forest, Slow Time Field).
- [x] 6 event (On Expand, Pulse, Enemy Enters, Enemy Dies Inside, Ally Hurt Inside, On Collapse) và 4 value, dùng lại action / flow / value của phép (trừ Cast Spell, Restore Mana, Arcane Art, Domain Circle). Phép lãnh địa không cần học nguyên tố, sức mạnh theo chỉ số chính.
- [x] Điểm luật 10 + chỉ số chính / 4 (tối đa 40); mỗi điểm giảm sức mạnh đấu lãnh địa (× (1 − W/150)) và thêm 1,5 s hồi. Event trả 50% mana: trước từ quỹ 30% mana đã đổ vào, sau từ mana; hết thì bỏ qua.
- [x] Địa hình tạm (tường vành, sàn băng, cột đá, vòng magma, mạng nhện): chỉ thay air / cây cỏ / tuyết / nước / đất nền, không chạm rương hay block có tile entity, base clan, vùng spawn; không rơi đồ, không đào được; trả lại khi đóng và khi load world sau crash (WorldSavedData `ua_domain_terrain`).
- [x] Riêng tư: không in, copy, bán. Sách: chương Domain viết lại và thêm phần Weave. Selftest DomainWeaveSelfTest.
- [ ] Chơi thử: editor lãnh địa và màn K > Domain, 5 hình vỏ và hoa văn, title, địa hình, cảm giác cân bằng điểm luật.
- [ ] Đợt sau: chế độ khối (Scratch) cho lãnh địa.

## Nâng cấp VFX (0.14.1 trở đi)
- [x] Đợt 1 (0.14.1): particle glow và spark (khoảng 70 chỗ spawn) chuyển sang bộ render sprite riêng `FxSprite`: texture mềm 8 khung (glow, lõi nóng, sao, vệt, khói, than hồng, vòng, mảnh băng), blend premultiplied giữ màu cả ngày lẫn đêm, quầng màu + lõi trắng nóng nhạt dần, tia kéo dài theo hướng bay, "pop" lúc sinh ra. Mỗi nguyên tố một kiểu: lửa / máu / đất = than hồng, băng / thánh / arcane / thép = sao, sét = nhấp nháy, mảnh băng xoay. Màu tối (bóng tối) vẽ thành vệt đậm. Một lần vẽ cho mọi sprite. `/uadebug classic` so sánh với kiểu cũ, `/uadebug gain x` chỉnh độ sáng.
- [ ] Chơi thử đợt 1: độ sáng ban ngày / đêm, kích thước, cảm giác các nguyên tố, FPS khi đánh đông.
- [x] Biến thể (0.14.2): 6 loại hiệu ứng dùng nhiều nhất (Explosion 80 chỗ, Nova 73, Impact 61, Pillar 44, Ring 39, Flash 37) mỗi loại thêm 4 kiểu, giữ kiểu gốc là 0: Explosion = Mushroom / Shatter / Implode / Shock Dome; Nova = Starburst / Spiral / Petals / Pulse Rings; Impact = Cross / Dust / Pierce / Ripple; Pillar = Helix / Geyser / Light Shaft / Crystals; Ring = Double / Segments / Wave Wall / Fissure; Flash = Star Glint / Ring Flash / Sparkle / Dark Flash. 248 / 334 chỗ gọi được gán theo chủ đề chiêu (băng = tinh thể, đâm = xuyên, nện đất = nứt / vòm, hư không = co nổ...); vòng cảnh báo, lãnh địa, phép tự dệt giữ kiểu gốc. Server chọn bằng `Fx.v(kind, variant)`, packet MsgFx thêm 1 byte. Xem thử: `/uadebug fxtest <explosion|nova|impact|pillar|ring|flash> [0-4|all] [nguyên tố]`.
- [ ] Chơi thử biến thể: từng kiểu qua fxtest, rồi trong trận (boss, Legend Arts, Art vũ khí).
- [x] Đợt 2 (0.14.3): trúng đòn theo chất liệu mục tiêu: máu (thịt), ichor + bụi (xác sống), mảnh xương, tia kim loại nảy trên đất (golem, boss giáp, giáp ≥ 12), nhớt (slime, Plague Mother), khói linh hồn (vex, ghast, enderman, Void Stalker, Wraith, Mirror Lich), than hồng (blaze, magma, Infernal Brute), mảnh băng (stray, Frost Lich), dịch côn trùng; văng theo hướng đòn, nhiều hơn khi đòn nặng. Mục tiêu loé sáng 2 tick và nhún thân 4 tick. Đòn nặng (≥ 0,45) có sóng dội trên mặt đất và đất đá văng. Quái chết vỡ ra theo chất liệu, xác sống / linh hồn / xương bay lên một đốm hồn. Tất cả ở client, lấy từ packet hiệu ứng có sẵn (Impact, Spell Hit, Slash trúng mục tiêu); tối đa 8 lần văng mỗi tick. `/uadebug hits` bật / tắt.
- [ ] Chơi thử đợt 2: lượng máu / mảnh văng, độ loé, cảm giác đòn nặng, FPS khi đánh đông.
- [x] Đợt 3 (0.14.4): ngôn ngữ hình theo nguyên tố, áp ở các hàm vẽ nền của mesh nên mọi hiệu ứng đều nhận: quầng sáng băng thành lục giác, lửa thành lưỡi lửa uốn, sét thành ngôi sao gai nhấp nháy, đất méo thô, độc phập phồng, thánh quang có chữ thập tia; vành lửa mọc lưỡi lửa, vành băng có cạnh, vành đất gồ ghề, vành sét rung, vành arcane / sorcery đứt nét như rune; đường tia sét gãy khúc, lửa và gió lượn sóng; bóng tối vẽ lớp tối mờ bên dưới nên thành lõi đen viền tím (trừ vỏ lãnh địa). `/uadebug shapes` bật / tắt để so sánh.
- [ ] Chơi thử đợt 3: độ dễ đọc từng nguyên tố, bóng tối có quá tối ban đêm không, FPS.
- [x] Đợt 4 (0.14.5): khoảnh khắc lớn (kind 26 `Fx.CINE`, client `FxCine`). Lãnh địa mở: lõi hút vào, cột sáng, tường vành lan ra, tia sáng trên sàn, ánh sáng leo vách vỏ, dải đen điện ảnh và FOV giật rộng cho người ở trong. Lãnh địa tàn: vỏ rã thành mảnh rơi; bị phá: mảnh văng ra, sóng đất, loé, FOV thu hẹp. Biến hình dạng thú: hạt hút vào, xoắn ốc, vành. Boss sang pha: lõi hút, vành sóng 18 khối, vành tối xoay, cột sáng, vòm sốc, đất văng, dải đen, rung. Boss chết: co lại 1 s rồi nổ (cột sáng 48 khối, vòm, sóng 26 khối, tia, chữ thập loé, mảnh vỡ, hồn bay lên, loé, rung); boss lesser không có dải đen. Ultimate thật (dur ≥ 80): dải đen và FOV giật. Sửa lỗi cũ: loé màn hình (50) và viền tối (51) có bộ vẽ nhưng không bao giờ được gán, giờ chạy (loé tới 12 khối mờ dần theo khoảng cách, tối đa 0,6; viền tối chỉ người đứng tại điểm). `/uadebug cine` tắt dải đen và FOV.
- [ ] Chơi thử đợt 4: dải đen có vướng lúc đánh boss không, độ loé (lần đầu bật), FOV giật có gây chóng mặt không.
- [x] Đợt 5 (0.14.6): hiệu năng. Bộ điều tốc `FxPerf` đo thời gian khung hình và phần hiệu ứng chiếm; dưới 45 FPS mà hiệu ứng tốn trên 1 ms (và trên 8% khung) thì hạ chất lượng (0,3–1) mỗi nửa giây, trên 55 FPS thì nâng dần lại. Chất lượng nhân vào số hạt, ngân sách mỗi tick, trần hạt sống (600–3000), độ chi tiết mesh; dưới 60% thì sprite bỏ lớp phụ (tia trong, sao, quầng mảnh băng) và bóng tối bỏ lớp nền tối. Sprite ngoài 96 khối hoặc sau lưng camera không vẽ. Bỏ cấp phát mỗi khung trong `disc` và quét xác chết. `/uadebug quality auto|low|medium|high`, `/uadebug fxstats` (FPS, ms hiệu ứng, chất lượng, số hạt / sprite / mesh / job ở góc phải).
- [ ] Chơi thử đợt 5: bật `/uadebug fxstats` trong trận đông, xem FPS và chất lượng tự hạ có hợp lý không.
- [x] 0.14.7: Priest (cult) tìm được chỗ triệu hồi zombie trên địa hình gồ ghề (8 chỗ trong 3 khối, lệch ±1 khối, nền cứng); Contagion lây cho 3 kẻ địch gần nhất, quái thù địch trước thú. Selftest: check High Priest, trại bandit hồi sinh, Contagion không còn phụ thuộc địa hình ngẫu nhiên hay thứ tự chạy (3 lượt cuối đạt 468/468, mỗi check đạt ở mọi lượt kể từ khi sửa).

## Cổng hầm ngục (0.15.0)
Từ phản hồi người chơi: "mở cổng vô" thay vì đập lồng spawn dưới đất.
- [x] Chiều không gian riêng `ua_gate` (id 77, đổi bằng `gateDimension` trong balance.json, trùng id thì lấy id trống): chunk rỗng biome Void, tối, không thời tiết, không quái tự sinh, không hồi sinh ở đó. Mỗi lượt đi xây trong một ô riêng (64 ô cách nhau 1024 khối), dọn ô cũ trước khi xây, xây 3000 khối mỗi tick.
- [x] Cổng ở overworld: khung đá đen 5×6, mặt cổng xoáy màu theo hạng E–S, cột sáng mỗi 2 s thấy từ 160 khối. Cổng hoang mọc mỗi 40 phút (30% mỗi người chơi, cách 60–150 khối, nền phẳng, ngoài căn cứ clan, tối đa 3; trước là 20 phút, 35%, tối đa 6), hạng theo tuần của world. Gate Key (Shop bán E/D/C; boss phe rơi D/C 15%; boss LS rơi A/S 20%; dọn cổng 25% ra key hạng trên) mở cổng riêng trước mặt, không vỡ, tàn sau 1 ngày không dùng.
- [x] Vào cổng: người đầu tiên mở lượt, 30 s ai đứng gần cũng vào được (tối đa E3 D4 C4 B5 A6 S6), sau đó niêm phong; thành viên vào lại được, người cùng clan hoặc clan liên minh với ai đó bên trong vào được mọi lúc (không tính giới hạn). Một người bước vào phòng có khóa thì cả nhóm được kéo vào; ai tới sau hoặc chết rồi quay lại vào thẳng phòng đang đánh. Hạn giờ E10 D12 C15 B18 A22 S30 phút; hết giờ hoặc không ai trong cổng 2 phút thì thất bại, cổng hoang nghỉ 2 phút.
- [x] Bố cục theo seed: lưới ô 28 khối, đường chính từ phòng đầu tới phòng boss + 1–3 nhánh. Phòng 15×15 (boss 25×25), hành lang rộng 3, 8 chủ đề (Crypt, Legion Fort, Mutant Den, Mage Sanctum, Frost Vault, Inferno, Storm Spire, Void Rift) với bảng khối và quái riêng.
- [x] Loại phòng: Combat (2–3 đợt), Elite (đội trưởng / brute affix), Trap (ô sàn loé rồi nổ, chạy tới tấm nhấn giữa phòng), Puzzle (4 cột chiếu thứ tự, gạt sai ra quái và chiếu lại), Treasure (lính canh, 20% Mimic), Rest (hồi máu, mana mỗi người 1 lần), Mini-boss (A/S), Boss. Cửa rune đóng khi bước vào, mở khi dọn xong.
- [x] Boss: chủ đề phe dưới hạng A gặp boss phe (yếu ở E/D), còn lại boss LS theo chủ đề (yếu đi ở hạng thấp). Máu quái × hạng (1 / 1,4 / 2 / 2,8 / 4 / 6) × đội (1 + 0,35 mỗi người thêm), sát thương + 15% mỗi hạng.
- [x] Dọn xong: rương thưởng `gate_e`..`gate_s` (loot.json), Soul Coin mỗi người theo hạng (gấp đôi lần đầu dọn mỗi hạng), bảng `za_lb_gate`, cổng ra ở phòng boss, cổng overworld đóng, 3 phút sau hầm ngục sập.
- [x] Cổng vỡ: cổng hoang để quá E5 D4 C3 B3 A2 S2 ngày thì vỡ, báo cả server; khi có người trong 64 khối ra 3 đợt quái cách nhau 30 s rồi boss bước ra; giết boss thì cổng đóng và để lại rương.
- [x] Luật trong cổng: không phá / đặt khối (trừ creative), nổ không phá khối, quái không phá tường; chết trong cổng giữ đồ và cấp; thoát sớm bằng `/uagate leave` hoặc ngồi xuống trên cổng ra (mất thưởng); đăng nhập vào cổng đã mất thì về chỗ cũ; quái sót của lượt cũ tự biến mất khi chunk tải lại.
- [x] HUD một dòng (hạng, chủ đề, phòng, giờ, số người), Gate Compass, `/uagate leave|info`, op: `list|spawn|break|clear|tp|enter`. GuideBook chương Gates. `GateSelfTest` 52 check (tổng 520). Sau khi sửa check nền phẳng (nền test từng rơi vào biome sông/biển), 3 lượt cuối đạt 520/520. Check cũ "camp re-populated" từng trượt 1 lượt (4/5 bandit), chưa rõ nguyên nhân.
- [x] Hiệu năng xây (2026-12-10): bản đầu đặt 3000 khối mỗi tick bằng `setBlockState` (tính ánh sáng từng khối), chunk của chiều không người bị dỡ rồi nạp lại liên tục, server tụt 2–3 s mỗi lần vào cổng. Giờ khối thường ghi thẳng vào `ExtendedBlockStorage` như worldgen, đèn và rương đặt cuối theo đường thường, tính lại heightmap mỗi chunk và gửi lại cho client đang xem, tối đa 8 ms mỗi tick, `canDropChunk` giữ chunk của ô đang xây / dọn. Hai hầm ngục (34 nghìn khối) xây xong trong khoảng 3 s, không còn "Can't keep up"; lần đầu xây ở mỗi ô tạo file region (1 tick khoảng 60 ms, một lần mỗi ô). Selftest 521/521 ba lượt.
- [ ] Chơi thử: dịch chuyển thật vào và ra, cảm giác từng loại phòng, độ khó theo hạng, mod ngoài có sinh vật thể lạ trong chiều không, ánh sáng trong phòng.
- [ ] Đo hiệu năng toàn mod trên server thật khi đông người (Spark hoặc `/forge tps`).

## Hiệu năng server (0.15.1)
- [x] `PerfSelfTest`: cảnh tải trong selftest, 4 người chơi giả (3 người tung Meteor / Chain / Barrage, cả 4 chém), tick người chơi của Forge chạy cho họ, 2 cửa sổ 30 s (đêm thường, Blood Moon); đo thời gian tick server và lấy mẫu stack luồng server mỗi 2 ms (hàm của mod, mọi hàm, hàm mod sâu nhất, hàm lá) ghi vào log với tiền tố `PERF`.
- [x] Kết quả trước khi sửa: đêm 5,3 ms / tick, Blood Moon 7,9 ms. Mã riêng của mod dưới 5% thời gian bận; phần lớn là AI tìm đường và va chạm của vanilla theo số quái, và orb XP (24% ở Blood Moon).
- [x] Sửa: quái chết rơi 1 orb XP (vanilla 2–4, tổng XP giữ nguyên); quái phe đánh xa, cung thủ bandit, lính bắn của clan tìm đường lại mỗi 10 tick thay vì mỗi tick; `ZType.of` không chép mảng `values()` mỗi lần; ô hầm ngục đặt giữa một file region.
- [x] Sau khi sửa: đêm khoảng 3 ms, Blood Moon khoảng 5,5 ms, không tick nào quá 50 ms. Selftest 523 check.
- [ ] Nếu server thật vẫn nặng khi Blood Moon: giảm trần zombie (`balance.json`), hoặc giảm tầm truy đuổi Blood Moon (48 khối, đường dài hơn = tìm đường tốn hơn).
- [ ] Check "gates fit on level ground" còn trượt ngẫu nhiên (khoảng 1/5 lượt), chưa rõ lý do (không phải địa hình: nền thử đã đặt lơ lửng ở y=200); `Gates.siteWhy` đã ghi lý do vào thông báo check, xem lần trượt tới.

## Elite & Boss (0.16.0)
Từ yêu cầu "thêm nhiều elite với boss hơn".
- [x] Gặp nhiều hơn: elite 6% + 1,5%/tuần, tối đa 25% (balance.json `eliteBase/elitePerWeek/eliteMax`, file cũ còn số mặc định 3%/1%/12% tự đổi sang số mới). Affix thứ 2 từ tuần 2 (1/3), thứ 3 từ tuần 6 (1/4), không trùng.
- [x] `Affixes.java` dùng chung cho zombie, quái phe, bandit; mask lưu VARINT (zombie lưu byte ở bản cũ vẫn đọc được). Elite to hơn ×1,1, có hạt bao quanh.
- [x] 6 affix mới: Blinking (lướt ra sau lưng từ xa), Thorned (phản 25% cận chiến), Summoner (gọi 2 quái thường, tối đa 4), Frozen (đòn làm chậm, nổ băng khi chết), Enraged (dưới 40% máu: +40% sát thương, +25% tốc độ), Mending (hồi 5% cho đồng loại trong 8 khối).
- [x] Champion: 3 affix, máu ×4 (quái phe ×4,4), to ×1,25, thanh máu boss vàng, chắc chắn rơi relic shard. Gặp ở Blood Moon (`championBloodMoon` 5%), chief trại bandit cấp 3, cổng hạng B trở lên.
- [x] Quái phe elite (`eliteFaction` = 0,8 × tỉ lệ zombie, mỗi hang ổ 1 lính canh elite, đội trưởng cổng có affix thật); bandit elite (trại cấp 2+ có 1 elite, raider 20% `banditRaidElite`). Coins, quest "elite", relic, chữ ký, cấp vũ khí đều tính elite mọi loại.
- [x] Boss lang thang: đêm thường 15% (`roamingBossChance`) một boss lớn xuất hiện cách một người chơi 48–64 khối, báo hướng; bình minh mà chưa ai đánh thì rời đi. Boss Night mỗi 7 ngày (`bossNightEvery`).
- [x] 3 boss mới (11 boss): Crimson Matriarch (máu, rừng rậm ban đêm: giáo máu, dây hút máu đứt ở 10 khối, vũng máu, dơi, lướt ra sau, Blood Frenzy hồi máu theo đòn), Gale Sovereign (gió, Y 90+: lốc xoáy di chuyển, gió hình nón, mưa lông vũ, kéo rồi đập, bổ nhào, bão chỉ chừa vùng lặng xoay, chặn 25% đạn), Fallen Seraph (thánh, trời trống ban ngày: lưới cột sáng, tia quét 120°, khiên thánh ×0,2 sát thương tới khi bị phá posture, vòng thánh hoá, kiếm bay, Final Judgement với 3 chỗ trú). Model, texture, sigil + công thức, GuideBook.
- [x] Selftest: `EliteSelfTest` (tỉ lệ, từng affix, NBT cũ, champion, quái phe, bandit, trại cấp 3), `BossSelfTest` (3 boss chạy đủ 8 chiêu vào người chơi giả, đổi phase, khiên, rơi Mythic Core, boss lang thang, lịch Boss Night). Tổng 574 check, 3 lượt cuối đạt 574/574. Hiệu năng: đêm 3–4,4 ms / tick, Blood Moon 5–11 ms (0.15.1: 5,5 ms), không tick nào quá 50 ms trừ một lần 50,2 ms.
- [x] Lỗi tìm ra khi test: đòn cận chiến trễ của mob lên người chơi (`CombatActive`) bỏ qua hiệu ứng khi trúng, nên zombie biome (Frost, Husk, Bog, Cinder) và Vampiric/Frozen chưa từng tác dụng lên người chơi thật; bandit hồi sinh kẹt đầu trong tường lều rồi chết ngạt; tên lạc của cung thủ khiến brute quay sang giết đồng bọn (giờ bandit không làm hại nhau); boss lang thang chỉ thử một người chơi (người đó ở biển thì mất lượt), giờ thử lần lượt từng người.
- [ ] Chơi thử: dáng và texture 3 boss, độ khó, độ dày elite trong một đêm thật, cảm giác Blinking / Summoner.

## Animation đòn đánh (0.17.0)
Từ yêu cầu "động tác đánh rõ ràng như game open world để parry có tác dụng".
- [x] `MobAnim` + `MobAnimClient`: clip keyframe dạng Bedrock/Blockbench trong `assets/undyingarcana/animations/*.json`. Server đọc cùng file nên sát thương nổ đúng mốc `hit` của clip. Clip đồng bộ bằng 1 key VARINT (id + số thứ tự). Thân nghiêng quanh hông, tay theo thân, bone `root` di chuyển cả người.
- [x] `CombatActive`: bỏ độ trễ cố định 7/9 tick. Đòn theo clip: lấy đà → glint vàng 6 tick trước đòn → trúng → hồi đòn (quái đứng yên tới hết clip). Từ lúc glint quái khoá hướng; người chơi phải trong hình nón 80° và trong tầm, né ngang là trượt. Trong lúc vung quái chậm còn 30%, xoay tối đa 10°/tick.
- [x] Đòn đỏ (`hit_red` / `ua_unparryable`): không parry, không đỡ được, chỉ né. Combo: mỗi nhát một glint, parry nhát giữa không làm quái choáng, nhát cuối mới làm choáng (clip `biped.stagger`, quái không đánh được tới hết clip).
- [x] Làm thử: Walker (cào, bổ giữ đà), Brute (đập giữ đà, quét, tóm đỏ), zombie còn lại dùng `zombie.swipe`, Legionary (chém, đập khiên), người khác dùng `human.slash`, Bandit Thug (combo 2 nhát), Bone Colossus (chém đôi tay; cú đập đất đỏ). Crawler, nhện, lợn, silverfish và boss khác giữ đòn hẹn giờ cũ (10/12 tick, glint 6 tick trước).
- [x] `tools/anim_preview.py`: dựng GIF từ file clip (cùng phép tính bone như game), có mốc glint/đòn; GIF ở `tools/preview/`.
- [x] `AnimSelfTest`: clip đọc được, bone hợp lệ, đòn nổ đúng tick, parry trên glint chặn được, parry sớm vào đòn giữ đà trượt, đòn đỏ không parry được, combo cần parry từng nhát, né ngang trượt, Colossus.
- [x] Bạn chơi thử bản pilot: ổn, làm tiếp.
- [x] Đợt 2, đủ 9 loại zombie: Runner (combo 2 nhát, chồm vồ khi ở xa), Crawler (chồm lên rồi cắn), Screamer (xô hai tay), Spitter (cào), Bloater (ngả người giữ đà rồi húc bụng), Armored (giơ tay chặt giữ đà, đập khiên), Necromancer (giơ gậy rồi nện). `tools/anim_preview.py` dựng đúng dáng đứng, khiên, gậy, bụng và tư thế bò của từng loại.
- [x] Đợt 3, quái phe và bandit: Cultist (đâm dao 2 nhát), Priest và Rogue Mage (giơ gậy rồi nện), Bone Archer và Bandit Archer (đá khi bị áp sát), Standard-Bearer (kéo vũ khí ra sau, giữ, quét ngang), Bandit Brute (giơ rìu hai tay, giữ, bổ), Bandit Chief (combo 3 nhát: chém, chém ngược, đâm). Thân không phải người cũng có động tác: Mutant Boar (húc hất đầu lên; cú lao giờ có 14 tick cào đất, cúi đầu, chớp đỏ, trúng là đòn đỏ), Mutant Spider (cắn; chồm lên giơ chân trước rồi vồ), Deep Burrower (ngóc đầu rồi lao).
- [x] Đợt 4, Warlord và 11 boss: mọi chiêu boss đều lấy đà bằng một tư thế kéo dài D tick rồi đánh khi hết D, nên `EntityLSBoss.playAnim` tự nháy glint 6 tick trước: vàng khi giơ vũ khí (1), đỏ khi niệm phép, thủ thế lao, gom lực nhảy (3, 6, 9, 10). Đòn trong cửa sổ đỏ (glint + 20 tick) không parry hay đỡ được, kể cả vòng phép `telegraph`. Không phải sửa 184 chỗ gọi chiêu.
  Động tác: 4 dáng (nặng: Infernal Brute, Bone Colossus, Plague Mother; phù thuỷ: Frost Lich, Mirror Lich, Thunder Warden, Gale Sovereign; kiếm sĩ: Undying King, Fallen Seraph, Warlord; nhanh nhẹn: Void Stalker, Crimson Matriarch) × 9 tư thế chiêu, clip kéo giãn theo đúng thời gian của tư thế nên khớp với lúc gây sát thương. Có thể thêm clip riêng `boss.<id>.s<n>` cho từng boss sau. Choáng (5) giữ dáng cũ. Zombie Warlord có đòn riêng (bổ giữ đà, combo 2 nhát).
  Sửa lỗi: model boss bỏ qua clip khi chưa có tư thế nào (cú đập đỏ đầu tiên của Colossus có thể không hiện).
- [x] Đợt 4b, mỗi boss một bộ động tác riêng: bỏ 4 dáng dùng chung. Server đồng bộ thêm chiêu đang dùng (`ANIM_MOVE`), client chọn clip `boss.<id>.m<chiêu>.s<tư thế>`; 192 cặp chiêu–tư thế mà code 11 boss gọi đều có clip riêng (đọc thẳng từ mã nguồn bằng `tools/usage.py`, selftest giữ danh sách), cộng đòn cận chiến riêng `boss.<id>.s1/s2` cho cả Warlord. Clip đánh nối tiếp clip lấy đà của chính chiêu đó (không blend), chạm đích ở ~8% thời gian = tick gây sát thương.
  Bộ sinh: `tools/make_clips.py` + `tools/boss_clips.py`; tay được ghi theo ý đồ (độ nâng, độ dang) rồi đổi sang Euler Z·Y·X, nên tay giơ cao dang rộng không còn gập vào trong.
- [x] Đợt 5: phát hành 0.17.0 (SERVER_CHANGES §67, HUONG_DAN_CHOI.txt mục 3, triển khai lên server và gói client).

## Model mới và chuyển động người chơi (0.18.0)
Model khối tay cũ thay bằng model Blockbench (`assets/undyingarcana/geo/<id>.geo.json`, mod tự đọc, không thêm
mod phụ): có khuỷu tay, đầu gối, giáp, vũ khí là bone riêng, lớp phát sáng. Texture pixel-art tự sinh. Người chơi
có dáng đứng, thủ thế, bước, chạy riêng theo loại vũ khí, cùng nhảy, rơi, tiếp đất, giật khi trúng đòn và né.
- [x] Đợt 1 (làm thử):
  - Bộ đọc `GeoData`/`GeoModel`: bone chuẩn của biped để clip 0.17 chạy nguyên; pivot cũ dời sang khớp của model mới; khuỷu và gối gập theo bước. Thiếu file geo thì dùng model cũ.
  - Lớp phát sáng: lava và mắt sáng trong tối.
  - Model Infernal Brute (búa obsidian, sừng, khe lava) và Walker (áo rách, hàm trễ).
  - `PlayerMotion` + 25 clip `player.*` cho 4 nhóm vũ khí (tay không, kiếm, vũ khí nặng, pháp).
  - Né có pose 60–63, đồng bộ cho người khác thấy.
  - Công cụ: `tools/geo_gen.py` (model + texture), `tools/geo_render.py` (xem trước có texture), `tools/player_clips.py`.
- [x] Đợt 2: 8 zombie còn lại (`tools/geo_zombies.py`):
  - Runner: áo hoodie, quần thể thao sọc, giày, mắt đỏ.
  - Crawler: da tái, lộ sườn và xương sống, ruột thòng, chân cụt trên gối, hàm há.
  - Brute: lưng gù, tạp dề đẫm máu, còng sắt đứt xích ở tay phải.
  - Screamer: váy rách, tóc dài che gáy, hàm há rộng.
  - Spitter: mụn axit phát sáng, túi axit ở họng và lưng.
  - Bloater: bụng phình có đường khâu, mụn mủ sáng.
  - Armored: mũ có khe mắt đỏ, giáp tấm và lưới xích, khiên tháp là bone riêng.
  - Necromancer: đầu lâu mắt tím trong mũ trùm, áo choàng viền vàng, trượng pha lê.
- [x] Đợt 3: quái phe, bandit, NPC clan, pháp sư; lợn, nhện, silverfish đột biến (`tools/geo_humans.py`):
  - `GeoHuman`: người và xương trên khung biped vanilla (giáp và đồ cầm tay vẫn khớp), có khuỷu và gối.
  - `GeoBeast`: thú không có bone biped. Lợn rừng đi bốn chân, nhện 8 chân có gối, sâu đào hang có thân đốt uốn lượn. Clip đòn của thú chạy trên tư thế nghỉ của model.
  - Phe: Cultist (mũ trùm đỏ, mắt đỏ sáng), Priest (mũ sừng, áo tím viền vàng), Rogue Mage (áo sáng màu để nhuộm theo nguyên tố). Legionary (mũ có chỏm đỏ, giáp gỉ), Bone Archer (mũ trùm rách, ống tên), Bearer (xương đen, sừng, mắt xanh sáng, cờ sau lưng). Lợn rừng có nanh, bờm gai, giáp xương; nhện có nọc phát sáng; sâu đào hang có vỏ đá và hàm kìm.
  - Bandit: thường (khăn đỏ che mặt), cung thủ (mũ trùm xanh, ống tên), brute (vai gai, râu đỏ), thủ lĩnh (áo khoác đỏ, bịt mắt, mũ); lính đánh thuê (giáp ngực, áo choàng xanh).
  - NPC clan: guard (tabard xanh), archer, healer (áo trắng chữ thập đỏ), smith (tạp dề da), merchant (mũ lông chim), farmer (mũ rơm, quần yếm), miner (mũ có đèn sáng).
  - Pháp sư 5 hệ: lửa, băng (gai băng ở vai), sấm (vòng vàng), hex (mũ phù thủy, chuỗi sọ), arcane; rune phát sáng theo hệ.
- [x] Đợt 4: 10 boss còn lại và Warlord (`tools/geo_bosses.py`). Giữ dáng cũ và tư thế nghỉ nên các chiêu đọc như cũ; vũ khí là bone dưới cẳng tay phải (Warlord vẫn cầm kiếm sắt là đồ cầm tay):
  - Bone Colossus: xương cát, sọ có sừng, mắt hổ phách, lồng sườn hở, gai sống lưng, chùy xương đùi.
  - Plague Mother: mụ phù thủy xanh ủ bệnh, mũ trùm rách, mũi dài, vuốt, túi trứng phát sáng trên lưng.
  - Frost Lich / Mirror Lich: sọ trong mũ trùm, vương miện gai pha lê, áo choàng viền rune, trượng pha lê. Mirror Lich có thêm hai tấm gương bay bên vai.
  - Thunder Warden: golem đá có vân sét xanh phát sáng, vai to, ba cột thu lôi trên lưng.
  - Gale Sovereign: mặt nạ trắng mắt ngọc, mũ lông vũ, áo choàng ngọc, dải gió sau lưng, vòng tay phát sáng.
  - Undying King: vua zombie mắt đỏ, vương miện vàng có ngọc, áo choàng đỏ viền lông chồn, giáp ngực vàng, đại kiếm có rãnh đỏ.
  - Fallen Seraph: giáp vàng xỉn, khe mắt sáng, vòng hào quang, cánh lông vũ đầu đen (giữ pivot và góc cánh cũ cho clip), kiếm sáng.
  - Void Stalker: thân hư không lấm tấm sao tím, đầu dài nhiều mắt, sừng, gai lưng, vuốt dài.
  - Crimson Matriarch: ma cà rồng da tái, mắt đỏ, tóc búi, vương miện ruby, cổ áo cao, áo choàng đen, váy đỏ thẫm.
  - Zombie Warlord: mũ sắt có sừng, giáp tấm và lưới xích dính máu, vai gai, áo choàng đỏ rách.
- [x] Đợt 4b (pilot2): animation boss và người chơi không còn giống nhau. Trước đó 151/256 clip boss có bản gần y hệt ở boss khác (cùng khuôn tư thế, cùng nhịp), khuỷu tay thẳng.
  - `boss_clips.St`: tính cách từng boss phủ lên mọi clip: nhịp lấy đà, lấy đà ngược, vung quá rồi bật lại, nảy sau cú đập, rung, chuyển động gối nhau khi niệm, bay lơ lửng, nét thẳng (Warden, Mirror Lich), về thế thủ (Stalker), dáng đứng.
  - Clip điều khiển khuỷu tay (gập khi lấy đà, giơ cao thì gập ít), vũ khí / trượng, hàm (Brute, Colossus), áo choàng (Warlord), cổ áo (Matriarch), dải gió (Gale) trễ theo thân, gương Mirror Lich.
  - Khoảng 60 chiêu viết lại thành động tác riêng (Colossus chém chéo một tay, húc vai, dậm chân trái, rã xương rồi ráp lại; King kiếm hai tay, cắm kiếm; Seraph lao chém, bọc cánh rồi bung; Stalker chém xuyên, vồ, co tròn rồi bung; Matriarch ôm mình rồi bung tay, vung tay ngược; Warden quỳ chống nắm đấm, cắm giáo; Brute đấm ngực rồi gầm…).
  - Người chơi: 4 nhóm đứng / đi / chạy tách hẳn (tay không dồn một chân, kiếm đứng nghiêng tay chống hông và chạy kéo kiếm sau lưng, vũ khí nặng vác vai cả khi chạy, phép đứng thẳng chống gậy).
  - `tools/clip_diff.py` và selftest: hai boss không có clip nào gần hơn 9–10° (hiện gần nhất 10,1°, trung vị 13,9°), các nhóm vũ khí của người chơi cách nhau ≥ 12° (hiện 14,2°).
- [x] Đợt 5 (pilot3): người chơi.
  - **14 nhóm di chuyển**, mỗi nhóm vũ khí (`WeaponKit` archetype) một bộ idle / combat / walk / run riêng: iai tay đặt chuôi kiếm bên hông, fencer đứng nghiêng tay trái sau lưng, dual hai lưỡi cầm thấp, crusher hai tay chống chùy, reach giáo dựng / chĩa ngang khi chạy, lance kẹp nách, chain quả chùy xích lủng lẳng bên sườn, thrown tay cầm sẵn để ném, bow đứng nghiêng, gun ghì súng ngang ngực.
  - `PlayerMotion.groupOf(arch)` = archetype; `MobAnim.PLAYER_GROUPS` có 14 nhóm theo thứ tự `WeaponKit`.
  - Selftest: mỗi trạng thái của hai nhóm bất kỳ cách nhau từ 7° trở lên, cả 4 trạng thái gộp lại từ 12° trở lên. `tools/clip_diff.py` kiểm tra giống vậy.
  - **Đòn vũ khí có sức nặng** (`weapon_anim.py` `weighted()`, hệ số `WEIGHT` theo nhóm):
    - lúc vung: hông gồng sâu hơn, dồn lên chân sau;
    - lúc chém: bước chân tới, người đổ về trước;
    - sau đó: vung quá đà rồi dừng hẳn, tư thế hạ thấp, mới về thủ thế.
    - Hit-stop và mốc trúng đòn giữ nguyên.
  - **Dáng phép theo nguyên tố** (`SpellAnim.chargePose` / `thrustPose`):

    | Nguyên tố | Gồng | Phóng |
    |---|---|---|
    | Lửa | ôm quả cầu bên hông phải | hai tay đẩy thẳng |
    | Băng | hai tay dang thấp, đứng im | hai bàn tay ép ra trước |
    | Sét | tay phải giơ lên trời | quật xuống chỉ vào mục tiêu |
    | Gió | hai tay xoay vòng | quét ngang |
    | Đất | khom người, nắm tay xuống đất | đấm xuống |
    | Bóng tối | che mặt, tay kia vuốt ra sau | cào tới |
    | Ánh sáng | hai tay giơ chữ V | hạ xuống mục tiêu |
    | Độc | chụm tay trước bụng | hất tay ném |

    Phép đôi (combo) theo nguyên tố đầu.
  - **Execution**: pose 64 (`CombatActive.POSE_EXEC`). Clip `player.execute` 0,8 s: gồng, bật lên, cắm xuống rồi quỳ một gối, đứng dậy. Server gửi cho người chơi và những người xung quanh.
- [x] Đợt 6: phát hành 0.18.0 (SERVER_CHANGES §68, HUONG_DAN_CHOI.txt, sách hướng dẫn: dáng theo vũ khí, Execution, dáng phép; triển khai lên server và gói client).
- [x] 0.18.1 (SERVER_CHANGES §69): giết quái cộng lại XP vũ khí. `isTarget` loại con hết máu nên `WeaponLevel.onDeath` luôn bỏ qua; sự kiện chết dùng `SkillShapes.isFoe`. Test giết zombie thật, Warlord và boss ở máu 0.

## Các bản 0.31.0 đến 0.36.0

Từ 2026-12-22 đến 2026-12-24 số bản đứng yên ở 0.31.0 dù đã qua nhiều đợt. Số được chia lại theo đợt như dưới đây. Chỉ 0.36.0 được đóng gói; ghi chú phát hành gộp ở `curseforge/changelog_0.31.0_to_0.36.0.md`.

| Bản | Nội dung | Commit cuối |
|---|---|---|
| 0.31.0 | Lãnh địa lớn và kín, rèn trong thế giới, Mythic, Water Dispenser, sửa cổng hầm ngục | `a1a0c2a` |
| 0.32.0 | Âm thanh nhiều lớp và nhạc | `d39b9fb` |
| 0.33.0 | Nồi, chảo, thớt | `ea27117` |
| 0.34.0 | Hướng dẫn từng bước, Training Dummy | `53a572b` |
| 0.35.0 | Cốt truyện, đủ năm đợt | `cb49aec` |
| 0.36.0 | Sửa hiển thị và polish: boss, đòn đánh, hầm ngục, trại, chơi nhiều người | bản hiện tại |

## Gỡ mod quái ngoài
Server còn 24 mod quái/liên quan. Có thể gỡ sớm vì trùng chức năng elite affix của mod: Champions, Rough Mobs 2
(Rough Mobs 2 còn gây lag worldgen ở Nether). Progressive Bosses xem lại khi có boss phe. Mỗi lần gỡ: thử trên world test trước.

## Đã chốt (2026-12-07)
1. Bảo vệ khối: khóa hết với người ngoài clan và liên minh (không phá/đặt khối, không mở rương, cửa, máy móc). Đồng minh dùng theo quyền khách.
2. Quan hệ clan: chỉ hợp tác PvE. Không có chiến tranh clan; thành viên và đồng minh không gây sát thương nhau.
3. Công thành Blood Moon: có. Shrine có máu, zombie trong vùng nhắm vào Shrine; vỡ = mất chặn spawn tới sáng.
4. NPC: 6 loại như mục NPC ở trên.
