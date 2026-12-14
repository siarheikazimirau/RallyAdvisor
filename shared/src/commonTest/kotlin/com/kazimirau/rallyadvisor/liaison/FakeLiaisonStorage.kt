package com.kazimirau.rallyadvisor.liaison

class FakeLiaisonStorage(var snapshot: LiaisonSnapshot? = null) : LiaisonStorage {
    var saves = 0
    override fun load(): LiaisonSnapshot? = snapshot
    override fun save(snapshot: LiaisonSnapshot) {
        this.snapshot = snapshot
        saves++
    }
}
