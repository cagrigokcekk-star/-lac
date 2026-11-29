package com.example.ilac

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val timeBtn = arrayOfNulls<Button>(2)
    private val takeBtn = arrayOfNulls<Button>(2)
    private val status = arrayOfNulls<TextView>(2)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        if (Build.VERSION.SDK_INT >= 31 &&
            !getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        ) startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(40), dp(20), dp(20))
            setBackgroundColor(Color.parseColor("#F6F7F9"))
        }
        root.addView(TextView(this).apply { text = "💊 İlaç Hatırlatıcı"; textSize = 24f; setTextColor(Color.BLACK) })

        for (i in 0..1) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                setBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) }
            }
            val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            head.addView(TextView(this).apply { text = Scheduler.names[i]; textSize = 16f; setTextColor(Color.DKGRAY) },
                LinearLayout.LayoutParams(0, -2, 1f))
            head.addView(Switch(this).apply {
                isChecked = Scheduler.isOn(this@MainActivity, i)
                setOnCheckedChangeListener { _, v ->
                    Scheduler.setOn(this@MainActivity, i, v); Scheduler.schedule(this@MainActivity, i); refresh()
                }
            })
            card.addView(head)
            timeBtn[i] = Button(this).apply {
                textSize = 28f
                setOnClickListener {
                    TimePickerDialog(this@MainActivity, { _, h, m ->
                        Scheduler.setTime(this@MainActivity, i, h, m)
                        Scheduler.schedule(this@MainActivity, i); refresh()
                    }, Scheduler.hour(this@MainActivity, i), Scheduler.minute(this@MainActivity, i), true).show()
                }
            }
            card.addView(timeBtn[i])
            status[i] = TextView(this).apply { textSize = 14f }
            card.addView(status[i])
            takeBtn[i] = Button(this).apply {
                setOnClickListener {
                    Scheduler.setTaken(this@MainActivity, i, !Scheduler.isTaken(this@MainActivity, i)); refresh()
                }
            }
            card.addView(takeBtn[i])
            root.addView(card)
        }
        setContentView(ScrollView(this).apply { addView(root) })
        Scheduler.scheduleAll(this)
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        for (i in 0..1) {
            timeBtn[i]?.text = "%02d:%02d".format(Scheduler.hour(this, i), Scheduler.minute(this, i))
            val t = Scheduler.isTaken(this, i)
            status[i]?.text = if (t) "✓ Bugün alındı" else if (Scheduler.isOn(this, i)) "Bekliyor" else "Kapalı"
            status[i]?.setTextColor(if (t) Color.parseColor("#2F7D6D") else Color.GRAY)
            takeBtn[i]?.text = if (t) "Geri al" else "İçtim ✓"
        }
    }
}
