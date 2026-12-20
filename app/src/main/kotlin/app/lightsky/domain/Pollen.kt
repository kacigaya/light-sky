package app.lightsky.domain

enum class pollenKind { Alder, Birch, Grass, Mugwort, Olive, Ragweed }

enum class pollenLevel { None, Low, Moderate, High, VeryHigh }

data class pollenReading(val level: pollenLevel, val main: pollenKind)

private fun Limits(kind: pollenKind): List<Double> = when (kind) {
    pollenKind.Alder, pollenKind.Birch -> listOf(10.0, 60.0, 100.0, 500.0)
    pollenKind.Grass, pollenKind.Mugwort, pollenKind.Ragweed -> listOf(3.0, 30.0, 50.0, 250.0)
    pollenKind.Olive -> listOf(20.0, 100.0, 200.0, 500.0)
}

fun PollenLevel(kind: pollenKind, grains: Double): pollenLevel = pollenLevel.entries[Limits(kind).count { grains >= it }]

fun PollenAt(hour: airQualityHour): pollenReading? = hour.pollen.entries
    .maxWithOrNull(compareBy({ PollenLevel(it.key, it.value) }, { it.value / Limits(it.key).first() }))
    ?.let { pollenReading(PollenLevel(it.key, it.value), it.key) }
