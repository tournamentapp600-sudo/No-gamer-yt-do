package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MatchTimeUtils {
  const val NOTIF_TTL_MS = 8L * 60L * 60L * 1000L
  const val GRACE_PERIOD_MS = 10L * 60L * 1000L
  const val AUTO_CANCEL_INTERVAL_MS = 30L * 1000L

  fun formatTime12Hour(timeStr: String?): String {
    val raw = timeStr?.trim().orEmpty()
    if (raw.isEmpty() || raw.equals("TBA", ignoreCase = true)) return "TBA"
    if (raw.contains("am", ignoreCase = true) || raw.contains("pm", ignoreCase = true)) {
      return raw.uppercase(Locale.US)
    }
    val parts = raw.split(":")
    if (parts.size < 2) return raw
    val hours24 = parts[0].toIntOrNull() ?: return raw
    val minutes = parts[1].padStart(2, '0').take(2)
    val ampm = if (hours24 >= 12) "PM" else "AM"
    val hours12 = (hours24 % 12).let { if (it == 0) 12 else it }
    return String.format(Locale.US, "%02d:%s %s", hours12, minutes, ampm)
  }

  fun getMatchStartTimestamp(match: ArenaMatch): Long? {
    val dateStr = match.matchDate.trim()
    val timeStr = match.matchTime.trim()
    if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(dateStr)) return null
    if (!Regex("""^\d{2}:\d{2}.*""").matches(timeStr)) return null
    val normalizedTime = if (timeStr.length == 5) "$timeStr:00" else timeStr.take(8)
    return try {
      val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
      sdf.isLenient = false
      sdf.parse("${dateStr}T$normalizedTime")?.time
    } catch (_: Exception) {
      null
    }
  }

  data class SortInfo(val priority: Int, val time: Long)

  fun getMatchSortInfo(match: ArenaMatch, nowMs: Long = System.currentTimeMillis()): SortInfo {
    val startTs = getMatchStartTimestamp(match)
    return when {
      match.status == "cancelled" -> SortInfo(99, startTs ?: 0L)
      match.status == "completed" -> SortInfo(4, startTs ?: 0L)
      match.status == "live" -> SortInfo(2, startTs ?: 0L)
      startTs == null -> SortInfo(1, Long.MAX_VALUE)
      startTs > nowMs -> SortInfo(1, startTs)
      else -> SortInfo(3, startTs)
    }
  }

  fun isInGracePeriod(match: ArenaMatch, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (match.status != "upcoming") return false
    val startTs = getMatchStartTimestamp(match) ?: return false
    return startTs <= nowMs && nowMs < startTs + GRACE_PERIOD_MS
  }

  fun formatTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
  }
}
