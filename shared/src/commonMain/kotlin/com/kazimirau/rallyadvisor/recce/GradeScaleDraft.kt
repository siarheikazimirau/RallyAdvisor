package com.kazimirau.rallyadvisor.recce

import kotlin.math.roundToInt

/** One grade as typed: its label and, except for the sharpest grade, its upper bound in degrees. */
data class GradeRowDraft(val label: String, val bound: String)

/** One grade of the preview bar: its name and the angles it covers, in whole degrees. */
data class PreviewSegment(val label: String, val fromDeg: Int, val toDeg: Int)

/** Outcome of checking a [GradeScaleDraft]. */
data class ScaleDraftValidation(
    /** Problem with the "grade nothing to" angle; null when fine. */
    val deadZoneError: FieldMessage?,
    /** One entry per row; null when the label is fine. */
    val labelErrors: List<FieldMessage?>,
    /** One entry per row; null when the bound is fine. The sharpest row has no bound, so its entry is always null. */
    val boundErrors: List<FieldMessage?>,
    val hysteresisError: FieldMessage?,
    /** A problem with the form as a whole; only set if every field looks fine yet the values are rejected. */
    val formError: FieldMessage?,
    /** The config the draft describes, or null while any error is present. */
    val config: GradeConfig?,
) {
    val isValid: Boolean get() = config != null
}

/**
 * The grade scale as the text being typed: the "grade nothing to" angle, the grades (mildest first, a label and an upper
 * bound each, the sharpest has no bound) and the hysteresis. [validate] checks every field and the whole form and builds
 * a [GradeConfig] only when everything is valid. [GradeConfig] stays the final authority on what is valid: the checks
 * here exist to give a message per field, and a test keeps both verdicts identical.
 */
