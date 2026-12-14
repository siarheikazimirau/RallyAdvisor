package com.kazimirau.rallyadvisor.recce

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeOrientationSource(override val isAvailable: Boolean = true) : OrientationSource {
    val flow = MutableSharedFlow<OrientationSample>(extraBufferCapacity = 256)
    override fun samples(): Flow<OrientationSample> = flow
}
