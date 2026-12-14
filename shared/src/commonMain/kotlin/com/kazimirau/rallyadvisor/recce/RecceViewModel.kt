package com.kazimirau.rallyadvisor.recce

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val WATCHDOG_INTERVAL_MS = 100L
private const val RATE_WINDOW_MS = 1000L

/**
 * Plain class (not an androidx ViewModel). Run [run] from a lifecycle-scoped coroutine
 * (e.g. `repeatOnLifecycle(STARTED)`); call [setStraight], [applyConfig], [updateSettings] and [updateLibrary] from the same thread.
 */
class RecceViewModel(
    private val source: OrientationSource,
    private val zero: ZeroReference,
    private val configStorage: GradeConfigStorage,
    private val libraryStorage: ScaleLibraryStorage,
    migratedScaleName: String,
    private val settingsStorage: RecceSettingsStorage,
    private val clock: Clock,
    private val estimator: AngleEstimator = AngleEstimator(),
) {
    private val _config = MutableStateFlow(configStorage.load() ?: GradeConfig())

    /** The grade thresholds in use. Changed only by [applyConfig]. */
    val config: StateFlow<GradeConfig> = _config.asStateFlow()

    private val _library = MutableStateFlow(
        libraryStorage.load() ?: ScaleLibrary.initial(_config.value, migratedScaleName),
    )

    /**
     * The saved grade scales. When nothing is stored yet it is the four presets, plus the applied config under
     * [migratedScaleName] if it matches none of them. Changed only by [updateLibrary].
     */
    val library: StateFlow<ScaleLibrary> = _library.asStateFlow()

    private val _settings = MutableStateFlow(settingsStorage.load())

    /** The Recce app settings (volume keys, peak, angle). Changed only by [updateSettings]. */
    val settings: StateFlow<RecceSettings> = _settings.asStateFlow()

    private var mapper = GradeMapper(_config.value)
    private var peakHold = newPeakHold(_config.value)

    private val _state = MutableStateFlow(idleState())
    val state: StateFlow<RecceUiState> = _state.asStateFlow()

    private var lastSampleAtMs: Long? = null
    private var rateWindowStartMs = 0L
    private var rateWindowCount = 0
    private var rateHz = 0

    /** Collects sensor samples until cancelled. Each call starts from a fresh estimator. */
    suspend fun run() {
        if (!source.isAvailable) {
            _state.value = idleState().copy(status = SensorStatus.Unavailable)
            return
        }
        estimator.reset(zero.offsetDeg)
        mapper.reset()
        peakHold.reset()
        lastSampleAtMs = null
        rateWindowStartMs = clock.nowMs()
        rateWindowCount = 0
        rateHz = 0
        _state.value = idleState()

        coroutineScope {
            val watchdog = launch { watchForStaleSamples() }
            source.samples().collect { onSample(it) }
            watchdog.cancel()
        }
    }

    /** Makes the current wheel position the straight-ahead reference. Ignored until a sample has arrived. */
    fun setStraight() {
        if (!estimator.isInitialized) return
        zero.setStraight(estimator.angleDeg)
        estimator.rebase(zero.offsetDeg)
        mapper.reset()
        peakHold.reset()
        _state.update {
            it.copy(
                angleDeg = 0f,
                rawAngleDeg = zero.offsetDeg,
                liveGrade = Grade.Neutral,
                peakGrade = Grade.Neutral,
                zeroOffsetDeg = zero.offsetDeg,
                isCalibrated = true,
            )
        }
    }

    /** Stores [library] and publishes it. The applied config and the live grades are not touched. */
    fun updateLibrary(library: ScaleLibrary) {
        libraryStorage.save(library)
        _library.value = library
    }

    /**
     * Uses [newConfig] from now on and stores it. The grade mapper and peak hold are rebuilt (their old levels no longer
     * mean anything), so the live and held grades are cleared until the next sample. The angle estimator, the zero offset
     * and the sensor status are not touched, so the wheel angle does not jump.
     */
    fun applyConfig(newConfig: GradeConfig) {
        configStorage.save(newConfig)
        _config.value = newConfig
        mapper = GradeMapper(newConfig)
        peakHold = newPeakHold(newConfig)
        _state.update { it.copy(liveGrade = Grade.Neutral, peakGrade = Grade.Neutral) }
    }

    /**
     * Stores [newSettings] and publishes them. When the peak delay changed, the peak hold is rebuilt with the new delay
     * and the held peak is cleared; the live grade, the angle, the zero offset and the sensor status are not touched.
     * A change of any other setting leaves the held peak alone.
     */
    fun updateSettings(newSettings: RecceSettings) {
        val delayChanged = newSettings.peakDelayMs != _settings.value.peakDelayMs
        settingsStorage.save(newSettings)
        _settings.value = newSettings
        if (delayChanged) {
            peakHold = newPeakHold(_config.value)
            _state.update { it.copy(peakGrade = Grade.Neutral) }
        }
    }

    /** The peak hold uses the delay from the settings, not the one in [config]; the mapper keeps the plain config. */
    private fun newPeakHold(config: GradeConfig) =
        PeakHold(config.copy(peakResetMs = _settings.value.peakDelayMs.toLong()), clock)

    private fun idleState() = RecceUiState(
        status = SensorStatus.Stale,
        zeroOffsetDeg = zero.offsetDeg,
        isCalibrated = zero.isCalibrated,
    )

    private fun onSample(sample: OrientationSample) {
        lastSampleAtMs = clock.nowMs()
        rateWindowCount++
        val angle = estimator.update(sample)
        val live = mapper.map(angle)
        val peak = peakHold.update(live)
        _state.value = RecceUiState(
            status = SensorStatus.Live,
            angleDeg = angle,
            rawAngleDeg = angle + zero.offsetDeg,
            liveGrade = live,
            peakGrade = peak,
            zeroOffsetDeg = zero.offsetDeg,
            isCalibrated = zero.isCalibrated,
            sampleRateHz = rateHz,
        )
    }

    private suspend fun watchForStaleSamples() {
        while (true) {
            delay(WATCHDOG_INTERVAL_MS)
            val now = clock.nowMs()
            if (now - rateWindowStartMs >= RATE_WINDOW_MS) {
                rateHz = rateWindowCount
                rateWindowCount = 0
                rateWindowStartMs = now
            }
            val last = lastSampleAtMs ?: continue
            if (_state.value.status == SensorStatus.Live && now - last >= _config.value.staleAfterMs) {
                mapper.reset()
                peakHold.reset()
                rateHz = 0
                _state.update {
                    it.copy(
                        status = SensorStatus.Stale,
                        liveGrade = Grade.Neutral,
                        peakGrade = Grade.Neutral,
                        sampleRateHz = 0,
                    )
                }
            }
        }
    }
}
