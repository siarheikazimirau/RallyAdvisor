package com.kazimirau.rallyadvisor.recce

class FakeScaleLibraryStorage(var value: ScaleLibrary? = null) : ScaleLibraryStorage {
    var saveCount = 0
    override fun load(): ScaleLibrary? = value
    override fun save(library: ScaleLibrary) {
        value = library
        saveCount++
    }
}
