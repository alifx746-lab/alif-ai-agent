package com.heyboys.agent

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.*
import java.util.Calendar

object Scheduler {
    private fun intent(c: Context, id: Int) = PendingIntent.getBroadcast(c, id,
        Intent(c, AlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun schedule(c: Context, t: Task) {
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, t.hour); set(Calendar.MINUTE, t.minute)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val am = c.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms())
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(c, t.id))
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(c, t.id))
    }

    fun cancel(c: Context, id: Int) = c.getSystemService(AlarmManager::class.java).cancel(intent(c, id))
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val store = Store(c)
        val task = store.tasks.find { it.id == i.getIntExtra("id", -1) } ?: return
        WorkManager.getInstance(c).enqueue(OneTimeWorkRequestBuilder<TaskWorker>()
            .setInputData(workDataOf("cmd" to task.command, "pkg" to task.pkg, "id" to task.id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build())
        if (task.daily) Scheduler.schedule(c, task)
        else store.tasks = store.tasks.filter { it.id != task.id }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Store(c).tasks.forEach { Scheduler.schedule(c, it) }
}

class TaskWorker(c: Context, params: WorkerParameters) : CoroutineWorker(c, params) {
    override suspend fun doWork(): Result {
        val app = Store(applicationContext).connectors.find { it.pkg == inputData.getString("pkg") }
            ?: return Result.success()
        val result = Agent.handle(applicationContext,
            "For the app ${app.label}: ${inputData.getString("cmd")}", scheduled = true)
        showResultNotification(applicationContext, result, 100 + inputData.getInt("id", 0))
        return Result.success()
    }
}