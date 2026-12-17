#!/usr/bin/env python3
"""Generates the mod's shared assets for every platform from one source.

Writes, for Horizon (26.3), NeoForge (1.21.1) and Forge (1.20.1):
  - the item textures (original 16x16 pixel art, drawn here, not taken from the anime),
  - item models, language files (en_us, pt_br),
  - the `#tobeherox:hostile` entity tag and the Trust Meter recipe,
  - Horizon's item declarations (data/tobeherox/horizon/item/*.json).

Run from the repository root:  python3 tools/gen_assets.py
"""

import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MOD = "tobeherox"

# id, display name, badge color, symbol color, 9x9 glyph ('#' = symbol pixel)
HEROES = [
    ("nice", "Nice", (64, 200, 255), (255, 255, 255), [
        ".........",
        "#...#...#",
        "##..#..##",
        "###.#.###",
        ".#######.",
        "..#####..",
        "...###...",
        "....#....",
        ".........",
    ]),
    ("lucky_cyan", "Lucky Cyan", (0, 170, 170), (190, 255, 120), [
        "..##.##..",
        ".###.###.",
        ".#######.",
        "..#####..",
        ".#######.",
        ".###.###.",
        "..##.##..",
        "....#....",
        "...#.....",
    ]),
    ("queen", "Queen", (230, 175, 20), (255, 250, 200), [
        ".........",
        "#...#...#",
        "##.###.##",
        "#########",
        "#########",
        ".#######.",
        ".#.#.#.#.",
        ".#######.",
        ".........",
    ]),
    ("ghostblade", "Ghostblade", (90, 95, 110), (220, 235, 255), [
        "........#",
        ".......##",
        "......##.",
        ".....##..",
        "....##...",
        ".#.##....",
        "..##.....",
        ".#.#.....",
        "#........",
    ]),
    ("dragon_boy", "Dragon Boy", (200, 40, 30), (255, 200, 60), [
        "....#....",
        "...###...",
        "..#####..",
        ".###.###.",
        ".##...##.",
        "##..#..##",
        "##.###.##",
        ".#######.",
        "..#####..",
    ]),
    ("loli", "Loli", (235, 110, 190), (255, 240, 120), [
        ".....##..",
        "....##...",
        "...##....",
        "..######.",
        ".######..",
        "....##...",
        "...##....",
        "..##.....",
        ".........",
    ]),
    ("johnny", "Johnny", (60, 160, 60), (240, 220, 180), [
        ".#.....#.",
        "##.#.#.##",
        "...#.#...",
        ".........",
        "...###...",
        "..#####..",
        ".#######.",
        ".#######.",
        "..##.##..",
    ]),
    ("ahu", "Ahu", (230, 200, 40), (255, 255, 255), [
        ".........",
        ".........",
        "##.....##",
        "#########",
        ".#######.",
        "#########",
        "##.....##",
        ".........",
        ".........",
    ]),
    ("x", "X", (30, 30, 40), (255, 255, 255), [
        "#.......#",
        "##.....##",
        ".##...##.",
        "..##.##..",
        "...###...",
        "..##.##..",
        ".##...##.",
        "##.....##",
        "#.......#",
    ]),
]

PT_NAMES = {h[0]: h[1] for h in HEROES}

