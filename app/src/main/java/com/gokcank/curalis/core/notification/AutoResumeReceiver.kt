package com.gokcank.curalis.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Planlanan dönüş gününün başında çalar (bkz. AlarmScheduler.scheduleAutoResume, ADR-015). */
@AndroidEntryPoint
class AutoResumeReceiver : BroadcastReceiver() {

    @Inject
    lateinit var autoResume: AutoResume

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                autoResume.run()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
