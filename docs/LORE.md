# Lore notes — what the mod takes from *To Be Hero X*

Research done in December 2026 from public sources (wiki pages, reviews, forums).
Where sources disagree or are vague, the mod picks a playable reading and says so here.
Spoilers for season 1.

## The world

| In the anime | Certainty | In the mod |
|---|---|---|
| Everyone's **Trust Value** is shown on their wrist; it is how much the public believes in them. | well sourced | `herox_trust` scoreboard (tab list) + Trust Meter item + action bar. |
| Heroes' powers come **from** public trust. Zero trust → no powers. | well sourced | Trust ≤ 0 → *Powerless*, emblems refuse to work (`NoTrust`). |
| Trust is earned by being **seen** saving people; heroes perform for the public. | well sourced | Kill hostile mobs (more for bosses/raids); +2 every 30 s while villagers are within 24 blocks. |
| **Fear Value** creates villains (the *Spotlight Organization* exploits it). | well sourced, mechanics vague | Hurting villagers/golems/players/pets gives Fear; Fear ≥ 50 and above Trust → *Villain*: your powers spread Darkness. Fear decays 1 every 60 s. |
| Heroes compete in a **top-10 ranking**; #1 is called **X**. | well sourced | `/herox ranking`; the top player with ≥ 1000 Trust is crowned X, only X can use the X emblem. Losing first place takes the emblem's power away. |
| Lin Ling inherits the **Nice** persona (Nice 2.0) via a fabricated story; trust makes the lie real. | well sourced | An X who loses the crown falls back to Nice. Using any emblem with no hero picked makes it your hero. |

## The heroes

| Hero | What the wiki says | Mod power (on right-click of the emblem) |
|---|---|---|
| **Nice** | Flies at superhuman speed; immense strength, speed and reflexes; **body armor creation** (golden bracelet); ballet-based fighting; **power amplification** (a pose, golden aura, lost when hit). | Burst upward + glide, speed, strength, jump; golden armor (absorption); a 5 s golden aura (glowing + much stronger strength); a gauntlet punch on the nearest hostile within 5. |
| **Lucky Cyan** | Perfect luck, **never misses**; blesses others (touch, song); **energy arrows** from her guitar-bow; spray-paint **barriers** and **luck spray**; enchanted **locating yo-yo**. | Luck + a spray barrier (absorption) for her and players within 8; arrows that always hit the nearest hostiles (1 + tier, max 3); hostiles within 24 glow (the yo-yo). Nothing random. |
| **Queen** | *The Law of All Things*, inside her domain only: **flight**, **levitation** and telekinesis of others, **"Stop"**, **"Kneel"**, **"Shield"**, **"Lock On"**, **"Meteorite"**, **"Rush"**; enhanced durability and recovery. | She flies and glides, regenerates, Shield (absorption + resistance); hostiles in radius 8+2/tier float and are stopped (slowness VII); spears (with a golden circle) hit the nearest 1 + tier of them. |
| **Ghostblade** | Superhuman strength, speed and leaps; blades and CQC; resists Fear; **mute**; **misophonia** (crowds). Espionage skill; **no invisibility**. | Speed + jump boost, slashes every hostile nearby, clears Darkness; silent. If >= 6 entities are near he gets nausea. |
| **Dragon Boy** | **Pain-induced strength** (doubles with damage, **not** self-inflicted); **energy strikes** (returns it as flames); **transformation** after a severe beating; **Dragon Punch** in that form; **Fear Rejection**. | Strength grows with damage taken lately; counter-attack on hostiles within 6 deals twice the damage taken (8/20/40/80); at 40+ HP taken he transforms (resistance III + glowing). Clears Darkness. The game can't tell self-inflicted damage apart, so that weakness is not modeled. |
| **Loli** | **Gecko armor** (immune to Trust and Fear), strength gauntlets (rockets, adhesive), **rocket bat**, **missiles with sticky adhesive** (pins the target), holographic shields, air bags, laser cannons. | Resistance, strength II, absorption (shields), jump, slow fall, haste; rocket-bat hit that launches the nearest hostile; missiles on the 2 nearest within 16 that also pin them (slowness VII); clears Darkness. Works at any Trust. |
| **Johnny** (Little / Big) | Little Johnny talks to and controls animals (his animal is the wolf); throws a tomahawk, **boomerang** and **smoke bombs** (physically weak). Big Johnny is an alien immune to Trust and Fear who turns into a berserk monster. | Alternates: Little Johnny calls tamed wolves, throws his boomerang at the nearest hostile and a smoke bomb (blindness within 6); Big Johnny gets strength/resistance/speed and clears Darkness, but 1 in 4 times loses control (nausea, hunger). |
| **Ahu** | Circus dog with trust-given intelligence and speech; several humanoid forms with different fighting styles; tricks: **dancing, high diving, axe throwing, karate chops, fire breathing**. | Cycles personas: acrobat (speed, high jump, slow fall, axe throw) -> karate (strength, chops the 2 nearest within 4) -> fire-breather (fire resistance, flames burn hostiles within 7). |
| **X** | His power does **not** come from Trust or Fear (the mod still crowns him by rank); *ideogenesis*, triggered by a snap: teleport and dimension travel, **2D/3D**, **paper** and **shadow** (flattens enemies), matter manipulation, no dizziness. | A snap that flattens (heavy damage + slowness V) the 3 nearest hostiles within 8, then teleports 12 blocks where you look, regeneration/strength/resistance/speed, clears nausea; hostiles within 16 glow and weaken. Only the crowned X can use it. |

Powers were rebuilt from the full Abilities sections of each hero's To Be Hero X Fandom wiki page (December 2026). Things
vanilla Minecraft can't do (2D flattening, shapeshifting, Big Johnny's giant form) are approximated with
damage, effects and teleports; the mod keeps the spirit, not a frame-by-frame copy.
Villains (Cheng Yaojin, God Eye/Enlighter, Bowa) are not playable in 0.1; being a Villain is a
state any player can fall into.

## Sources

- [To Be Hero X — Wikipedia](https://en.wikipedia.org/wiki/To_Be_Hero_X)
- [To Be Hero X Wiki (Fandom)](https://to-be-hero-x.fandom.com/) — pages *Trust Value*, *Queen*, *Ghostblade*, *Dragon Boy*, *Ahu*
- [TV Tropes — To Be Hero X](https://tvtropes.org/pmwiki/pmwiki.php/Anime/ToBeHeroX)
- Anime News Network, review of episodes 1–3
- Articles on CBR, Sportskeeda, Soap Central, FandomWire, BoomZapPow and Otaku Mantra about the
  ranking, Trust Value and the heroes' powers