data class GradeScaleDraft(
    val deadZone: String,
    val rows: List<GradeRowDraft>,
    val hysteresis: String,
) {
    init {
        require(rows.size in GradeScale.MIN_GRADES..GradeScale.MAX_GRADES) {
            "A draft needs ${GradeScale.MIN_GRADES} to ${GradeScale.MAX_GRADES} grades, got ${rows.size}"
        }
    }

    val canAdd: Boolean get() = rows.size < GradeScale.MAX_GRADES
    val canDelete: Boolean get() = rows.size > GradeScale.MIN_GRADES

    fun withDeadZone(text: String): GradeScaleDraft = copy(deadZone = text)

    fun withLabel(index: Int, text: String): GradeScaleDraft =
        copy(rows = rows.mapIndexed { i, r -> if (i == index) r.copy(label = text) else r })

    fun withBound(index: Int, text: String): GradeScaleDraft =
        copy(rows = rows.mapIndexed { i, r -> if (i == index) r.copy(bound = text) else r })

    fun withHysteresis(text: String): GradeScaleDraft = copy(hysteresis = text)

    /** Appends a new sharpest row with an empty label. The old last row gets a suggested bound. Does nothing at 12. */
    fun addGrade(): GradeScaleDraft {
        if (!canAdd) return this
        val lastIndex = rows.lastIndex
        val suggested = suggestedBound(rows[lastIndex - 1].bound)
        val updated = rows.mapIndexed { i, r -> if (i == lastIndex) r.copy(bound = suggested) else r }
        return copy(rows = updated + GradeRowDraft(label = "", bound = ""))
    }

    /**
     * Inserts a new row with an empty label right after row [index]. Its bound is halfway between the bounds of the
     * rows around it, or 1.5 times [index]'s bound when the next row is the sharpest (which has none); it is left empty
     * when there is no whole number in between. After the sharpest row this is [addGrade]. Does nothing at 12 or for a
     * bad [index].
     */
    fun insertGradeAfter(index: Int): GradeScaleDraft {
        if (!canAdd || index !in rows.indices) return this
        if (index == rows.lastIndex) return addGrade()
        val bound = if (index + 1 == rows.lastIndex) {
            suggestedBound(rows[index].bound)
        } else {
            boundBetween(rows[index].bound, rows[index + 1].bound)
        }
        return copy(rows = rows.take(index + 1) + GradeRowDraft(label = "", bound = bound) + rows.drop(index + 1))
    }

    /**
     * Inserts a new row with an empty label right above row [index]. Above any row but the first it is
     * [insertGradeAfter] the row before; above the first (mildest) row the new row is the new mildest one, with a bound
     * halfway between the "grade nothing to" angle and the old first bound (empty when no whole number fits). Does
     * nothing at 12 or for a bad [index].
     */
    fun insertGradeBefore(index: Int): GradeScaleDraft {
        if (!canAdd || index !in rows.indices) return this
        if (index > 0) return insertGradeAfter(index - 1)
        return copy(rows = listOf(GradeRowDraft(label = "", bound = boundBetween(deadZone, rows[0].bound))) + rows)
    }

    /** Removes row [index]. If it was the sharpest row, the new last row's bound is cleared. Does nothing at 2. */
    fun deleteGrade(index: Int): GradeScaleDraft {
        if (!canDelete || index !in rows.indices) return this
        val remaining = rows.filterIndexed { i, _ -> i != index }
        val fixed = if (index == rows.lastIndex) {
            remaining.mapIndexed { i, r -> if (i == remaining.lastIndex) r.copy(bound = "") else r }
        } else {
            remaining
        }
        return copy(rows = fixed)
    }

    /**
     * The grades as the preview bar draws them: each from the previous threshold (the first from the "grade nothing to"
     * angle) up to its own bound. The sharpest has no bound, so it is drawn up to 1.5 times its start (at least one
     * degree more). Null unless the angle and the bounds are whole numbers that strictly increase; labels and the
     * hysteresis are not checked, since only the shape is drawn.
     */
    fun previewSegments(): List<PreviewSegment>? {
        val texts = listOf(deadZone) + rows.dropLast(1).map { it.bound }
        if (texts.any { numberError(it) != null }) return null
        val edges = texts.map { it.toInt() }
        if ((1 until edges.size).any { edges[it] <= edges[it - 1] }) return null
        val sharpestStart = edges.last()
        val ends = edges.drop(1) + maxOf(sharpestStart + 1, sharpestStart * 3 / 2)
        return rows.indices.map { PreviewSegment(gradeName(it), edges[it], ends[it]) }
    }

    /** What a bound field calls its grade: the label, or the 1-based position while the label is empty. */
    fun gradeName(index: Int): String = rows[index].label.trim().ifEmpty { (index + 1).toString() }

    fun validate(): ScaleDraftValidation {
        val n = rows.size
        val labels = rows.map { it.label.trim() }
        val labelErrors = labelErrorsFor(labels)
        val deadZoneError = angleError(deadZone)
        val boundErrors = MutableList<FieldMessage?>(n) { i -> if (i == n - 1) null else angleError(rows[i].bound) }
        var hysteresisError = numberError(hysteresis)

        val numbersOk = deadZoneError == null && hysteresisError == null && (0 until n - 1).all { boundErrors[it] == null }
        if (numbersOk) {
            // edges[0] is the "grade nothing to" angle, edges[i + 1] the bound of row i.
            val edges = listOf(deadZone.toInt()) + (0 until n - 1).map { rows[it].bound.toInt() }
            val h = hysteresis.toInt()
            for (i in 0 until n - 1) {
                if (edges[i + 1] <= edges[i]) {
                    boundErrors[i] = if (i == 0) FieldMessage.MustExceedNothing(edges[0])
                    else FieldMessage.MustExceedGrade(gradeName(i - 1), edges[i])
                }
            }
            val increasing = (0 until n - 1).all { boundErrors[it] == null }
            if (h >= edges[0]) {
                hysteresisError = FieldMessage.HysteresisBelowNothing(edges[0])
            } else if (increasing) {
                val smallestGap = (0 until n - 1).minOf { edges[it + 1] - edges[it] }
                if (2 * h >= smallestGap) {
                    hysteresisError = FieldMessage.HysteresisTooLarge(smallestGap, (smallestGap - 1) / 2)
                }
            }
        }

        val allClear = deadZoneError == null && hysteresisError == null &&
            boundErrors.all { it == null } && labelErrors.all { it == null }
        if (allClear) {
            val config = gradeConfigFromWholeDegrees(
                deadZone.toInt(),
                (0 until n - 1).map { rows[it].bound.toInt() },
                hysteresis.toInt(),
                labels,
            )
            return if (config != null) {
                ScaleDraftValidation(null, labelErrors, boundErrors, null, null, config)
            } else {
                ScaleDraftValidation(null, labelErrors, boundErrors, null, FieldMessage.InvalidCombination, null)
            }
        }
        return ScaleDraftValidation(deadZoneError, labelErrors, boundErrors, hysteresisError, null, null)
    }

    /** The preset the (valid) draft matches exactly, or null: the picker then shows Custom. */
    fun selectedPreset(): GradeScalePreset? = validate().config?.let { GradeScalePreset.matching(it) }

    companion object {
        const val MAX_DIGITS = 4

        /** The largest angle the form accepts for the "grade nothing to" angle and for a grade bound (two turns of the wheel). */
        const val MAX_ANGLE_DEG = 720

        fun from(config: GradeConfig): GradeScaleDraft = GradeScaleDraft(
            deadZone = config.deadZoneDeg.roundToInt().toString(),
            rows = config.labels.mapIndexed { i, label ->
                GradeRowDraft(
                    label = label,
                    bound = config.gradeUpperBoundsDeg.getOrNull(i)?.roundToInt()?.toString() ?: "",
                )
            },
            hysteresis = config.hysteresisDeg.roundToInt().toString(),
        )

        fun from(preset: GradeScalePreset): GradeScaleDraft = from(preset.config())

        val defaults: GradeScaleDraft get() = from(GradeScalePreset.ONE_TO_SIX)

        private fun numberError(text: String): FieldMessage? = when {
            text.isEmpty() -> FieldMessage.EnterWholeNumber
            !text.all { it in '0'..'9' } -> FieldMessage.DigitsOnly
            text.length > MAX_DIGITS -> FieldMessage.AtMostDigits(MAX_DIGITS)
            else -> null
        }

        /** Like [numberError], but for an angle: also at most [MAX_ANGLE_DEG]. The length is checked first, so [toInt] never overflows. */
        private fun angleError(text: String): FieldMessage? = when {
            text.isEmpty() -> FieldMessage.EnterWholeNumber
            !text.all { it in '0'..'9' } -> FieldMessage.DigitsOnly
            text.length > MAX_DIGITS || text.toInt() > MAX_ANGLE_DEG -> FieldMessage.AtMostAngle(MAX_ANGLE_DEG)
            else -> null
        }

        private fun labelErrorsFor(labels: List<String>): List<FieldMessage?> {
            val seen = mutableSetOf<String>()
            return labels.map { label ->
                when {
                    label.isEmpty() -> FieldMessage.EnterLabel(GradeScale.MAX_LABEL_LENGTH)
                    label.length > GradeScale.MAX_LABEL_LENGTH -> FieldMessage.AtMostChars(GradeScale.MAX_LABEL_LENGTH)
                    !seen.add(label.lowercase()) -> FieldMessage.AlreadyUsed
                    else -> null
                }
            }
        }

        /** The whole number halfway between [low] and [high]; empty unless both are numbers with a whole number strictly between. */
        private fun boundBetween(low: String, high: String): String {
            fun number(text: String): Int? =
                if (text.isEmpty() || text.length > MAX_DIGITS || !text.all { it in '0'..'9' }) null else text.toInt()
            val lo = number(low) ?: return ""
            val hi = number(high) ?: return ""
            return if (hi - lo >= 2) ((lo + hi) / 2).toString() else ""
        }

        /** 1.5 times [previous], at least one more, at most [MAX_ANGLE_DEG]; empty when [previous] is not a number. */
        private fun suggestedBound(previous: String): String {
            if (previous.isEmpty() || previous.length > MAX_DIGITS || !previous.all { it in '0'..'9' }) return ""
            val base = previous.toInt()
            return minOf(MAX_ANGLE_DEG, maxOf(base + 1, base * 3 / 2)).toString()
        }
    }
}
