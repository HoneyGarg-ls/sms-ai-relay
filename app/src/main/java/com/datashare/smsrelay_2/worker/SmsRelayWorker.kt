package com.datashare.smsrelay_2.worker

import android.content.Context
import android.telephony.SmsManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.datashare.smsrelay_2.ActivityLog
import com.datashare.smsrelay_2.network.AiRepository
import java.io.IOException

class SmsRelayWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_SENDER  = "sender"
        const val KEY_MESSAGE = "message"
        private const val MAX_ATTEMPTS = 3
    }

    override suspend fun doWork(): Result {
        val sender  = inputData.getString(KEY_SENDER)  ?: return Result.failure()
        val message = inputData.getString(KEY_MESSAGE) ?: return Result.failure()

        return try {
            ActivityLog.add("Fetching AI response for $sender...")
            val aiResponse = AiRepository().getAiResponse(message)
            sendSms(sender, aiResponse)
            ActivityLog.add("Response sent to $sender ✓")
            Result.success()
        } catch (e: IOException) {
            if (runAttemptCount < MAX_ATTEMPTS) {
                ActivityLog.add("Network error — retrying (attempt ${runAttemptCount + 1})")
                Result.retry()
            } else {
                val errorMsg = "Sorry, could not reach AI. Please try again later."
                sendSms(sender, errorMsg)
                ActivityLog.add("Failed after $MAX_ATTEMPTS attempts — gave up")
                Result.failure()
            }
        } catch (e: Exception) {
            val errorMsg = "Unexpected error: ${e.message}"
            sendSms(sender, errorMsg)
            ActivityLog.add("Error for $sender: ${e.message}")
            Result.failure()
        }
    }

    private fun sendSms(recipient: String, text: String) {
        val smsManager = applicationContext.getSystemService(SmsManager::class.java)
        val parts = smsManager.divideMessage(text)
        if (parts.size == 1) {
            smsManager.sendTextMessage(recipient, null, text, null, null)
        } else {
            smsManager.sendMultipartTextMessage(recipient, null, parts, null, null)
        }
    }
}
