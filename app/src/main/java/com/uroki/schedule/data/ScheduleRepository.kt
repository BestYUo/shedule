package com.uroki.schedule.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ScheduleRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _schedule = MutableStateFlow(loadSchedule())
    val schedule: StateFlow<Map<SchoolDay, List<Lesson>>> = _schedule.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun getLessonsForDay(day: SchoolDay): List<Lesson> {
        return loadSchedule()[day].orEmpty()
    }

    fun addLesson(day: SchoolDay, subject: String, time: String = "", room: String = "") {
        val trimmed = subject.trim()
        if (trimmed.isEmpty()) return
        updateDay(day) { list ->
            list + Lesson(
                subject = trimmed,
                time = time.trim(),
                room = room.trim()
            )
        }
    }

    fun updateLesson(day: SchoolDay, lessonId: String, subject: String, time: String = "", room: String = "") {
        val trimmed = subject.trim()
        if (trimmed.isEmpty()) return
        updateDay(day) { list ->
            list.map { lesson ->
                if (lesson.id == lessonId) {
                    lesson.copy(
                        subject = trimmed,
                        time = time.trim(),
                        room = room.trim()
                    )
                } else {
                    lesson
                }
            }
        }
    }

    fun deleteLesson(day: SchoolDay, lessonId: String) {
        updateDay(day) { list ->
            list.filterNot { it.id == lessonId }
        }
    }

    fun moveLesson(day: SchoolDay, lessonId: String, moveUp: Boolean) {
        updateDay(day) { list ->
            val index = list.indexOfFirst { it.id == lessonId }
            if (index == -1) return@updateDay list
            val targetIndex = if (moveUp) index - 1 else index + 1
            if (targetIndex !in list.indices) return@updateDay list
            list.toMutableList().apply {
                val item = removeAt(index)
                add(targetIndex, item)
            }
        }
    }

    fun restoreLesson(day: SchoolDay, lesson: Lesson, index: Int) {
        updateDay(day) { list ->
            val safeIndex = index.coerceIn(0, list.size)
            list.toMutableList().apply { add(safeIndex, lesson) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
        _themeMode.value = mode
    }

    private fun updateDay(day: SchoolDay, transform: (List<Lesson>) -> List<Lesson>) {
        val current = _schedule.value.toMutableMap()
        current[day] = transform(current[day].orEmpty())
        saveSchedule(current)
        _schedule.value = current
    }

    private fun loadThemeMode(): ThemeMode {
        return ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key))
    }

    private fun loadSchedule(): Map<SchoolDay, List<Lesson>> {
        val raw = prefs.getString(KEY_SCHEDULE_JSON, null)
        if (raw.isNullOrBlank()) {
            return SchoolDay.entries.associateWith { emptyList() }
        }
        return try {
            val root = JSONObject(raw)
            SchoolDay.entries.associateWith { day ->
                val arr = root.optJSONArray(day.name) ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val subject = obj.optString("subject", "").trim()
                        if (subject.isNotEmpty()) {
                            add(
                                Lesson(
                                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    subject = subject,
                                    time = obj.optString("time", ""),
                                    room = obj.optString("room", "")
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            SchoolDay.entries.associateWith { emptyList() }
        }
    }

    private fun saveSchedule(map: Map<SchoolDay, List<Lesson>>) {
        val root = JSONObject()
        SchoolDay.entries.forEach { day ->
            val arr = JSONArray()
            map[day].orEmpty().forEach { lesson ->
                arr.put(
                    JSONObject().apply {
                        put("id", lesson.id)
                        put("subject", lesson.subject)
                        put("time", lesson.time)
                        put("room", lesson.room)
                    }
                )
            }
            root.put(day.name, arr)
        }
        prefs.edit().putString(KEY_SCHEDULE_JSON, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "uroki_schedule_prefs"
        private const val KEY_SCHEDULE_JSON = "schedule_json_v1"
        private const val KEY_THEME_MODE = "theme_mode_v1"
    }
}

fun formatLessonsCount(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word = when {
        mod100 in 11..14 -> "уроков"
        mod10 == 1 -> "урок"
        mod10 in 2..4 -> "урока"
        else -> "уроков"
    }
    return "$count $word"
}
