package com.example.domain

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

object IntentHelpers {

    fun copyToClipboard(context: Context, label: String, value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    fun launchPhonePeOrUpiPayment(
        context: Context,
        upiId: String,
        payeeName: String,
        amount: Double,
        note: String
    ): Boolean {
        val cleanAmount = if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", amount)
        }
        val txNote = note.ifBlank { "Salary" }
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", payeeName.trim())
            .appendQueryParameter("am", cleanAmount)
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", txNote)
            .build()

        // Try PhonePe first if installed
        val phonePeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.phonepe.app")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (phonePeIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(phonePeIntent)
            return true
        }

        // Fall back to any installed UPI app
        val genericIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (genericIntent.resolveActivity(context.packageManager) == null) {
            return false
        }
        return runCatching {
            val chooser = Intent.createChooser(genericIntent, "Pay via UPI").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun formatWhatsAppReceiptMessage(
        businessName: String,
        summary: MonthlyMemberSummary,
        amountPaid: Double,
        paymentDateIso: String
    ): String {
        val formattedDate = DateValue.parse(paymentDateIso)?.formatShortDate() ?: paymentDateIso
        return buildString {
            append("*Salary Receipt — $businessName*\n\n")
            append("Hello ${summary.member.fullName},\n")
            append("Here is your payout summary for *${summary.yearMonth.formatFull()}*:\n\n")
            append("• *Amount Paid:* ${InrFormatter.formatCurrency(amountPaid)}\n")
            append("• *Payment Date:* $formattedDate\n")
            append("• *Days Worked:* ${InrFormatter.formatDayCount(summary.effectiveDaysWorked)} / ${summary.daysInMonth} days\n")
            append("• *Overtime:* ${InrFormatter.formatDayCount(summary.overtimeDays)} days\n")
            append("• *Total Paid This Month:* ${InrFormatter.formatCurrency(summary.totalPaid)}\n")
            append("• *Remaining Balance:* ${InrFormatter.formatCurrency(summary.remainingBalance)}\n\n")
            append("Thank you for your hard work!\n— $businessName")
        }
    }

    fun launchWhatsAppReceipt(
        context: Context,
        phoneNumber: String,
        businessName: String,
        summary: MonthlyMemberSummary,
        amountPaid: Double,
        paymentDateIso: String
    ): Boolean {
        val digits = phoneNumber.filter { it.isDigit() }
        val normalizedPhone = when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("91") && digits.length == 12 -> digits
            else -> "91${digits.takeLast(10)}"
        }

        val receiptText = formatWhatsAppReceiptMessage(
            businessName = businessName,
            summary = summary,
            amountPaid = amountPaid,
            paymentDateIso = paymentDateIso
        )
        val encoded = URLEncoder.encode(receiptText, "UTF-8")
        val url = "https://wa.me/$normalizedPhone?text=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) == null) {
            return false
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareOrOpenExcel(context: Context, uri: Uri, fileName: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            val chooser = Intent.createChooser(shareIntent, "Share or Open $fileName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
