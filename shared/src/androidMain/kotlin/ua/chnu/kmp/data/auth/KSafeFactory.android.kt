package ua.chnu.kmp.data.auth

import android.content.Context
import eu.anifantakis.lib.ksafe.KSafe
import org.koin.mp.KoinPlatform

internal actual fun createKSafe(): KSafe =
    KSafe(KoinPlatform.getKoin().get<Context>().applicationContext)
