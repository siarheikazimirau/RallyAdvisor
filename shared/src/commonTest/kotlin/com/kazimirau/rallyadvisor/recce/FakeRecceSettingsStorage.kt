package com.kazimirau.rallyadvisor.recce

class FakeRecceSettingsStorage(var value: RecceSettings = RecceSettings()) : RecceSettingsStorage {
    var saveCount = 0
    override fun load(): RecceSettings = value
    override fun save(settings: RecceSettings) {
        value = settings
        saveCount++
    }
}
