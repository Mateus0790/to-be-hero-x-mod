# To Be Hero X — Minecraft mod

> *Em To Be Hero X, o poder vem da confiança que as pessoas têm em você.*
> *In To Be Hero X, power comes from the trust people place in you.*

Fan mod based on the anime **To Be Hero X** (Li Haoling · Bilibili · Aniplex).
**Primary target: [Horizon](https://github.com/horizon-rust/horizon)**, Minecraft 26.3 rewritten in Rust.
Alternative ports: **NeoForge 1.21.1** and **Forge 1.20.1**. All three share one rule set.

[Português](#português) · [English](#english) · [Design](docs/DESIGN.md) · [Lore & sources](docs/LORE.md)

---

## Português

### O que tem

- **Valor de Confiança (Trust)** — começa em 100, aparece na lista de jogadores (Tab), na action bar e no *Medidor de Confiança*. Sem confiança, sem poderes.
- **Valor de Medo (Fear)** — machucar aldeões, golens, jogadores ou pets gera Medo. Com Medo ≥ 50 e maior que a sua Confiança você vira **Vilão**: seus poderes espalham Escuridão.
- **Ganhar confiança** — mate monstros (chefes e invasões valem muito mais) e seja *visto*: aldeões por perto dão +2 a cada 30 s.
- **Ranking top 10** — `/herox ranking`. O 1º lugar com ≥ 1000 de Trust é coroado **X**; só X usa o emblema de X, com os 12 poderes do X da wiki (agache + use para escolher o poder).
- **9 emblemas de herói** — Nice, Lucky Cyan, Queen, Ghostblade, Dragon Boy, Loli, Johnny, Ahu e X. Clique direito usa o poder (veja a tabela em [LORE](docs/LORE.md#the-heroes)). Os poderes crescem em 4 níveis de confiança.
- Texturas originais (feitas por script), idiomas pt-BR e en-US.

### Comandos

`/herox` · `/herox status` · `/herox ranking` · `/herox power` · `/herox choose <herói>` · (op) `/herox trust|fear <jogador> <valor>`

### Instalar

| Plataforma | Arquivo | Onde colocar |
|---|---|---|
| Horizon (26.3) | `tobeherox-0.2.0.hmod` (gerado por `cargo horizon-mod build --wasm`) | instale pelo launcher do Horizon / pasta de mods |
| NeoForge 1.21.1 | `tobeherox-neoforge-1.21.1-0.2.0.jar` | `mods/` |
| Forge 1.20.1 | `tobeherox-forge-1.20.1-0.2.0.jar` | `mods/` |

Os arquivos saem dos *artifacts* do GitHub Actions (aba **Actions** → build mais recente).

### Compilar

```bash
# regras (Rust) + paridade Rust × Java
(cd herox-core && cargo test)
tools/check_parity.sh

# Horizon (wasm)
cargo install --locked --git https://github.com/horizon-rust/horizon \
  --rev 7ec3f5b46c2cd06bff377e8080bffef3e7edff19 cargo-horizon-mod
(cd horizon && cargo horizon-mod build --wasm)

# NeoForge / Forge (JDK 21; Forge also needs JDK 17, Gradle can download it)
(cd neoforge && ./gradlew build)   # build/libs/
(cd forge && ./gradlew build)

# testes dentro do jogo / in-game tests (servidor real, sai com o nº de falhas)
(cd neoforge && ./gradlew runGameTestServer)
(cd forge && ./gradlew runGameTestServer)
```

Texturas/modelos/idiomas são gerados por `python3 tools/gen_assets.py` (já estão commitados).

---

## English

### Features

- **Trust Value** — starts at 100; shown in the tab list, the action bar and the *Trust Meter*. No trust, no powers.
- **Fear Value** — hurting villagers, golems, players or pets builds Fear. At Fear ≥ 50 and above your Trust you are a **Villain**: your powers spread Darkness.
- **Earning trust** — kill monsters (bosses and raids are worth far more) and be *seen*: villagers nearby give +2 every 30 s.
- **Top-10 ranking** — `/herox ranking`. The #1 player with ≥ 1000 Trust is crowned **X**; only X can use the X emblem, with X's 12 wiki powers (sneak + use to choose one).
- **9 hero emblems** — Nice, Lucky Cyan, Queen, Ghostblade, Dragon Boy, Loli, Johnny, Ahu and X. Right-click uses the power (see [LORE](docs/LORE.md#the-heroes)). Powers scale over 4 trust tiers.
- Original, script-generated textures; English and Brazilian Portuguese.

### Commands

`/herox` · `/herox status` · `/herox ranking` · `/herox power` · `/herox choose <hero>` · (op) `/herox trust|fear <player> <amount>`

### Build

See the commands in the Portuguese section above; they are the same. CI builds all three targets
and uploads the files as workflow artifacts.

### Status

| Part | Checked by CI on every push |
|---|---|
| Rules (`herox-core`) | 14 unit tests |
| Rust ↔ Java parity | identical output on 17,664 lines |
| NeoForge 1.21.1 and Forge 1.20.1 | built, then **25 in-game tests** on a real server: a mock player uses every hero's power next to a zombie (effects, wolves, damage), kills/death move Trust and Fear, villagers watching earn Trust, Fear fades, villains spread Darkness, an uncrowned X falls back to Nice, `/herox` works, the recipe loads, and all 357 commands the rules can produce parse with that version's command parser |
| Horizon (26.3) | builds the `.hmod` package; all 347 commands the mod sends load on Mojang's vanilla 26.3 server (the version Horizon reimplements). Not play-tested inside Horizon yet — reports welcome |

---

## Disclaimer

Non-commercial fan project. *To Be Hero X*, its characters and names belong to their owners;
this project is not affiliated with or endorsed by them. No art, audio or footage from the anime
is included. Code and textures: [MIT](LICENSE).