LANG = {
    "en_us": {
        "emblem": "%s Emblem",
        "item.tobeherox.trust_meter": "Trust Meter",
        "itemGroup.tobeherox": "To Be Hero X",
        "msg.tobeherox.no_hero": "You are nobody's hero yet. Choose one with /herox choose <hero>.",
        "msg.tobeherox.no_trust": "Nobody believes in you anymore. Your power is gone.",
        "msg.tobeherox.not_x": "Only the #1 hero, with at least 1000 Trust, can be X.",
        "msg.tobeherox.cooldown": "Your power returns in %s s.",
        "msg.tobeherox.wrong_emblem": "That is %s's emblem. The public knows you as %s.",
        "msg.tobeherox.chosen": "You are now %s. The public is watching: earn their Trust.",
        "msg.tobeherox.status": "Hero: %s · Trust: %s · Fear: %s · Rank: %s · %s · %s",
        "msg.tobeherox.ranking": "— Hero Ranking —",
        "msg.tobeherox.ranking_line": "#%s %s%s · %s · Trust %s",
        "msg.tobeherox.help.title": "To Be Hero X — your power is the public's Trust.",
        "msg.tobeherox.help.choose": "/herox choose <hero>: become a hero (%s).",
        "msg.tobeherox.help.power": "/herox power, or right-click your emblem: use your power.",
        "msg.tobeherox.help.status": "/herox status · /herox ranking: your Trust and the Hero Ranking.",
        "msg.tobeherox.help.rules": "Defeat monsters to gain Trust; villagers watching you add more. Hurting people breeds Fear and makes you a villain.",
        "msg.tobeherox.unknown_hero": "No hero is called %s.",
        "msg.tobeherox.crowned": "%s is the #1 hero: the new X!",
        "msg.tobeherox.lost_x": "You are no longer #1. The title X passes on.",
        "msg.tobeherox.died": "You fell in front of everyone. Trust -%s.",
        "msg.tobeherox.feared": "The public saw that. Trust %s, Fear +%s.",
        "msg.tobeherox.became_villain": "The public now fears %s. A villain is born.",
        "standing.tobeherox.hero": "Hero",
        "standing.tobeherox.villain": "Villain",
        "standing.tobeherox.powerless": "Powerless",
        "tier.tobeherox.0": "Rookie",
        "tier.tobeherox.1": "Rising Hero",
        "tier.tobeherox.2": "Top Hero",
        "tier.tobeherox.3": "Legend",
        "hud.tobeherox.hero": "✦ Trust %s · %s · %s",
        "hud.tobeherox.villain": "☠ Fear %s · Trust %s · %s",
        "power.tobeherox.nice": "Nice takes to the sky, gauntlets gleaming!",
        "power.tobeherox.lucky_cyan": "Lucky Cyan's luck shines: every arrow finds its mark.",
        "power.tobeherox.queen": "Shield! Stop! In Queen's domain, her rules are law.",
        "power.tobeherox.ghostblade": "Ghostblade strikes in silence.",
        "power.tobeherox.ghostblade.crowd": "Too many people... too much noise...",
        "power.tobeherox.dragon_boy": "Dragon Boy: all the pain returns twofold!",
        "power.tobeherox.loli": "Gecko armor online! Trust and Fear can't touch Loli.",
        "power.tobeherox.johnny.little": "Little Johnny calls his animal friends, throws his boomerang and a smoke bomb!",
        "power.tobeherox.johnny.big": "Big Johnny unleashes the monster!",
        "power.tobeherox.johnny.lost": "Big Johnny is losing control!",
        "power.tobeherox.ahu.acrobat": "Ahu, the acrobat persona!",
        "power.tobeherox.ahu.karate": "Ahu, the karate persona!",
        "power.tobeherox.ahu.fire": "Ahu, the fire-breather persona!",
        "power.tobeherox.x.shadow": "Shadow: with a snap, X flattens his enemies into the ground.",
        "power.tobeherox.x.paper": "Paper: with a snap, X's enemies are folded like paper.",
        "power.tobeherox.x.coin": "Coin trickshot: a perfectly calculated ricochet, full of force.",
        "power.tobeherox.x.energy": "Energy conversion: shots become cans, a coin becomes a shield.",
        "power.tobeherox.x.matter": "Matter: with a snap, the vehicle becomes a sword.",
        "power.tobeherox.x.no_matter": "Nothing to reshape: bring a minecart or a boat within 8 blocks.",
        "power.tobeherox.x.image": "Image manifestation: a Thundersteed leaps out of the picture.",
        "power.tobeherox.x.no_image": "No image to pull from: stand within 16 blocks of a painting or an item frame.",
        "power.tobeherox.x.teleport": "Teleport: with a snap, X is somewhere else, and so are his friends.",
        "power.tobeherox.x.form2d": "2D form: X becomes a picture on the wall. Nothing can touch him.",
        "power.tobeherox.x.busy": "A dimension is already open. Wait for it to close.",
        "power.tobeherox.x.prison": "2D prison: X's enemies are trapped in a flat world for 20 s.",
        "power.tobeherox.x.battlespace": "Battlespace: the fight moves into a 2D arena. The world outside is spared.",
        "power.tobeherox.x.tesseract": "4D tesseract: X sees the past and the present, and opens the 4th dimension.",
        "power.tobeherox.x.world2d": "2D world: with a snap, the world goes flat. Snap again to return.",
        "power.tobeherox.x.world3d": "3D again: with a snap, the world regains its depth.",
        "msg.tobeherox.x.closed": "The dimension closes. Back to the 3D world.",
        "ability.tobeherox.x.shadow": "X power 1/12: Shadow. Sneak + use the emblem to change.",
        "ability.tobeherox.x.paper": "X power 2/12: Paper. Sneak + use the emblem to change.",
        "ability.tobeherox.x.coin": "X power 3/12: Coin trickshot. Sneak + use the emblem to change.",
        "ability.tobeherox.x.energy": "X power 4/12: Energy conversion. Sneak + use the emblem to change.",
        "ability.tobeherox.x.matter": "X power 5/12: Matter into a sword. Sneak + use the emblem to change.",
        "ability.tobeherox.x.image": "X power 6/12: Image manifestation. Sneak + use the emblem to change.",
        "ability.tobeherox.x.teleport": "X power 7/12: Teleport. Sneak + use the emblem to change.",
        "ability.tobeherox.x.form2d": "X power 8/12: 2D form. Sneak + use the emblem to change.",
        "ability.tobeherox.x.prison": "X power 9/12: 2D prison. Sneak + use the emblem to change.",
        "ability.tobeherox.x.battlespace": "X power 10/12: Battlespace. Sneak + use the emblem to change.",
        "ability.tobeherox.x.world2d": "X power 11/12: 2D world. Sneak + use the emblem to change.",
        "ability.tobeherox.x.tesseract": "X power 12/12: 4D tesseract. Sneak + use the emblem to change.",
        "power.tobeherox.villain": "Your power feeds on Fear. Those around you tremble.",
    },
    "pt_br": {
        "emblem": "Emblema de %s",
        "item.tobeherox.trust_meter": "Medidor de Confiança",
        "itemGroup.tobeherox": "To Be Hero X",
        "msg.tobeherox.no_hero": "Você ainda não é herói de ninguém. Escolha um com /herox choose <herói>.",
        "msg.tobeherox.no_trust": "Ninguém acredita mais em você. Seu poder sumiu.",
        "msg.tobeherox.not_x": "Só o herói nº 1, com pelo menos 1000 de Confiança, pode ser o X.",
        "msg.tobeherox.cooldown": "Seu poder volta em %s s.",
        "msg.tobeherox.wrong_emblem": "Esse é o emblema de %s. O público te conhece como %s.",
        "msg.tobeherox.chosen": "Agora você é %s. O público está de olho: conquiste a Confiança dele.",
        "msg.tobeherox.status": "Herói: %s · Confiança: %s · Medo: %s · Posição: %s · %s · %s",
        "msg.tobeherox.ranking": "— Ranking de Heróis —",
        "msg.tobeherox.ranking_line": "#%s %s%s · %s · Confiança %s",
        "msg.tobeherox.help.title": "To Be Hero X — seu poder é a Confiança do público.",
        "msg.tobeherox.help.choose": "/herox choose <herói>: vire um herói (%s).",
        "msg.tobeherox.help.power": "/herox power, ou clique direito no emblema: usa seu poder.",
        "msg.tobeherox.help.status": "/herox status · /herox ranking: sua Confiança e o Ranking de Heróis.",
        "msg.tobeherox.help.rules": "Derrote monstros para ganhar Confiança; aldeões assistindo dão mais. Ferir pessoas gera Medo e te torna um vilão.",
        "msg.tobeherox.unknown_hero": "Nenhum herói se chama %s.",
        "msg.tobeherox.crowned": "%s é o herói nº 1: o novo X!",
        "msg.tobeherox.lost_x": "Você não é mais o nº 1. O título de X passa adiante.",
        "msg.tobeherox.died": "Você caiu na frente de todo mundo. Confiança -%s.",
        "msg.tobeherox.feared": "O público viu isso. Confiança %s, Medo +%s.",
        "msg.tobeherox.became_villain": "O público agora teme %s. Nasce um vilão.",
        "standing.tobeherox.hero": "Herói",
        "standing.tobeherox.villain": "Vilão",
        "standing.tobeherox.powerless": "Sem poder",
        "tier.tobeherox.0": "Novato",
        "tier.tobeherox.1": "Herói em ascensão",
        "tier.tobeherox.2": "Herói de elite",
        "tier.tobeherox.3": "Lenda",
        "hud.tobeherox.hero": "✦ Confiança %s · %s · %s",
        "hud.tobeherox.villain": "☠ Medo %s · Confiança %s · %s",
        "power.tobeherox.nice": "Nice alça voo, com as manoplas douradas brilhando!",
        "power.tobeherox.lucky_cyan": "A sorte de Lucky Cyan brilha: toda flecha acerta o alvo.",
        "power.tobeherox.queen": "Escudo! Pare! No domínio da Queen, as regras dela são lei.",
        "power.tobeherox.ghostblade": "Ghostblade ataca em silêncio.",
        "power.tobeherox.ghostblade.crowd": "Gente demais... barulho demais...",
        "power.tobeherox.dragon_boy": "Dragon Boy: toda a dor volta em dobro!",
        "power.tobeherox.loli": "Armadura Gecko ativada! Confiança e Medo não afetam a Loli.",
        "power.tobeherox.johnny.little": "Little Johnny chama seus amigos animais, lança o bumerangue e uma bomba de fumaça!",
        "power.tobeherox.johnny.big": "Big Johnny liberta o monstro!",
        "power.tobeherox.johnny.lost": "Big Johnny está perdendo o controle!",
        "power.tobeherox.ahu.acrobat": "Ahu, a persona acrobata!",
        "power.tobeherox.ahu.karate": "Ahu, a persona de caratê!",
        "power.tobeherox.ahu.fire": "Ahu, a persona cuspidora de fogo!",
        "power.tobeherox.x.shadow": "Sombra: com um estalar de dedos, o X achata os inimigos no chão.",
        "power.tobeherox.x.paper": "Papel: com um estalar de dedos, os inimigos do X são dobrados como papel.",
        "power.tobeherox.x.coin": "Moeda certeira: um ricochete calculado à perfeição, cheio de força.",
        "power.tobeherox.x.energy": "Conversão de energia: os disparos viram latas, uma moeda vira escudo.",
        "power.tobeherox.x.matter": "Matéria: com um estalar de dedos, o veículo vira uma espada.",
        "power.tobeherox.x.no_matter": "Nada para remodelar: traga um carrinho de mina ou um barco a até 8 blocos.",
        "power.tobeherox.x.image": "Manifestação de imagem: um Thundersteed salta para fora da imagem.",
        "power.tobeherox.x.no_image": "Nenhuma imagem por perto: fique a até 16 blocos de uma pintura ou moldura.",
        "power.tobeherox.x.teleport": "Teletransporte: com um estalar de dedos, o X está em outro lugar, e os amigos dele também.",
        "power.tobeherox.x.form2d": "Forma 2D: o X vira uma imagem na parede. Nada consegue tocá-lo.",
        "power.tobeherox.x.busy": "Já há uma dimensão aberta. Espere ela fechar.",
        "power.tobeherox.x.prison": "Prisão 2D: os inimigos do X ficam presos num mundo plano por 20 s.",
        "power.tobeherox.x.battlespace": "Campo de batalha 2D: a luta vai para uma arena 2D. O mundo lá fora é poupado.",
        "power.tobeherox.x.tesseract": "Tesserato 4D: o X vê o passado e o presente e abre a 4ª dimensão.",
        "power.tobeherox.x.world2d": "Mundo 2D: com um estalar de dedos, o mundo fica plano. Estale de novo para voltar.",
        "power.tobeherox.x.world3d": "3D de novo: com um estalar de dedos, o mundo recupera a profundidade.",
        "msg.tobeherox.x.closed": "A dimensão se fecha. De volta ao mundo 3D.",
        "ability.tobeherox.x.shadow": "Poder do X 1/12: Sombra. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.paper": "Poder do X 2/12: Papel. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.coin": "Poder do X 3/12: Moeda certeira. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.energy": "Poder do X 4/12: Conversão de energia. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.matter": "Poder do X 5/12: Matéria em espada. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.image": "Poder do X 6/12: Manifestação de imagem. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.teleport": "Poder do X 7/12: Teletransporte. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.form2d": "Poder do X 8/12: Forma 2D. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.prison": "Poder do X 9/12: Prisão 2D. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.battlespace": "Poder do X 10/12: Campo de batalha 2D. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.world2d": "Poder do X 11/12: Mundo 2D. Agache + use o emblema para trocar.",
        "ability.tobeherox.x.tesseract": "Poder do X 12/12: Tesserato 4D. Agache + use o emblema para trocar.",
        "power.tobeherox.villain": "Seu poder se alimenta do Medo. Quem está perto treme.",
    },
}

