package com.uroki.schedule.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uroki.schedule.data.Lesson
import com.uroki.schedule.data.QuickSubjectPresets
import com.uroki.schedule.data.ScheduleRepository
import com.uroki.schedule.data.SchoolDay
import com.uroki.schedule.data.ThemeMode
import com.uroki.schedule.data.formatLessonsCount
import com.uroki.schedule.widget.ScheduleWidget
import com.uroki.schedule.widget.ScheduleWidgetReceiver
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface EditorState {
    data object Hidden : EditorState
    data class Adding(val day: SchoolDay) : EditorState
    data class Editing(val day: SchoolDay, val lesson: Lesson, val index: Int, val totalCount: Int) : EditorState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    repository: ScheduleRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val schedule by repository.schedule.collectAsState()
    val themeMode by repository.themeMode.collectAsState()

    val today = remember { LocalDate.now() }
    val todaySchoolDay = remember(today) { SchoolDay.todayOrNull(today) }
    val initialDay = remember(today) { SchoolDay.activeOrNext(today) }
    val formattedToday = remember(today) {
        today.format(DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru")))
    }

    val pagerState = rememberPagerState(
        initialPage = initialDay.index,
        pageCount = { SchoolDay.entries.size }
    )
    val selectedDay = SchoolDay.fromIndex(pagerState.currentPage)
    val selectedDayLessons = schedule[selectedDay].orEmpty()

    var editorState by remember { mutableStateOf<EditorState>(EditorState.Hidden) }

    fun syncWidget() {
        scope.launch {
            ScheduleWidget.refreshAll(context)
        }
    }

    fun requestPinWidget() {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, ScheduleWidgetReceiver::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = "Добавь виджет «Уроки» 4×2 через меню виджетов на рабочем столе",
                    duration = SnackbarDuration.Long
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editorState = EditorState.Adding(selectedDay) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(20.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Урок") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDay.fullName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val subtitle = when {
                            todaySchoolDay == selectedDay -> "Сегодня, $formattedToday"
                            todaySchoolDay == null && selectedDay == SchoolDay.MONDAY -> "Выходной • впереди Пн"
                            else -> "Пятидневка"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = formatLessonsCount(selectedDayLessons.size),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = todaySchoolDay != null && selectedDay != todaySchoolDay,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    IconButton(
                        onClick = {
                            todaySchoolDay?.let { target ->
                                scope.launch { pagerState.animateScrollToPage(target.index) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = "К сегодняшнему дню",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val next = themeMode.next()
                        repository.setThemeMode(next)
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("Тема: ${next.label}")
                        }
                    }
                ) {
                    Icon(
                        imageVector = when (themeMode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        },
                        contentDescription = "Сменить тему",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(onClick = { requestPinWidget() }) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = "Добавить виджет 4×2"
                    )
                }
            }

            DaySelectorRow(
                selectedDay = selectedDay,
                todaySchoolDay = todaySchoolDay,
                schedule = schedule,
                onSelectDay = { day ->
                    scope.launch { pagerState.animateScrollToPage(day.index) }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val day = SchoolDay.fromIndex(page)
                val lessons = schedule[day].orEmpty()

                if (lessons.isEmpty()) {
                    EmptyDayState(
                        day = day,
                        onAddClick = { editorState = EditorState.Adding(day) }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            items = lessons,
                            key = { _, lesson -> lesson.id }
                        ) { index, lesson ->
                            LessonCard(
                                number = index + 1,
                                lesson = lesson,
                                onClick = {
                                    editorState = EditorState.Editing(
                                        day = day,
                                        lesson = lesson,
                                        index = index,
                                        totalCount = lessons.size
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    when (val state = editorState) {
        EditorState.Hidden -> Unit
        is EditorState.Adding -> {
            LessonEditorSheet(
                title = "Новый урок • ${state.day.shortName}",
                initialSubject = "",
                initialTime = "",
                initialRoom = "",
                canMoveUp = false,
                canMoveDown = false,
                showDelete = false,
                onDismiss = { editorState = EditorState.Hidden },
                onSave = { subject, time, room ->
                    repository.addLesson(state.day, subject, time, room)
                    syncWidget()
                    editorState = EditorState.Hidden
                },
                onMoveUp = {},
                onMoveDown = {},
                onDelete = {}
            )
        }
        is EditorState.Editing -> {
            LessonEditorSheet(
                title = "Урок №${state.index + 1} • ${state.day.shortName}",
                initialSubject = state.lesson.subject,
                initialTime = state.lesson.time,
                initialRoom = state.lesson.room,
                canMoveUp = state.index > 0,
                canMoveDown = state.index < state.totalCount - 1,
                showDelete = true,
                onDismiss = { editorState = EditorState.Hidden },
                onSave = { subject, time, room ->
                    repository.updateLesson(state.day, state.lesson.id, subject, time, room)
                    syncWidget()
                    editorState = EditorState.Hidden
                },
                onMoveUp = {
                    if (state.index > 0) {
                        repository.moveLesson(state.day, state.lesson.id, moveUp = true)
                        syncWidget()
                        editorState = state.copy(index = state.index - 1)
                    }
                },
                onMoveDown = {
                    if (state.index < state.totalCount - 1) {
                        repository.moveLesson(state.day, state.lesson.id, moveUp = false)
                        syncWidget()
                        editorState = state.copy(index = state.index + 1)
                    }
                },
                onDelete = {
                    val deletedLesson = state.lesson
                    val deletedIndex = state.index
                    val targetDay = state.day
                    repository.deleteLesson(targetDay, deletedLesson.id)
                    syncWidget()
                    editorState = EditorState.Hidden
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Удалён урок «${deletedLesson.subject}»",
                            actionLabel = "Отменить",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            repository.restoreLesson(targetDay, deletedLesson, deletedIndex)
                            syncWidget()
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun DaySelectorRow(
    selectedDay: SchoolDay,
    todaySchoolDay: SchoolDay?,
    schedule: Map<SchoolDay, List<Lesson>>,
    onSelectDay: (SchoolDay) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SchoolDay.entries.forEach { day ->
                val isSelected = day == selectedDay
                val isToday = day == todaySchoolDay
                val count = schedule[day].orEmpty().size

                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    label = "dayBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "dayText"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(containerColor)
                        .clickable { onSelectDay(day) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.shortName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isToday -> MaterialTheme.colorScheme.primary
                                    count > 0 -> textColor.copy(alpha = 0.35f)
                                    else -> textColor.copy(alpha = 0.0f)
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonCard(
    number: Int,
    lesson: Lesson,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.subject,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val hasMeta = lesson.time.isNotBlank() || lesson.room.isNotBlank()
                if (hasMeta) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (lesson.time.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = lesson.time,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (lesson.room.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MeetingRoom,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "каб. ${lesson.room}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDayState(
    day: SchoolDay,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Расписание пустое",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Добавь уроки на ${day.fullName.lowercase()}, и они сразу появятся на виджете 4×2",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAddClick,
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Добавить первый урок")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonEditorSheet(
    title: String,
    initialSubject: String,
    initialTime: String,
    initialRoom: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    showDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (subject: String, time: String, room: String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var time by remember(initialTime) { mutableStateOf(initialTime) }
    var room by remember(initialRoom) { mutableStateOf(initialRoom) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (showDelete) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Выше"
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Ниже"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Название предмета") },
                placeholder = { Text("Например, Информатика") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (subject.isNotBlank()) onSave(subject, time, room)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QuickSubjectPresets) { preset ->
                    FilterChip(
                        selected = subject.equals(preset, ignoreCase = true),
                        onClick = { subject = preset },
                        label = { Text(preset) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Время (опц.)") },
                    placeholder = { Text("08:30") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Кабинет (опц.)") },
                    placeholder = { Text("204") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showDelete) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Удалить")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = { onSave(subject, time, room) },
                    enabled = subject.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Сохранить")
                }
            }
        }
    }
}
