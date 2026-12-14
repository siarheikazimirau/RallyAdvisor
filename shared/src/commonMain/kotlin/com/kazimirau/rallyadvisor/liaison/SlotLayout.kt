package com.kazimirau.rallyadvisor.liaison

/** What a big slot on the Liaison screen can show. The order of the entries is the default order of the slots. */
enum class SlotType(val key: String) {
    Odometer1("odometer1"),
    Odometer2("odometer2"),
    Speed("speed"),
}

/** The three big slots, top to bottom, as a permutation of [SlotType]: every type is shown exactly once. */
data class SlotLayout(val slots: List<SlotType> = SlotType.entries.toList()) {
    init {
        require(slots.size == SlotType.entries.size && slots.toSet().size == slots.size) { "not a permutation: $slots" }
    }

    /** Puts [type] in [slot]; the type that was there goes to the slot that held [type] (a swap). */
    fun choose(slot: Int, type: SlotType): SlotLayout {
        val from = slots.indexOf(type)
        if (from == slot) return this
        return SlotLayout(slots.toMutableList().also { it[from] = slots[slot]; it[slot] = type })
    }

    /** The saved form: the keys in slot order, comma-separated. */
    fun encode(): String = slots.joinToString(",") { it.key }

    companion object {
        /** The default layout for null or any text that is not exactly the three keys once each; never throws. */
        fun decode(text: String?): SlotLayout {
            val types = text?.split(',')?.map { key -> SlotType.entries.firstOrNull { it.key == key } ?: return SlotLayout() }
                ?: return SlotLayout()
            return if (types.size == SlotType.entries.size && types.toSet().size == types.size) SlotLayout(types) else SlotLayout()
        }
    }
}