# Mobs a hero is trusted for fighting. Unknown ids are skipped (`required: false`), so one
# list serves every Minecraft version.
HOSTILE = [
    "zombie", "husk", "drowned", "zombie_villager", "skeleton", "stray", "bogged", "wither_skeleton",
    "creeper", "spider", "cave_spider", "enderman", "endermite", "silverfish", "slime", "magma_cube",
    "phantom", "blaze", "ghast", "guardian", "elder_guardian", "shulker", "witch", "vex", "pillager",
    "vindicator", "evoker", "illusioner", "ravager", "piglin_brute", "hoglin", "zoglin", "warden",
    "breeze", "creaking", "wither", "ender_dragon",
]

PLATFORMS = {
    # name: (resources root, entity tag folder, recipe folder, recipe dialect)
    "horizon": ("horizon", "entity_type", "recipe", "modern"),
    "neoforge": ("neoforge/src/main/resources", "entity_type", "recipe", "1.21.1"),
    "forge": ("forge/src/main/resources", "entity_types", "recipes", "legacy"),
}


def badge(color, symbol, glyph):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    dark = tuple(max(0, c - 90) for c in color)
    light = tuple(min(255, c + 60) for c in color)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = (dx * dx + dy * dy) ** 0.5
            if d <= 7.6:
                if d > 6.4:
                    px[x, y] = dark + (255,)
                elif dx + dy < -6:
                    px[x, y] = light + (255,)
                else:
                    px[x, y] = color + (255,)
    for gy, row in enumerate(glyph):
        for gx, ch in enumerate(row):
            if ch == "#":
                px[gx + 3, gy + 3] = symbol + (255,)
    return img


