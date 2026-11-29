package com.example.ilac

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.text.SimpleDateFormat
import java.util.*

object Scheduler {
    private val defH = intArrayOf(8, 20)
    private val defM = intArrayOf(20, 0)
    val names = arrayOf("Sabah", "Akşam")

    private fun p(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    fun hour(c: Context, i: Int) = p(c).getInt("h$i", defH[i])
    fun minute(c: Context, i: Int) = p(c).getInt("m$i", defM[i])
    fun setTime(c: Context, i: Int, h: Int, m: Int) =
        p(c).edit().putInt("h$i", h).putInt("m$i", m).apply()
    fun isOn(c: Context, i: Int) = p(c).getBoolean("on$i", true)
    fun setOn(c: Context, i: Int, v: Boolean) = p(c).edit().putBoolean("on$i", v).apply()

    private fun key(i: Int) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + "_$i"
    fun isTaken(c: Context, i: Int) = p(c).getBoolean("t_" + key(i), false)
    fun setTaken(c: Context, i: Int, v: Boolean) = p(c).edit().putBoolean("t_" + key(i), v).apply()

    private fun pi(c: Context, i: Int, snooze: Boolean): PendingIntent {
        val it = Intent(c, AlarmReceiver::class.java).setAction(AlarmReceiver.FIRE).putExtra("i", i)
        return PendingIntent.getBroadcast(
            c, if (snooze) 10 + i else i, it,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setAt(c: Context, at: Long, pi: PendingIntent) {
        val am = c.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun schedule(c: Context, i: Int) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(pi(c, i, false))
        if (!isOn(c, i)) return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour(c, i)); set(Calendar.MINUTE, minute(c, i))
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        setAt(c, cal.timeInMillis, pi(c, i, false))
    }

    fun scheduleAll(c: Context) { for (i in 0..1) schedule(c, i) }

    fun snooze(c: Context, i: Int) =
        setAt(c, System.currentTimeMillis() + 10 * 60 * 1000, pi(c, i, true))

    fun cancelSnooze(c: Context, i: Int) =
        c.getSystemService(AlarmManager::class.java).cancel(pi(c, i, true))
}
