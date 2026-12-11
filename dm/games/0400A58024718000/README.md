# Resident Evil Requiem (`0400A58024718000`)

**Provisional profile, never run.** Made from the dump's ExeFS alone with `dm/games/profile_guess.py`, then filled in from the two RE Engine Switch 2 profiles it matches: [PRAGMATA](../0400C76024710000/README.md) (same `sdk` build, `820cd7d096aac448693f504400cc2375`, SDK 20.5.15 Ounce) and [Resident Evil 4](../0400569027BF4000/README.md).

| Module | Build ID | What |
|---|---|---|
| `main` | `3501ac0981188ceabf2dcc48cf02e4ca` | the game (RE Engine "via", 128 MB) |
| `sdk` | `820cd7d096aac448693f504400cc2375` | nnSdk 20.5.15 (Ounce) |
| `subsdk0` | `2440dd6fdaaff65f9afb1aa31c593098` | C / libc, not loaded |
| `subsdk1` | `95e1bacb2ad2b6f83b671ba4022c3893` | C / libc, not loaded |

## Not done yet (needs the RomFS)

The shader tables (`shader_map.tsv`, `shader_facts.tsv`, `shader_pairs.tsv`) are made from the game's PAKs, which were not available:

```sh
G=0400A58024718000
DM_GAME=$G python3 dm/gfx/tools/shader_split.py <RomFS dir or .img> <exefs>/main <work>/shader/pkg \
  dm/games/$G/shader_map.tsv dm/games/$G/shader_facts.tsv dm/games/$G/shader_pairs.tsv dm/games/$G/pso_pairs.tsv
```

## Guessed, check on the first run

- `depth_mode zero`: copied from PRAGMATA / RE4; the host log shows `depth mode: near=...`.
- Memory (`mem_*`, `app_pool`): PRAGMATA's values; the NPDM asks for 40 MB of system resource (PRAGMATA 20 MB), so the alias region may need to grow.
- `romfs_marker re_chunk_000.pak`: the usual RE Engine name; change it if the RomFS's first PAK is named otherwise.
- Version label `v0`: rename in all three `game.tsv` rows if the dump is an update folder.