def trust_meter():
    """A wristband with a glowing display, as everyone wears in the anime."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    band = (40, 40, 50, 255)
    edge = (20, 20, 25, 255)
    for y in range(16):
        for x in range(5, 11):
            px[x, y] = band
        px[5, y] = edge
        px[10, y] = edge
    for y in range(4, 12):
        for x in range(3, 13):
            px[x, y] = (30, 60, 90, 255) if 3 < x < 12 and 4 < y < 11 else edge
    for x, y in [(5, 8), (6, 7), (7, 8), (8, 6), (9, 7), (10, 5)]:
        px[x, y] = (90, 230, 255, 255)
    return img


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, Image.Image):
        data.save(path)
        return
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        if isinstance(data, str):
            f.write(data)
        else:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")


def items():
    out = [(f"{h[0]}_emblem", badge(h[2], h[3], h[4])) for h in HEROES]
    out.append(("trust_meter", trust_meter()))
    return out


def lang(code):
    table = LANG[code]
    out = {}
    for hero_id, name, *_ in HEROES:
        out[f"item.{MOD}.{hero_id}_emblem"] = table["emblem"] % name
    for k, v in table.items():
        if k != "emblem":
            out[k] = v
    return dict(sorted(out.items()))


def recipe(dialect):
    # 26.3 (Horizon): ingredients are plain ids. 1.21.1: ingredients are {"item": ...} objects but
    # the result already uses "id". 1.20.1: objects, and the result uses "item".
    if dialect == "1.21.1":
        return {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": [" G ", "GCG", " G "],
            "key": {"G": {"item": "minecraft:gold_ingot"}, "C": {"item": "minecraft:clock"}},
            "result": {"id": f"{MOD}:trust_meter", "count": 1},
        }
    if dialect == "modern":
        return {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": [" G ", "GCG", " G "],
            "key": {"G": "minecraft:gold_ingot", "C": "minecraft:clock"},
            "result": {"id": f"{MOD}:trust_meter", "count": 1},
        }
    return {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": [" G ", "GCG", " G "],
        "key": {"G": {"item": "minecraft:gold_ingot"}, "C": {"item": "minecraft:clock"}},
        "result": {"item": f"{MOD}:trust_meter", "count": 1},
    }

# Projectiles X turns into energy, vehicles he reshapes, images he pulls things out of.
# `required: false` again, so names that only exist in some versions are fine.
PROJECTILE = [
    "arrow", "spectral_arrow", "trident", "fireball", "small_fireball", "dragon_fireball", "wither_skull",
    "shulker_bullet", "llama_spit", "wind_charge", "breeze_wind_charge", "potion", "splash_potion",
    "lingering_potion",
]
WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "cherry", "dark_oak", "pale_oak", "mangrove"]
MATTER = (
    ["minecart", "chest_minecart", "furnace_minecart", "hopper_minecart", "tnt_minecart", "boat", "chest_boat",
     "bamboo_raft", "bamboo_chest_raft"]
    + [f"{w}_boat" for w in WOODS] + [f"{w}_chest_boat" for w in WOODS]
)
IMAGE = ["painting", "item_frame", "glow_item_frame"]


def flat(layers):
    return {
        "type": "minecraft:flat",
        "settings": {
            "biome": "minecraft:the_void",
            "features": False,
            "lakes": False,
            "layers": [{"block": f"minecraft:{b}", "height": 1} for b in layers],
            "structure_overrides": [],
        },
    }


# X's 4D realm: dark, with the End's sky; its own type so no dragon fight starts there.
TESSERACT_TYPE = {
    "ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": False,
    "has_ceiling": False, "ambient_light": 0.5, "fixed_time": 18000, "monster_spawn_light_level": 0,
    "monster_spawn_block_light_limit": 0, "piglin_safe": False, "bed_works": False,
    "respawn_anchor_works": False, "has_raids": False, "logical_height": 256, "min_y": 0, "height": 256,
    "infiniburn": "#minecraft:infiniburn_end", "effects": "minecraft:the_end",
}


def x_data(data, platform, tag_dir):
    """X's data: dimensions, entity tags and the sneaking predicate."""
    for name, values in (("projectile", PROJECTILE), ("matter", MATTER), ("image", IMAGE)):
        write(
            os.path.join(data, "tags", tag_dir, f"{name}.json"),
            {"replace": False, "values": [{"id": f"minecraft:{m}", "required": False} for m in values]},
        )
    predicate_dir = "predicates" if platform == "forge" else "predicate"
    if platform == "horizon":
        # 26.3: `type` instead of `condition`, and entity predicates keyed by component id.
        sneaking = {"type": "minecraft:entity_properties", "entity": "this",
                    "predicate": {"minecraft:flags": {"is_sneaking": True}}}
    else:
        sneaking = {"condition": "minecraft:entity_properties", "entity": "this",
                    "predicate": {"flags": {"is_sneaking": True}}}
    write(os.path.join(data, predicate_dir, "sneaking.json"), sneaking)
    # The 2D world: an endless sheet of paper (white concrete on bedrock, standing at y = -62).
    write(
        os.path.join(data, "dimension", "paper_world.json"),
        {"type": "minecraft:overworld", "generator": flat(["bedrock", "white_concrete"])},
    )
    if platform == "horizon":
        # 26.3 changed the dimension type format; the overworld's type is the safe choice there.
        tesseract_type = "minecraft:overworld"
    else:
        tesseract_type = f"{MOD}:tesseract"
        write(os.path.join(data, "dimension_type", "tesseract.json"), TESSERACT_TYPE)
    write(os.path.join(data, "dimension", "tesseract.json"), {"type": tesseract_type, "generator": flat(["air"])})


