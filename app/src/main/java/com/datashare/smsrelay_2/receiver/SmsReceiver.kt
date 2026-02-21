package com.datashare.smsrelay_2.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.datashare.smsrelay_2.ActivityLog
import com.datashare.smsrelay_2.worker.SmsRelayWorker

class SmsReceiver : BroadcastReceiver() {

    companion object {
        const val PREFIX = "#ask"           // any SMS starting with this gets relayed
    }

    private fun normalizeNumber(number: String): String =
        number.replace("+91", "").replace(" ", "").replace("-", "").trim()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return

        val pdus = intent.extras?.get("pdus") as? Array<Any> ?: return

        for (pdu in pdus) {
            val sms     = SmsMessage.createFromPdu(pdu as ByteArray)
            val sender  = sms.originatingAddress ?: continue
            val body    = sms.messageBody ?: continue

            // Only process messages that start with #ask (case-insensitive)
            if (!body.trimStart().startsWith(PREFIX, ignoreCase = true)) continue

            // Strip the prefix and any leading whitespace to get the clean query
            val query = body.trimStart()
                .substring(PREFIX.length)
                .trimStart()

            if (query.isBlank()) continue

            val normalizedSender = normalizeNumber(sender)

            ActivityLog.add("Query from $normalizedSender: \"$query\"")

            val inputData = Data.Builder()
                .putString(SmsRelayWorker.KEY_SENDER, normalizedSender)
                .putString(SmsRelayWorker.KEY_MESSAGE, query)
                .build()

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SmsRelayWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }
}
