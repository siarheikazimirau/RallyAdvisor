package com.kazimirau.rallyadvisor.liaison

import com.kazimirau.rallyadvisor.recce.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class EditorTarget { Odometer1, Odometer2, Arrival }

/** [unit] is the unit an odometer editor was opened in; it is applied in that unit whatever the setting is by then. */
data class ActiveEditor(val target: EditorTarget, val editor: DigitEditor, val unit: DistanceUnit = DistanceUnit.Km)

data class LiaisonUiState(
    val odometer1: Odometer = Odometer(),
    val odometer2: Odometer = Odometer(),
    /** The arrival instant (epoch milliseconds), or null when none is set. */
    val arrivalMillis: Long? = null,
    val editor: ActiveEditor? = null,
    val permission: Boolean = false,
    val tracking: Boolean = false,
    /** The phone's location setting is on (only meaningful while [tracking]). */
    val locationOn: Boolean = true,
    /** The user pressed Stop; GPS is not restarted automatically until they ask. */
    val stoppedByUser: Boolean = false,
    /** Monotonic time ([Clock]) at which the last fix arrived. */
    val lastFixReceivedMs: Long? = null,
    val lastFixAccurate: Boolean = false,
    /** The latest speed sample in metres per second, or null (see [speedText]). */
    val speedMps: Double? = null,
    /** Monotonic time ([Clock]) at which [speedMps] arrived. */
    val speedReceivedMs: Long? = null,
)

/** A speed older than this is shown as "--". */
const val SPEED_FRESH_MS = 3_000L

/** The speedometer text: whole km/h (or mph for [unit] Mi), "0" under [minSpeedMps] (the filter's minimum speed), "--" when not tracking or without a fresh sample. */
fun speedText(
    state: LiaisonUiState,
    nowMs: Long,
    minSpeedMps: Float = GpsFilterConfig().minSpeedMps,
    unit: DistanceUnit = DistanceUnit.Km,
): String {
    val speed = state.speedMps
    val received = state.speedReceivedMs
    if (!state.tracking || speed == null || received == null || nowMs - received > SPEED_FRESH_MS) return "--"
    if (speed < minSpeedMps) return "0"
    return (speed * unit.speedPerMps).roundToInt().toString()
}

fun gpsStatus(state: LiaisonUiState, nowMs: Long, config: GpsFilterConfig = GpsFilterConfig()): GpsStatus = when {
    !state.permission -> GpsStatus.NoPermission
    !state.tracking -> GpsStatus.Off
    !state.locationOn -> GpsStatus.LocationOff
    state.lastFixReceivedMs == null || !state.lastFixAccurate ||
        nowMs - state.lastFixReceivedMs > config.goodFixAgeMs -> GpsStatus.Searching
    else -> GpsStatus.Good
}

/**
 * The state of Liaison Mode. One instance per process, shared by the screen and the GPS service. Every call must come
 * from the main thread. Time remaining is not stored: the screen derives it from the arrival instant and the clock.
 */
