package com.shadowsiul.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shadowsiul.alarm.data.AlarmRepository

class UpcomingRevealReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runAsync { AlarmRepository(context).refreshUpcomingNotification() }
    }
}
