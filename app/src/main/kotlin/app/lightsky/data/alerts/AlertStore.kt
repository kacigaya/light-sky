package app.lightsky.data.alerts

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.lightsky.domain.alertKind
import app.lightsky.domain.sentAlert
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.alertsDataStore: DataStore<Preferences> by preferencesDataStore(name = "alerts")

private const val HistoryLimit = 20
private val memoryKey = stringPreferencesKey("memory")
private val historyKey = stringPreferencesKey("history")
private val alertJson = Json { ignoreUnknownKeys = true }

class alertStore(private val dataStore: DataStore<Preferences>) {
    val recent: Flow<List<sentAlert>> = dataStore.data.map { ReadHistory(it[historyKey]).asReversed() }

    suspend fun Add(alert: sentAlert) {
        dataStore.edit {
            val updated = ReadHistory(it[historyKey]) + alert
            it[historyKey] = alertJson.encodeToString(updated.takeLast(HistoryLimit).map { entry -> entry.ToDto() })
        }
    }

    suspend fun Memory(): alertMemory {
        val json = dataStore.data.first()[memoryKey] ?: return alertMemory()
        return runCatching { alertJson.decodeFromString<MemoryDto>(json).ToMemory() }.getOrDefault(alertMemory())
    }

    suspend fun SaveMemory(memory: alertMemory) {
        dataStore.edit { it[memoryKey] = alertJson.encodeToString(memory.ToDto()) }
    }

    private fun ReadHistory(json: String?): List<sentAlert> {
        if (json == null) return emptyList()
        return runCatching { alertJson.decodeFromString<List<SentAlertDto>>(json) }.getOrDefault(emptyList())
            .mapNotNull { runCatching { it.ToDomain() }.getOrNull() }
    }
}

@Serializable
private data class MemoryDto(
    val lastRaining: Boolean = false,
    val notifiedStartAt: String? = null,
    val notifiedStopAt: String? = null,
    val notifiedUris: List<String> = emptyList(),
    val lastSummaryDate: String? = null,
    val lastConditionDate: String? = null,
) {
    fun ToMemory() = alertMemory(
        lastRaining = lastRaining,
        notifiedStartAt = notifiedStartAt?.let { Instant.parse(it) },
        notifiedStopAt = notifiedStopAt?.let { Instant.parse(it) },
        notifiedUris = notifiedUris.toSet(),
        lastSummaryDate = lastSummaryDate?.let { LocalDate.parse(it) },
        lastConditionDate = lastConditionDate?.let { LocalDate.parse(it) },
    )
}

private fun alertMemory.ToDto() = MemoryDto(
    lastRaining = lastRaining,
    notifiedStartAt = notifiedStartAt?.toString(),
    notifiedStopAt = notifiedStopAt?.toString(),
    notifiedUris = notifiedUris.toList(),
    lastSummaryDate = lastSummaryDate?.toString(),
    lastConditionDate = lastConditionDate?.toString(),
)

@Serializable
private data class SentAlertDto(val kind: String, val title: String, val detail: String, val time: String) {
    fun ToDomain() = sentAlert(alertKind.valueOf(kind), title, detail, Instant.parse(time))
}

private fun sentAlert.ToDto() = SentAlertDto(kind.name, title, detail, time.toString())
