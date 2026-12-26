package com.example.ui.components

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

object ArabicFormatting {
    fun membersCount(count: Int): String = when {
        count == 0 -> "لا يوجد أفراد"
        count == 1 -> "فرد واحد"
        count == 2 -> "فردان"
        count in 3..10 -> "$count أفراد"
        else -> "$count فرداً"
    }

    fun generationsCount(count: Int): String = when {
        count == 0 -> "٠ أجيال"
        count == 1 -> "جيل واحد"
        count == 2 -> "جيلان"
        count in 3..10 -> "$count أجيال"
        else -> "$count جيلاً"
    }

    fun treesCount(count: Int): String = when {
        count == 0 -> "لا توجد أشجار بعد"
        count == 1 -> "شجرة واحدة"
        count == 2 -> "شجرتان"
        count in 3..10 -> "$count أشجار"
        else -> "$count شجرة"
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        if (timestamp == null) return "الآن"
        val diffMillis = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
        val minutes = diffMillis / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2 -> "منذ لحظات"
            minutes < 60 -> "منذ $minutes دقيقة"
            hours < 2 -> "منذ ساعة"
            hours < 24 -> "منذ $hours ساعات"
            days == 1L -> "أمس"
            days == 2L -> "قبل يومين"
            days in 3..10 -> "قبل $days أيام"
            else -> SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("ar")).format(timestamp.toDate())
        }
    }

    fun formatDateTime(timestamp: Timestamp?): String {
        if (timestamp == null) return "غير محدد"
        return SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale.getDefault()).format(timestamp.toDate())
    }
}
