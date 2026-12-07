package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectRatioMode
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.FlashModeOption
import com.example.model.SnapFrameStyle
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampTemplate
import com.example.model.TimerOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.geoSnapDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "geosnap_preferences"
)

data class PersistedCameraSettings(
    val stampConfig: StampConfig = StampConfig(),
    val selectedFilter: CameraFilter = CameraFilter.PORCELAIN_DOLL,
    val beautySettings: BeautySettings = BeautySettings(),
    val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_4_3,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val timerOption: TimerOption = TimerOption.OFF,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val STAMP_TEMPLATE = stringPreferencesKey("stamp_template")
        val STAMP_POSITION = stringPreferencesKey("stamp_position")
        val FRAME_STYLE = stringPreferencesKey("frame_style")
        val SHOW_ADDRESS = booleanPreferencesKey("show_address")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val SHOW_DATE_TIME = booleanPreferencesKey("show_date_time")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry")
        val SHOW_MAP_BADGE = booleanPreferencesKey("show_map_badge")
        val USE_24H_FORMAT = booleanPreferencesKey("use_24h_format")
        val CUSTOM_TAG = stringPreferencesKey("custom_tag")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SELECTED_FILTER = stringPreferencesKey("selected_filter")
        val BEAUTY_ENABLED = booleanPreferencesKey("beauty_enabled")
        val BEAUTY_SMOOTHNESS = floatPreferencesKey("beauty_smoothness")
        val BEAUTY_FAIRNESS = floatPreferencesKey("beauty_fairness")
        val BEAUTY_FACE_SLIM = floatPreferencesKey("beauty_face_slim")
        val BEAUTY_EYE_ENLARGE = floatPreferencesKey("beauty_eye_enlarge")
        val BEAUTY_LIP_TINT = floatPreferencesKey("beauty_lip_tint")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val FLASH_MODE = stringPreferencesKey("flash_mode")
        val TIMER_OPTION = stringPreferencesKey("timer_option")
    }

    val settingsFlow: Flow<PersistedCameraSettings> = context.geoSnapDataStore.data.map { prefs ->
        val template = prefs[Keys.STAMP_TEMPLATE]
            ?.let { name -> StampTemplate.entries.firstOrNull { it.name == name } }
            ?: StampTemplate.GEO_CARD
        val position = prefs[Keys.STAMP_POSITION]
            ?.let { name -> StampPosition.entries.firstOrNull { it.name == name } }
            ?: StampPosition.BOTTOM
        val frameStyle = prefs[Keys.FRAME_STYLE]
            ?.let { name -> SnapFrameStyle.entries.firstOrNull { it.name == name } }
            ?: SnapFrameStyle.NONE
        val filter = prefs[Keys.SELECTED_FILTER]
            ?.let { name -> CameraFilter.entries.firstOrNull { it.name == name } }
            ?: CameraFilter.PORCELAIN_DOLL
        val aspectRatio = prefs[Keys.ASPECT_RATIO]
            ?.let { name -> AspectRatioMode.entries.firstOrNull { it.name == name } }
            ?: AspectRatioMode.RATIO_4_3
        val flashMode = prefs[Keys.FLASH_MODE]
            ?.let { name -> FlashModeOption.entries.firstOrNull { it.name == name } }
            ?: FlashModeOption.OFF
        val timerOption = prefs[Keys.TIMER_OPTION]
            ?.let { name -> TimerOption.entries.firstOrNull { it.name == name } }
            ?: TimerOption.OFF

        val defaultBeauty = BeautySettings()
        val beautySettings = BeautySettings(
            enabled = prefs[Keys.BEAUTY_ENABLED] ?: defaultBeauty.enabled,
            smoothness = (prefs[Keys.BEAUTY_SMOOTHNESS] ?: defaultBeauty.smoothness).coerceIn(0f, 1f),
            fairness = (prefs[Keys.BEAUTY_FAIRNESS] ?: defaultBeauty.fairness).coerceIn(0f, 1f),
            faceSlim = (prefs[Keys.BEAUTY_FACE_SLIM] ?: defaultBeauty.faceSlim).coerceIn(0f, 1f),
            eyeEnlarge = (prefs[Keys.BEAUTY_EYE_ENLARGE] ?: defaultBeauty.eyeEnlarge).coerceIn(0f, 1f),
            lipTint = (prefs[Keys.BEAUTY_LIP_TINT] ?: defaultBeauty.lipTint).coerceIn(0f, 1f),
        )

        PersistedCameraSettings(
            stampConfig = StampConfig(
                template = template,
                position = position,
                frameStyle = frameStyle,
                showAddress = prefs[Keys.SHOW_ADDRESS] ?: true,
                showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
                showDateTime = prefs[Keys.SHOW_DATE_TIME] ?: true,
                showTelemetry = prefs[Keys.SHOW_TELEMETRY] ?: true,
                showMapBadge = prefs[Keys.SHOW_MAP_BADGE] ?: true,
                use24HourFormat = prefs[Keys.USE_24H_FORMAT] ?: false,
                customTag = prefs[Keys.CUSTOM_TAG] ?: "",
                showGrid = prefs[Keys.SHOW_GRID] ?: false,
            ),
            selectedFilter = filter,
            beautySettings = beautySettings,
            aspectRatio = aspectRatio,
            flashMode = flashMode,
            timerOption = timerOption,
        )
    }

    suspend fun updateStampConfig(config: StampConfig) {
        context.geoSnapDataStore.edit { prefs ->
            prefs[Keys.STAMP_TEMPLATE] = config.template.name
            prefs[Keys.STAMP_POSITION] = config.position.name
            prefs[Keys.FRAME_STYLE] = config.frameStyle.name
            prefs[Keys.SHOW_ADDRESS] = config.showAddress
            prefs[Keys.SHOW_COORDINATES] = config.showCoordinates
            prefs[Keys.SHOW_DATE_TIME] = config.showDateTime
            prefs[Keys.SHOW_TELEMETRY] = config.showTelemetry
            prefs[Keys.SHOW_MAP_BADGE] = config.showMapBadge
            prefs[Keys.USE_24H_FORMAT] = config.use24HourFormat
            prefs[Keys.CUSTOM_TAG] = config.customTag
            prefs[Keys.SHOW_GRID] = config.showGrid
        }
    }

    suspend fun updateFilter(filter: CameraFilter) {
        context.geoSnapDataStore.edit { it[Keys.SELECTED_FILTER] = filter.name }
    }

    suspend fun updateBeautySettings(beauty: BeautySettings) {
        context.geoSnapDataStore.edit { prefs ->
            prefs[Keys.BEAUTY_ENABLED] = beauty.enabled
            prefs[Keys.BEAUTY_SMOOTHNESS] = beauty.smoothness.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_FAIRNESS] = beauty.fairness.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_FACE_SLIM] = beauty.faceSlim.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_EYE_ENLARGE] = beauty.eyeEnlarge.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_LIP_TINT] = beauty.lipTint.coerceIn(0f, 1f)
        }
    }

    suspend fun updateAspectRatio(mode: AspectRatioMode) {
        context.geoSnapDataStore.edit { it[Keys.ASPECT_RATIO] = mode.name }
    }

    suspend fun updateFlashMode(mode: FlashModeOption) {
        context.geoSnapDataStore.edit { it[Keys.FLASH_MODE] = mode.name }
    }

    suspend fun updateTimer(option: TimerOption) {
        context.geoSnapDataStore.edit { it[Keys.TIMER_OPTION] = option.name }
    }
}
