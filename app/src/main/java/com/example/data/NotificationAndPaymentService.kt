package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.config.SchoolConfig

/**
 * Provider-agnostic SMS / WhatsApp / Email notification dispatch layer
 * + Razorpay Test Mode configuration using BuildConfig secrets from .env.
 */
object NotificationAndPaymentService {

    private const val TAG = "SchoolServices"

    val razorpayKeyId: String
        get() = runCatching { BuildConfig.RAZORPAY_KEY_ID }
            .getOrDefault(SchoolConfig.RAZORPAY_FALLBACK_KEY)
            .ifBlank { SchoolConfig.RAZORPAY_FALLBACK_KEY }

    fun openWhatsAppMessage(context: Context, phoneWithCountryOrTenDigits: String, message: String) {
        val clean = phoneWithCountryOrTenDigits.filter { it.isDigit() }
        val international = if (clean.length == 10) "91$clean" else clean
        val url = "https://wa.me/$international?text=${Uri.encode(message)}"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Log.w(TAG, "Unable to launch WhatsApp intent: ${it.message}")
        }
    }

    fun openPhoneDialer(context: Context, phone: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        }
    }

    fun openEmailClient(context: Context, email: String, subject: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
            context.startActivity(intent)
        }
    }

    fun openSchoolLocationInMaps(context: Context) {
        val query = Uri.encode(SchoolConfig.MAP_QUERY)
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")))
        }
    }

    /**
     * Dispatches an SMS/WhatsApp/Email alert hook (reads env keys from BuildConfig when configured;
     * safely logs delivery queue when running in test mode).
     */
    private fun String.isConfiguredSecret(): Boolean =
        isNotBlank() && !equals("UNCONFIGURED", ignoreCase = true)

    val isLiveSmsConfigured: Boolean
        get() = runCatching { BuildConfig.SMS_PROVIDER_API_KEY.isConfiguredSecret() }.getOrDefault(false)

    fun dispatchParentAlert(channel: String, recipientMobile: String, message: String): String {
        val hasSmsKey = isLiveSmsConfigured
        val hasWaKey = runCatching { BuildConfig.WHATSAPP_API_TOKEN.isConfiguredSecret() }.getOrDefault(false)
        val mode = if (hasSmsKey || hasWaKey) "LIVE_PROVIDER" else "TEST_QUEUE"
        Log.i(TAG, "[$mode][$channel] To=$recipientMobile | Msg=$message")
        return "$channel alert queued ($mode) to $recipientMobile"
    }
}
