package com.miamo.core5.service

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.miamo.core5.widget.PullUpCounterWidget

class WidgetMidnightResetWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d("WidgetMidnightResetWorker", "Triggering midnight widget reset")
        try {
            PullUpCounterWidget.updateAllWidgetsNow(applicationContext)
            return Result.success()
        } catch (e: Exception) {
            Log.e("WidgetMidnightResetWorker", "Failed to reset widget", e)
            return Result.retry()
        }
    }
}
