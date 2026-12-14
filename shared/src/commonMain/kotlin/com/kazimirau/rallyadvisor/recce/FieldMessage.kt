package com.kazimirau.rallyadvisor.recce

/** A problem found in the Settings form. The screen turns it into text in the user's language. */
sealed interface FieldMessage {
    data object EnterWholeNumber : FieldMessage
    data object DigitsOnly : FieldMessage
    data class AtMostDigits(val max: Int) : FieldMessage
    /** An angle (the "grade nothing to" angle or a grade bound) is above [max] degrees, or has too many digits. */
    data class AtMostAngle(val max: Int) : FieldMessage
    data class EnterLabel(val max: Int) : FieldMessage
    data class EnterName(val max: Int) : FieldMessage
    data class AtMostChars(val max: Int) : FieldMessage
    data object AlreadyUsed : FieldMessage

    /** A bound must be larger than the "grade nothing to" angle [value]. */
    data class MustExceedNothing(val value: Int) : FieldMessage

    /** A bound must be larger than the bound [value] of the grade named [gradeName]. */
    data class MustExceedGrade(val gradeName: String, val value: Int) : FieldMessage

    data class HysteresisBelowNothing(val nothingEnd: Int) : FieldMessage
    data class HysteresisTooLarge(val smallestGap: Int, val max: Int) : FieldMessage
    data object InvalidCombination : FieldMessage
}
