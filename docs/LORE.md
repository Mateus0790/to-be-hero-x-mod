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

| Hero | What the sources say | Mod power (on right-click of the emblem) |
|---|---|---|
| **Nice** | Flight, speed, strength; the people's favourite. | Burst upward, slow falling glide, speed, strength, jump boost. |
| **Lucky Cyan** | Supernatural luck: things simply go her way. | Luck + a random blessing; chance (35% + 15%/tier) that lightning strikes the nearest hostile. |
| **Queen** | "Law of All Things" domain with rules; golden *Shield* barrier; levitation; "Iron Rule". | Absorption + resistance (Shield); hostiles in radius 8+2/tier float and slow down (her rule). |
| **Ghostblade** | Superhuman speed with knives; can't stand crowds and noise. | Speed + invisibility, slashes every hostile nearby (`player_attack` damage). If ≥ 4 players are near, he gets nausea. |
| **Dragon Boy** | Pain-based: damage he takes makes him stronger (doubling); spits Fear substance. | Strength scales with damage taken lately (40/100/200/400 thresholds); dragon-breath damage on hostiles. |
| **Loli** | Fights in a mech suit; her strength is engineering, **not** trust. | Resistance, strength, speed, jump; works at any Trust (`ignores_trust`). |
| **Johnny** (Little / Big) | Little Johnny talks to animals; Big Johnny is immune to faith powers and can turn into a monster that loses control. | Alternates: Little Johnny summons two tamed wolves; Big Johnny gets huge strength/resistance, but 1 in 4 times loses control (nausea, slowness). |
| **Ahu** | Circus dog with several hero personas (speed, earth, defence). | Cycles personas: swift → unbreakable → earth-shaking (hostiles thrown up and slowed). |
| **X** | The strongest; ideogenesis — what he imagines becomes real; teleportation. | Teleports 12 blocks where you look, regeneration/strength/resistance/speed; hostiles in 16 blocks glow and weaken. Only the crowned X can use it. |

Uncertain points: exact power rules for Queen's domain, Ahu's personas and Big Johnny's immunity are
described differently across fan wikis; the mod keeps the spirit, not a frame-by-frame copy.
Villains (Cheng Yaojin, God Eye/Enlighter, Bowa) are not playable in 0.1; being a Villain is a
state any player can fall into.

## Sources

- [To Be Hero X — Wikipedia](https://en.wikipedia.org/wiki/To_Be_Hero_X)
- [To Be Hero X Wiki (Fandom)](https://to-be-hero-x.fandom.com/) — pages *Trust Value*, *Queen*, *Ghostblade*, *Dragon Boy*, *Ahu*
- [TV Tropes — To Be Hero X](https://tvtropes.org/pmwiki/pmwiki.php/Anime/ToBeHeroX)
- Anime News Network, review of episodes 1–3
- Articles on CBR, Sportskeeda, Soap Central, FandomWire, BoomZapPow and Otaku Mantra about the
  ranking, Trust Value and the heroes' powers
