package dev.jackson4rocks.appguard.data

/** How long an unlocked app stays usable before it locks again. */
enum class LockTiming(val storageValue: Int, val graceMs: Long, val label: String) {
    IMMEDIATE(0, 0L, "Immediately"),
    FIVE_SECONDS(-5, 5_000L, "5 Seconds"),
    THIRTY_SECONDS(-30, 30_000L, "30 Seconds"),
    ONE_MINUTE(1, 60_000L, "After 1 minute"),
    FIVE_MINUTES(5, 300_000L, "After 5 minutes"),
    FIFTEEN_MINUTES(15, 900_000L, "After 15 minutes"),
    THIRTY_MINUTES(30, 1_800_000L, "After 30 minutes"),
    SCREEN_OFF(Int.MAX_VALUE, Long.MAX_VALUE, "When screen turns off");

    companion object {
        fun fromStorageValue(value: Int) =
            entries.firstOrNull { it.storageValue == value } ?: IMMEDIATE
    }
}

enum class AccentColor(val label: String, val argb: Long) {
    MINT("Mint", 0xFF00D6A3),
    BLUE("Blue", 0xFF258BFF),
    PURPLE("Purple", 0xFF9B4DFF),
    PINK("Pink", 0xFFF2398B),
    ORANGE("Orange", 0xFFFF862E),
    YELLOW("Yellow", 0xFFFFC42E),
    CYAN("Cyan", 0xFF20C6E8);

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: MINT
    }
}

/** Per-application lock policy. */
data class AppLockPolicy(
    val packageName: String,
    val appLabel: String,
    val isProtected: Boolean = false,
    val lockTiming: LockTiming = LockTiming.IMMEDIATE,
    val biometricEnabled: Boolean = true,
    val lockOnScreenOff: Boolean = true
)

/** Per-package authenticated session. */
data class AuthSession(
    val packageName: String,
    val unlockedAt: Long,
    val graceMs: Long,
    val leftAppAt: Long = 0L
) {
    fun isValid(now: Long, screenOffAt: Long = 0L): Boolean {
        if (unlockedAt <= 0L || screenOffAt > unlockedAt) return false
        if (leftAppAt <= unlockedAt) return true
        return graceMs == Long.MAX_VALUE || now - leftAppAt < graceMs
    }
}

/** A focus schedule that locks selected apps during a time window. */
data class Schedule(
    val id: String,
    val name: String,
    val packageNames: Set<String> = emptySet(),
    val weekdays: Set<Int> = emptySet(),
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 17,
    val endMinute: Int = 0,
    val enabled: Boolean = true
) {
    fun isActive(now: java.util.Calendar): Boolean {
        if (!enabled) return false
        val today = now.get(java.util.Calendar.DAY_OF_WEEK)
        val nowMin = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
        val startMin = startHour * 60 + startMinute
        val endMin = endHour * 60 + endMinute
        val todayActive = weekdays.contains(today)
        val yesterday = (today - 2 + 7) % 7 + 1
        val yesterdayActive = weekdays.contains(yesterday)
        return if (endMin > startMin) {
            todayActive && nowMin >= startMin && nowMin < endMin
        } else {
            (todayActive && nowMin >= startMin) || (yesterdayActive && nowMin < endMin)
        }
    }
}

/** Record of a failed authentication attempt. */
data class AuthHistoryEntry(
    val packageName: String,
    val timestamp: Long,
    val method: String,
    val success: Boolean
)
