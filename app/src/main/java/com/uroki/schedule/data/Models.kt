package com.uroki.schedule.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

enum class SchoolDay(
    val index: Int,
    val shortName: String,
    val fullName: String,
    val javaDayOfWeek: DayOfWeek
) {
    MONDAY(0, "Пн", "Понедельник", DayOfWeek.MONDAY),
    TUESDAY(1, "Вт", "Вторник", DayOfWeek.TUESDAY),
    WEDNESDAY(2, "Ср", "Среда", DayOfWeek.WEDNESDAY),
    THURSDAY(3, "Чт", "Четверг", DayOfWeek.THURSDAY),
    FRIDAY(4, "Пт", "Пятница", DayOfWeek.FRIDAY);

    companion object {
        fun fromIndex(index: Int): SchoolDay = entries.getOrElse(index) { MONDAY }

        fun todayOrNull(date: LocalDate = LocalDate.now()): SchoolDay? =
            entries.firstOrNull { it.javaDayOfWeek == date.dayOfWeek }

        fun activeOrNext(date: LocalDate = LocalDate.now()): SchoolDay =
            todayOrNull(date) ?: MONDAY
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Как в системе"),
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная");

    fun next(): ThemeMode = when (this) {
        SYSTEM -> DARK
        DARK -> LIGHT
        LIGHT -> SYSTEM
    }

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class Lesson(
    val id: String = UUID.randomUUID().toString(),
    val subject: String,
    val time: String = "",
    val room: String = ""
)

val QuickSubjectPresets = listOf(
    "Алгебра",
    "Геометрия",
    "Информатика",
    "Физика",
    "Русский язык",
    "Литература",
    "Английский язык",
    "История",
    "Обществознание",
    "Биология",
    "Химия",
    "География",
    "Физкультура"
)