class LiaisonModel(
    private val storage: LiaisonStorage,
    private val wallClock: WallClock,
    private val monotonic: Clock,
    private val tracker: DistanceTracker = DistanceTracker(),
    private val filter: GpsFilterConfig = GpsFilterConfig(),
    private val saveIntervalMs: Long = 5_000L,
) {
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<LiaisonUiState> = _state.asStateFlow()

    /** The minimum speed of the GPS filter; the speedometer shows 0 below it. */
    val minSpeedMps: Float get() = filter.minSpeedMps

    /** The throttle runs on fix time (the Android layer feeds elapsedRealtime); [monotonic] is only for the GPS status. */
    private var lastSaveFixMs: Long? = null
    private var latestFixMs: Long? = null
    private var dirty = false

    private fun initialState(): LiaisonUiState {
        val saved = storage.load() ?: return LiaisonUiState()
        fun valid(mm: Long) = if (mm in 0 until Odometer.WRAP_MM) mm else 0L
        return LiaisonUiState(
            odometer1 = Odometer(valid(saved.odometer1Mm)),
            odometer2 = Odometer(valid(saved.odometer2Mm)),
            arrivalMillis = saved.arrivalMillis,
            stoppedByUser = saved.stoppedByUser,
        )
    }

    fun onFix(fix: GpsFix) {
        val mm = tracker.onFix(fix)
        val now = monotonic.nowMs()
        val sample = tracker.lastSpeed   // set only when this very fix produced a sample
        _state.update {
            it.copy(
                odometer1 = it.odometer1.add(mm),
                odometer2 = it.odometer2.add(mm),
                lastFixReceivedMs = now,
                lastFixAccurate = fix.accuracyM <= filter.maxAccuracyM,
                speedMps = sample?.speedMps ?: it.speedMps,
                speedReceivedMs = if (sample != null) now else it.speedReceivedMs,
            )
        }
        if (mm > 0) dirty = true
        latestFixMs = fix.timeMs
        val baseline = lastSaveFixMs ?: fix.timeMs.also { lastSaveFixMs = it }
        // Any fix, also a stationary one, writes the pending distance once enough fix time has passed.
        if (dirty && fix.timeMs - baseline >= saveIntervalMs) save()
    }

    /** A short tap in the Odometer 1 card: resets Odometer 1. Ignored while an editor is open. */
    fun tapReset() {
        if (_state.value.editor != null) return
        _state.update { it.copy(odometer1 = Odometer()) }
        save()
    }

    fun openOdometerEditor(target: EditorTarget, unit: DistanceUnit = DistanceUnit.Km) {
        require(target != EditorTarget.Arrival)
        val s = _state.value
        val value = if (target == EditorTarget.Odometer1) s.odometer1 else s.odometer2
        _state.update { it.copy(editor = ActiveEditor(target, DigitEditor.odometer(value.hundredthsIn(unit)), unit)) }
    }

    /** Starts from the set arrival, or from the current time with seconds at zero. */
    fun openArrivalEditor() {
        val set = _state.value.arrivalMillis
        val seconds = if (set != null) {
            ArrivalTime.secondsOfDay(set, wallClock)
        } else {
            ArrivalTime.secondsOfDay(wallClock.nowMillis(), wallClock) / 60 * 60
        }
        _state.update { it.copy(editor = ActiveEditor(EditorTarget.Arrival, DigitEditor.time(seconds))) }
    }

    fun editorUp(index: Int) = changeEditor { it.up(index) }

    fun editorDown(index: Int) = changeEditor { it.down(index) }

    /** Sets what the editor is editing to zero (the arrival: cleared) at once, closes the editor and saves. */
    fun editorReset() {
        val open = _state.value.editor ?: return
        _state.update {
            when (open.target) {
                EditorTarget.Odometer1 -> it.copy(odometer1 = Odometer(), editor = null)
                EditorTarget.Odometer2 -> it.copy(odometer2 = Odometer(), editor = null)
                EditorTarget.Arrival -> it.copy(arrivalMillis = null, editor = null)
            }
        }
        save()
    }

    /** Back, or a long press elsewhere: close without storing. */
    fun closeEditor() {
        _state.update { it.copy(editor = null) }
    }

    fun applyEditor() {
        val open = _state.value.editor ?: return
        _state.update {
            when (open.target) {
                EditorTarget.Odometer1 -> it.copy(odometer1 = Odometer.fromHundredths(open.editor.asNumber, open.unit), editor = null)
                EditorTarget.Odometer2 -> it.copy(odometer2 = Odometer.fromHundredths(open.editor.asNumber, open.unit), editor = null)
                EditorTarget.Arrival -> it.copy(
                    arrivalMillis = ArrivalTime.resolve(open.editor.secondsOfDay, wallClock.nowMillis(), wallClock),
                    editor = null,
                )
            }
        }
        save()
    }

    fun setPermission(granted: Boolean) {
        _state.update { it.copy(permission = granted) }
    }

    fun setLocationEnabled(on: Boolean) {
        _state.update { it.copy(locationOn = on) }
    }

    /** Switching tracking on or off forgets the last fix, so no distance is counted across the switch. */
    fun setTracking(on: Boolean) {
        val changed = _state.value.tracking != on
        if (changed) tracker.reset()
        _state.update {
            it.copy(
                tracking = on,
                lastFixReceivedMs = if (on) it.lastFixReceivedMs else null,
                speedMps = if (changed) null else it.speedMps,
                speedReceivedMs = if (changed) null else it.speedReceivedMs,
            )
        }
    }

    fun stopByUser() {
        setTracking(false)
        _state.update { it.copy(stoppedByUser = true) }
        save()
    }

    /** Called on every non-Liaison emission at start-up, so it writes only when the flag was set. */
    fun clearUserStop() {
        if (!_state.value.stoppedByUser) return
        _state.update { it.copy(stoppedByUser = false) }
        save()
    }

    /** Write the current values now (the app goes to the background, the service stops). */
    fun flush() = save()

    private fun changeEditor(change: (DigitEditor) -> DigitEditor) {
        _state.update { s -> s.editor?.let { s.copy(editor = it.copy(editor = change(it.editor))) } ?: s }
    }

    private fun save() {
        dirty = false
        lastSaveFixMs = latestFixMs ?: lastSaveFixMs
        val s = _state.value
        storage.save(LiaisonSnapshot(s.odometer1.mm, s.odometer2.mm, s.arrivalMillis, s.stoppedByUser))
    }
}
