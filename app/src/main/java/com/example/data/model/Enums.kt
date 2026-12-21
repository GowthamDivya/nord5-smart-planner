package com.example.data.model

enum class ActivityCategory(val label: String, val colorHex: Long) {
    WORK("Work", 0xFF818CF8),
    LEARNING("Learning", 0xFF38BDF8),
    HEALTH("Health", 0xFF00E5B0),
    FAMILY("Family", 0xFFFB923C),
    ROUTINE("Routine", 0xFF60A5FA),
    PERSONAL("Personal", 0xFFC084FC),
    REST("Sleep & Rest", 0xFF94A3B8);

    companion object {
        fun fromName(value: String): ActivityCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ROUTINE
    }
}

enum class Priority(val label: String, val rank: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1);

    companion object {
        fun fromName(value: String): Priority =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class CompletionStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    MISSED("Missed"),
    SKIPPED("Skipped");

    companion object {
        fun fromName(value: String): CompletionStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class ThemeMode(val label: String) {
    DARK("AMOLED Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}
