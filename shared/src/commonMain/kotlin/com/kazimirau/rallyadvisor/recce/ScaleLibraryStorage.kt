package com.kazimirau.rallyadvisor.recce

/** Persists the [ScaleLibrary]: the saved grade scales. See [ScaleLibraryCodec] for the format. */
interface ScaleLibraryStorage {
    /** The stored library, or null when nothing valid is stored (missing, partial or invalid values). */
    fun load(): ScaleLibrary?

    fun save(library: ScaleLibrary)
}
