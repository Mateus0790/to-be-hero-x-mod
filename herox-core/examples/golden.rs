//! Prints every power plan for a grid of states, one line each. `tools/check_parity.sh` diffs
//! it with the Java port's output (`common/src/test/java/.../Golden.java`).
use herox_core::*;

fn main() {
    let uuid = 0x0123_4567_89ab_cdef_0123_4567_89ab_cdefu128;
    for hero in Hero::ALL {
        for (trust, fear) in [(0, 0), (50, 0), (500, 0), (5_000, 0), (50_000, 0), (0, 100), (10, 9_000)] {
            for mode in 0..3 {
                for roll in [0u32, 1, 2, 3, 4, 7, 42, 99, 4_000_000_000] {
                    let data = HeroData { trust, fear, hero: Some(hero), mode };
                    let plan = power_plan(&PowerContext { hero, data, uuid, roll });
                    println!("{} t{trust} f{fear} m{mode} r{roll} -> next {}", hero.id(), plan.next_mode);
                    for c in plan.commands {
                        println!("  {c}");
                    }
                }
            }
            let data = HeroData { trust, fear, hero: Some(hero), mode: 0 };
            for rank in [None, Some(0), Some(3)] {
                println!("second {} t{trust} f{fear} {rank:?}", hero.id());
                for c in second_commands(&data, rank, "ana") {
                    println!("  {c}");
                }
            }
        }
    }
    for kind in ["minecraft:zombie", "minecraft:villager", "minecraft:wither", "minecraft:pig", "player", "minecraft:wolf"] {
        let o = kill_outcome(kind);
        println!("kill {kind} {} {}", o.trust, o.fear);
    }
    for c in setup_commands() {
        println!("setup {c}");
    }
}
