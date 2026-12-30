# GAME_DESIGN.md — GENDEV RUPIAH SNAKE

## Vision
An energetic, funny, 100% offline cartoon arcade snake arena where players collect stylized virtual Indonesian Rupiah banknotes, outsmart human-like AI bots with distinct personalities and rivalries, deposit earnings into a protected Bank, trigger hilarious combat items and secret combos, and survive chaotic random arena events.

## Virtual Rupiah Food System (Clearly Stylized Game Currency)
All banknotes are colorful cartoon virtual game currency — never presented as real money.
- **Rp5.000** (Warm Ochre/Gold note) — 5 pts, common spawn (42%)
- **Rp10.000** (Royal Plum note) — 10 pts, common spawn (27%)
- **Rp20.000** (Emerald Jade note) — 20 pts, uncommon spawn (16%)
- **Rp50.000** (Ocean Cobalt note) — 50 pts, rare spawn (11%)
- **Rp100.000** (Crimson Ruby note) — 100 pts, epic shimmering spawn (4%)

## Economy: Wallet vs. Bank
- **Wallet**: In-match earnings carried into the arena. A percentage drops as collectible Rupiah bills on defeat!
- **Bank**: Permanently protected savings stored in local Room SQLite. AI bots can never steal Bank funds.
- Players can bank their match Wallet directly from the results screen or pause menu to buy items, skins, and pets.

## Human-Like AI & Dynamic Difficulty
8 personalities decoupled from skill tiers:
- **Personalities**: Pemula, Penjelajah, Pemburu, Defensif, Agresif, Licik, Profesional, Master
- **Initial Mix**: 25% Pemula, 35% Menengah, 25% Pintar, 12% Profesional, 3% Master
- **Behavior Tree + Utility AI**: Perception radius limits, human reaction timers, controlled steering noise, rival grudge tracking, bot wallets & item purchases, combo execution, and fair dynamic difficulty adjustment based on player performance.

## 12 Funny Items & 4 Secret Combos
Starter/Tactical: Sarung Tinju, Kulit Pisang, Pegas Kejut, Bubble Shield, Magnet Rupiah, Mode Hantu, Bom Kentut, Roket Bokong.
Legendary: Mahkota Raja, Petir Pelangi, Lubang Hitam, Napas Naga.
Secret Combos:
1. **Super Dash** = Roket Bokong + Petir Pelangi
2. **Money Vacuum** = Magnet Rupiah + Golden Treasure (active event)
3. **Ghost Chaos** = Bom Kentut + Mode Hantu
4. **Super Punch** = Sarung Tinju + Pegas Kejut

## Random Arena Events
- **Money Rain**: Shower of high-value Rupiah bills in a highlighted zone.
- **Golden Treasure**: Giant glowing chest erupting into bonus bills + enables Money Vacuum combo.
- **Danger Zone**: Contracting hazard ring with clear warning pulse.
- **Lucky Meteor**: Glowing meteor drops rare Rp100.000 & Rp50.000 jackpot bills.

## 6 Playable Modes
Classic · Chaos · Giant Battle · Survival · Team Battle (Red vs Blue) · Boss Battle (Naga Sultan)
