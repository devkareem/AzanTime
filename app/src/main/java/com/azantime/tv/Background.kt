package com.azantime.tv

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Work that outlives a screen, such as fetching the chosen azan. */
val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