def main():
    rendered = items()
    for platform, (root, tag_dir, recipe_dir, dialect) in PLATFORMS.items():
        base = os.path.join(ROOT, root)
        assets = os.path.join(base, "assets", MOD)
        data = os.path.join(base, "data", MOD)
        for name, img in rendered:
            write(os.path.join(assets, "textures", "item", f"{name}.png"), img)
            write(
                os.path.join(assets, "models", "item", f"{name}.json"),
                {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}},
            )
            if platform == "horizon":
                # 26.3 item model definitions, and the item declarations Horizon reads.
                write(
                    os.path.join(assets, "items", f"{name}.json"),
                    {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}},
                )
                write(
                    os.path.join(data, "horizon", "item", f"{name}.json"),
                    {
                        "template": "minecraft:stick",
                        "max_stack_size": 1,
                        "rarity": "uncommon" if name == "trust_meter" else "epic",
                    },
                )
        for code in LANG:
            write(os.path.join(assets, "lang", f"{code}.json"), lang(code))
        write(
            os.path.join(data, "tags", tag_dir, "hostile.json"),
            {"replace": False, "values": [{"id": f"minecraft:{m}", "required": False} for m in HOSTILE]},
        )
        write(os.path.join(data, recipe_dir, "trust_meter.json"), recipe(dialect))
        x_data(data, platform, tag_dir)
    print("assets written for", ", ".join(PLATFORMS))
    return 0


if __name__ == "__main__":
    sys.exit(main())
