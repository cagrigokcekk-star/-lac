package com.example.ilac

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val FIRE = "com.example.ilac.FIRE"
        const val TAKEN = "com.example.ilac.TAKEN"
        const val SNOOZE = "com.example.ilac.SNOOZE"
        const val CH = "ilac_alarm"
    }

    @Suppress("DEPRECATION")
    override fun onReceive(c: Context, intent: Intent) {
        val i = intent.getIntExtra("i", 0)
        val nm = c.getSystemService(NotificationManager::class.java)
        when (intent.action) {
            TAKEN -> { Scheduler.setTaken(c, i, true); Scheduler.cancelSnooze(c, i); nm.cancel(i) }
            SNOOZE -> { Scheduler.snooze(c, i); nm.cancel(i) }
            else -> {
                Scheduler.schedule(c, i) // bir sonraki gün için yeniden kur
                if (Scheduler.isTaken(c, i)) return
                val ch = NotificationChannel(CH, "İlaç hatırlatma", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                    )
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 500)
                }
                nm.createNotificationChannel(ch)
                fun act(a: String, code: Int) = PendingIntent.getBroadcast(
                    c, code + i, Intent(c, AlarmReceiver::class.java).setAction(a).putExtra("i", i),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val open = PendingIntent.getActivity(
                    c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
                )
                val n = Notification.Builder(c, CH)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("💊 İlaç zamanı")
                    .setContentText("${Scheduler.names[i]} ilacınızı içme zamanı")
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setContentIntent(open)
                    .addAction(Notification.Action.Builder(0, "İçtim ✓", act(TAKEN, 100)).build())
                    .addAction(Notification.Action.Builder(0, "10 dk ertele", act(SNOOZE, 200)).build())
                    .build()
                nm.notify(i, n)
            }
        }
    }
}
