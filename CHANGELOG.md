# Changelog

## v0.2.0

Os poderes dos heróis refeitos com a wiki de *To Be Hero X*, e os 12 poderes do X. / Hero powers rebuilt from the *To Be Hero X* wiki, and X's 12 powers.

**Downloads**

| Arquivo / file | Para / for |
|---|---|
| `tobeherox-0.2.0.hmod` | Horizon (Minecraft 26.3 em Rust) — mod principal / primary |
| `tobeherox-neoforge-1.21.1-0.2.0.jar` | NeoForge 1.21.1 → pasta `mods/` |
| `tobeherox-forge-1.20.1-0.2.0.jar` | Forge 1.20.1 → pasta `mods/` |

**X**: agache + use o emblema para escolher o poder; use para ativar. / sneak + use the emblem to choose a power; use to cast it.

**Mudanças / changes**

- **Nice**: armadura dourada, aura dourada que aumenta a força e soco com as manoplas. / golden armor, golden strength aura and gauntlet punch.
- **Lucky Cyan**: sem aleatoriedade nem raios; flechas que nunca erram, barreira de spray, sorte para quem está perto e o ioiô que revela inimigos. / nothing random, no lightning; arrows that never miss, spray barrier, luck for nearby players, locating yo-yo.
- **Queen**: voa, recupera-se rápido, "Stop", levitação, "Shield" e lanças "Meteorite" com "Lock On". / flies, regenerates, Stop, levitation, Shield, Meteorite and Lock On.
- **Ghostblade**: sem invisibilidade (não é da wiki); mudo, pulos longos, resiste ao Medo; multidão ainda dá enjoo. / no invisibility (not in the wiki); mute, leaps, resists Fear.
- **Dragon Boy**: devolve em dobro o dano recebido; transforma-se após muito dano; rejeita o Medo. / returns damage twofold, transforms after heavy damage, rejects Fear.
- **Loli**: armadura Gecko (imune ao Medo), escudos, taco-foguete e mísseis com adesivo. / Gecko armor (Fear-proof), shields, rocket bat and sticky missiles.
- **Johnny**: Little Johnny lança bumerangue e bomba de fumaça; Big Johnny é imune ao Medo. / boomerang and smoke bomb; Big Johnny Fear-proof.
- **Ahu**: personas acrobata (machado), caratê e cuspidor de fogo. / acrobat (axe), karate and fire-breather personas.
- **X**: os 12 poderes da wiki, escolhidos com agachar + usar: Sombra, Papel, Moeda certeira, Conversão de energia, Matéria em espada, Manifestação de imagem, Teletransporte (com amigos), Forma 2D, Prisão 2D, Campo de batalha 2D, Mundo 2D e Tesserato 4D (onisciência e o tempo passa). Novas dimensões `tobeherox:paper_world` e `tobeherox:tesseract`; o Medo não corrompe os poderes do X; recarga por poder. / all 12 wiki powers, chosen with sneak + use; new dimensions; Fear doesn't corrupt X; per-ability cooldowns.
- Correção: o CI voltou a passar (arquivo gerado desatualizado e scripts sem permissão de execução). / fix: CI green again (stale generated file, scripts lost their executable bit).

## v0.1.0

Primeira versão / first release.

**Downloads**

| Arquivo / file | Para / for |
|---|---|
| `tobeherox-0.1.0.hmod` | Horizon (Minecraft 26.3 em Rust) — mod principal / primary |
| `tobeherox-neoforge-1.21.1-0.1.0.jar` | NeoForge 1.21.1 → pasta `mods/` |
| `tobeherox-forge-1.20.1-0.1.0.jar` | Forge 1.20.1 → pasta `mods/` |

**Conteúdo / contents**

- Valor de Confiança (Trust) e Valor de Medo (Fear); sem confiança, sem poderes; Medo ≥ 50 e maior que a Confiança faz de você um vilão.
- 9 emblemas de herói: Nice, Lucky Cyan, Queen, Ghostblade, Dragon Boy, Loli, Johnny, Ahu e X, com poderes que crescem em 4 níveis.
- Ranking top 10 e a coroa de X (1º lugar com ≥ 1000 de Confiança).
- `/herox` (help, status, ranking, power, choose; trust/fear para ops), Medidor de Confiança, pt-BR e en-US.

**Testado / tested**

- NeoForge 1.21.1 e Forge 1.20.1: 25 testes dentro de um servidor real (jogador simulado usando cada poder).
- Horizon: os 347 comandos que o mod envia carregam no servidor vanilla 26.3; ainda não jogado dentro do Horizon.

Fan mod não oficial, sem afiliação com os donos de *To Be Hero X*. / Unofficial fan mod, not affiliated with the owners of *To Be Hero X*.
