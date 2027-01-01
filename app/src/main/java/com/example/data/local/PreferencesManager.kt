package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.CompressionLevel
import com.example.data.model.FreemiumLimits
import com.example.data.model.ProPlan
import com.example.data.model.ReaderTheme
import com.example.data.model.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.dataStore by preferencesDataStore(name = "pdfly_prefs")

data class UserPreferences(
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val readerTheme: ReaderTheme = ReaderTheme.LIGHT,
    val reflowFontSizeSp: Float = 17f,
    val defaultCompression: CompressionLevel = CompressionLevel.MEDIUM,
    val isGridView: Boolean = true,
    val sortOption: SortOption = SortOption.RECENT,
    val seededInitialSamples: Boolean = false,
    val proPlan: ProPlan = ProPlan.FREE,
    val dailyUtilityCount: Int = 0,
    val lastUtilityResetDate: String = "",
) {
    val isPro: Boolean get() = proPlan != ProPlan.FREE

    fun remainingDailyUtilities(today: String = currentDayKey()): Int {
        if (isPro) return Int.MAX_VALUE
        val used = if (lastUtilityResetDate == today) dailyUtilityCount else 0
        return (FreemiumLimits.FREE_DAILY_UTILITY_LIMIT - used).coerceAtLeast(0)
    }

    companion object {
        fun currentDayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val REFLOW_FONT = floatPreferencesKey("reflow_font")
        val COMPRESSION = stringPreferencesKey("compression")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SEEDED = booleanPreferencesKey("seeded_initial_samples")
        val PRO_PLAN = stringPreferencesKey("pro_plan")
        val DAILY_UTILITY_COUNT = intPreferencesKey("daily_utility_count")
        val LAST_UTILITY_DATE = stringPreferencesKey("last_utility_date")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            appThemeMode = prefs[Keys.APP_THEME]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            readerTheme = prefs[Keys.READER_THEME]?.let { runCatching { ReaderTheme.valueOf(it) }.getOrNull() }
                ?: ReaderTheme.LIGHT,
            reflowFontSizeSp = prefs[Keys.REFLOW_FONT] ?: 17f,
            defaultCompression = prefs[Keys.COMPRESSION]?.let { runCatching { CompressionLevel.valueOf(it) }.getOrNull() }
                ?: CompressionLevel.MEDIUM,
            isGridView = prefs[Keys.GRID_VIEW] ?: true,
            sortOption = prefs[Keys.SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() }
                ?: SortOption.RECENT,
            seededInitialSamples = prefs[Keys.SEEDED] ?: false,
            proPlan = prefs[Keys.PRO_PLAN]?.let { runCatching { ProPlan.valueOf(it) }.getOrNull() }
                ?: ProPlan.FREE,
            dailyUtilityCount = prefs[Keys.DAILY_UTILITY_COUNT] ?: 0,
            lastUtilityResetDate = prefs[Keys.LAST_UTILITY_DATE] ?: "",
        )
    }

    suspend fun setAppTheme(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.APP_THEME] = mode.name }
    }

    suspend fun setReaderTheme(theme: ReaderTheme) {
        context.dataStore.edit { it[Keys.READER_THEME] = theme.name }
    }

    suspend fun setReflowFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.REFLOW_FONT] = sizeSp.coerceIn(13f, 26f) }
    }

    suspend fun setDefaultCompression(level: CompressionLevel) {
        context.dataStore.edit { it[Keys.COMPRESSION] = level.name }
    }

    suspend fun setGridView(isGrid: Boolean) {
        context.dataStore.edit { it[Keys.GRID_VIEW] = isGrid }
    }

    suspend fun setSortOption(option: SortOption) {
        context.dataStore.edit { it[Keys.SORT_OPTION] = option.name }
    }

    suspend fun markSamplesSeeded() {
        context.dataStore.edit { it[Keys.SEEDED] = true }
    }

    suspend fun setProPlan(plan: ProPlan) {
        context.dataStore.edit { it[Keys.PRO_PLAN] = plan.name }
    }

    suspend fun recordUtilityUsage() {
        val today = UserPreferences.currentDayKey()
        context.dataStore.edit { prefs ->
            val currentDate = prefs[Keys.LAST_UTILITY_DATE] ?: ""
            val currentCount = if (currentDate == today) (prefs[Keys.DAILY_UTILITY_COUNT] ?: 0) else 0
            prefs[Keys.LAST_UTILITY_DATE] = today
            prefs[Keys.DAILY_UTILITY_COUNT] = currentCount + 1
        }
    }

    suspend fun resetDailyUtilityUsage() {
        context.dataStore.edit {
            it[Keys.LAST_UTILITY_DATE] = UserPreferences.currentDayKey()
            it[Keys.DAILY_UTILITY_COUNT] = 0
        }
    }
}
