package app.lightsky.domain

enum class tileKind { Outside, Wind, Humidity, Uv, Visibility, Moon, Pollen, Air }

data class tileSetting(val kind: tileKind, val shown: Boolean = true)

val DefaultTiles: List<tileSetting> = tileKind.entries.map { tileSetting(it) }

fun NormalizeTiles(tiles: List<tileSetting>): List<tileSetting> {
    val known = tiles.distinctBy { it.kind }
    return known + tileKind.entries.filter { kind -> known.none { it.kind == kind } }.map { tileSetting(it) }
}

fun MoveTile(tiles: List<tileSetting>, from: Int, to: Int): List<tileSetting> {
    if (from !in tiles.indices || to !in tiles.indices) return tiles
    return tiles.toMutableList().apply { add(to, removeAt(from)) }
}
