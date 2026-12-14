# BerryAmethyst 1.0.0

Custom amethyst tools and Shard Potion for Paper 1.21.11 / Java 21.

## Included items
- **Amethyst Pickaxe** — mines a 3x3 face automatically on every block break, with purple and magenta portal-style particles around the player and a particle burst when extra blocks are mined.
- **Amethyst Tree Chopper** — fells connected logs, with a configurable maximum log count.
- **Shard Potion** — grants Haste II for a configurable duration (default 8 minutes).

Pickaxe particles can be enabled or disabled, and ambient/mining particle counts can be configured in config.yml.

Items use persistent data tags and can have a configurable self-destruct timer. Expired items are removed from online player inventories, armor/offhand, ender chests, and containers when opened.

## Commands
- `/amethysttool give <player> <pickaxe|chopper> [duration]`
- `/amethysttool reload`
- `/shardpotion give <player> [duration]`
- `/berryamethyst`

Duration examples: `30m`, `2h`, `7d`, `1w`, or `0` for permanent.

## Permissions
- `berryamethyst.admin` — all BerryAmethyst commands (default: OP)
- `berryamethyst.give` — give tools and potions (default: OP)
- `berryamethyst.reload` — reload config (default: OP)

## Build
GitHub Actions builds the plugin on every push using Java 21 and Maven. The JAR is uploaded as a workflow artifact.
