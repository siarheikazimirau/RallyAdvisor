package com.kazimirau.rallyadvisor.recce

/** A saved grade scale: its [name], its [config], and the ready-made preset it started as ([presetKey]), if any. */
data class NamedScale(val name: String, val config: GradeConfig, val presetKey: GradeScalePreset?)

/** The user's saved grade scales (1 to [MAX_SCALES]). Immutable: every operation returns a new library. */
data class ScaleLibrary(val items: List<NamedScale>) {
    init {
        require(items.size in 1..MAX_SCALES) { "A library holds 1 to $MAX_SCALES scales, got ${items.size}" }
    }

    val canDelete: Boolean get() = items.size > 1
    val canAdd: Boolean get() = items.size < MAX_SCALES

    /** Replaces the config of the scale at [index]; its name and preset key stay. */
    fun save(index: Int, config: GradeConfig): ScaleLibrary =
        ScaleLibrary(items.mapIndexed { i, item -> if (i == index) item.copy(config = config) else item })

    /**
     * Appends a copy of [config] under [name] (trimmed); the other scales stay as they are. The caller must check
     * [nameError] first: this does not validate the name.
     */
    fun saveAs(name: String, config: GradeConfig): ScaleLibrary {
        require(canAdd) { "The library already holds $MAX_SCALES scales" }
        return ScaleLibrary(items + NamedScale(name.trim(), config, null))
    }

    fun delete(index: Int): ScaleLibrary {
        require(canDelete) { "The last scale cannot be deleted" }
        return ScaleLibrary(items.filterIndexed { i, _ -> i != index })
    }

    /**
     * The neighbour to select after the scale at [deleted] was removed. Call it on the library from BEFORE the delete
     * (it counts the scales that were still there).
     */
    fun indexAfterDelete(deleted: Int): Int = minOf(deleted, items.size - 2)

    /**
     * Deletes the scale at [index] while [selected] is the selected scale of this library. Returns the new library and
     * the new selected index: deleting the selected scale selects its neighbour ([indexAfterDelete]), deleting a scale
     * before it shifts the selection down by one, deleting one after it leaves the selection where it is.
     */
    fun deleteKeepingSelection(index: Int, selected: Int): Pair<ScaleLibrary, Int> {
        val newSelected = when {
            index == selected -> indexAfterDelete(index)
            index < selected -> selected - 1
            else -> selected
        }
        return delete(index) to newSelected
    }

    /** The index of the first scale whose config equals [config], or null. */
    fun indexOfConfig(config: GradeConfig): Int? = items.indexOfFirst { it.config == config }.takeIf { it >= 0 }

    fun canResetToDefault(index: Int): Boolean = items[index].presetKey != null

    /**
     * Why [name] cannot name a scale, or null when it can. The English preset titles and [localizedPresetTitles] are
     * reserved, compared ignoring case, even when the matching preset scale was deleted.
     */
    fun nameError(name: String, localizedPresetTitles: Set<String> = emptySet()): FieldMessage? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return FieldMessage.EnterName(MAX_NAME_LENGTH)
        if (trimmed.length > MAX_NAME_LENGTH) return FieldMessage.AtMostChars(MAX_NAME_LENGTH)
        val taken = items.map { it.name } + GradeScalePreset.entries.map { it.title } + localizedPresetTitles
        if (taken.any { it.equals(trimmed, ignoreCase = true) }) return FieldMessage.AlreadyUsed
        return null
    }

    companion object {
        const val MAX_SCALES = 10
        const val MAX_NAME_LENGTH = 12

        /** The four presets, in enum order, named by their titles. */
        fun seeded(): ScaleLibrary =
            ScaleLibrary(GradeScalePreset.entries.map { NamedScale(it.title, it.config(), it) })

        /** [seeded], plus [applied] under [extraName] at the end when no seeded scale has that config. */
        fun initial(applied: GradeConfig, extraName: String): ScaleLibrary {
            val seeded = seeded()
            return if (seeded.items.any { it.config == applied }) seeded
            else ScaleLibrary(seeded.items + NamedScale(extraName, applied, null))
        }
    }
}
