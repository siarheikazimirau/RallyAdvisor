package com.kazimirau.rallyadvisor.recce

class FakeGradeConfigStorage(var value: GradeConfig? = null) : GradeConfigStorage {
    var saveCount = 0
    override fun load(): GradeConfig? = value
    override fun save(config: GradeConfig) {
        value = config
        saveCount++
    }
}
