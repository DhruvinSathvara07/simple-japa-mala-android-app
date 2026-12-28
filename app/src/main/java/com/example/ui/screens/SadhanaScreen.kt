package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChantSessionEntity
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SacredKumkum
import com.example.ui.theme.SageComplete
import com.example.ui.theme.SageSoft
import com.example.ui.theme.SandalwoodMid
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmUmber
import com.example.ui.viewmodel.DailyChartPoint
import com.example.ui.viewmodel.SadhanaUiState
import com.example.util.DateUtils

@Composable
fun SadhanaScreen(
    state: SadhanaUiState,
    onUpdateDailySankalpa: (Int) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onBeginChanting: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGoalDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ChantSessionEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.sadhana_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = EspressoInk,
                )
            }

            // Hero Streak Summary Banner with subtle lotus sunrise illustration
            item {
                SadhanaHeroCard(state = state)
            }

            // Daily Sankalpa Goal Progress Card
            item {
                DailySankalpaCard(
                    todayMalas = state.todayMalas,
                    goalMalas = state.dailySankalpaMalas,
                    onEditClick = { showGoalDialog = true },
                )
            }

            // 7-Day Activity Bar Chart
            item {
                WeeklyActivityChartCard(points = state.sevenDayChart)
            }

            // History Section Header
            item {
                Text(
                    text = stringResource(R.string.sadhana_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = EspressoInk,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (!state.hasSessions) {
                item {
                    EmptySadhanaState(onBeginChanting = onBeginChanting)
                }
            } else {
                state.groupedSessions.forEach { group ->
                    item(key = "header_${group.dateKey}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = group.headerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmUmber,
                            )
                            Text(
                                text = "${group.totalMalas} ${if (group.totalMalas == 1) "mala" else "malas"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AntiqueBrass,
                            )
                        }
                    }
                    items(
                        items = group.sessions,
                        key = { it.id },
                    ) { session ->
                        SessionLogCard(
                            session = session,
                            onDeleteClick = { deleteCandidate = session },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showGoalDialog) {
        var draftGoal by remember(state.dailySankalpaMalas) { mutableIntStateOf(state.dailySankalpaMalas) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(stringResource(R.string.sadhana_goal_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Choose how many malas you aim to complete each day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmUmber,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (draftGoal > 1) draftGoal-- },
                            modifier = Modifier.testTag("goal_dialog_dec"),
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease goal")
                        }
                        Text(
                            text = "$draftGoal",
                            style = MaterialTheme.typography.displayMedium,
                            color = TempleSaffron,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        IconButton(
                            onClick = { if (draftGoal < 108) draftGoal++ },
                            modifier = Modifier.testTag("goal_dialog_inc"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase goal")
                        }
                    }
                    Text(
                        text = "${draftGoal * 108} chants at 108 beads/mala",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmUmber,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDailySankalpa(draftGoal)
                        showGoalDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TempleSaffron),
                    modifier = Modifier.testTag("goal_dialog_save"),
                ) {
                    Text(stringResource(R.string.chant_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) {
                    Text(stringResource(R.string.chant_cancel))
                }
            },
        )
    }

    deleteCandidate?.let { session ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(R.string.sadhana_delete_session_title)) },
            text = { Text(stringResource(R.string.sadhana_delete_session_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteCandidate = null
                        onDeleteSession(session.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_session"),
                ) {
                    Text(stringResource(R.string.mantras_delete), color = SacredKumkum)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(R.string.chant_cancel))
                }
            },
        )
    }
}

@Composable
private fun SadhanaHeroCard(state: SadhanaUiState) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sadhana_hero)
    } else {
        null
    }

    val scrimBrush = remember {
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to IvoryCanvas.copy(alpha = 0.94f),
                0.56f to IvoryCanvas.copy(alpha = 0.78f),
                1.0f to IvoryCanvas.copy(alpha = 0.06f),
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCanvas,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_sadhana_hero,
                contentDescription = "Sacred lotus sunrise",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft left-to-right scrim ensuring crisp ink legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimBrush),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = TempleSaffron,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sadhana_hero_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TempleSaffron,
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${state.currentStreak}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                        color = EspressoInk,
                        modifier = Modifier.testTag("sadhana_streak_count"),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = stringResource(R.string.sadhana_streak_days),
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoInk,
                        )
                        Text(
                            text = "${stringResource(R.string.sadhana_best_streak)}: ${state.longestStreak}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmUmber,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    HeroStatMini(
                        label = stringResource(R.string.sadhana_total_malas),
                        value = "${state.totalMalas}",
                    )
                    HeroStatMini(
                        label = stringResource(R.string.sadhana_total_chants),
                        value = "${state.totalChants}",
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatMini(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = EspressoInk,
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = WarmUmber,
        )
    }
}

@Composable
private fun DailySankalpaCard(
    todayMalas: Int,
    goalMalas: Int,
    onEditClick: () -> Unit,
) {
    val safeGoal = goalMalas.coerceAtLeast(1)
    val fraction = (todayMalas.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val goalReached = todayMalas >= safeGoal

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (goalReached) SageSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (goalReached) SageComplete.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (goalReached) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SageComplete,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = stringResource(R.string.sadhana_goal_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = EspressoInk,
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_sankalpa_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.sadhana_goal_edit),
                        tint = TempleSaffron,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "$todayMalas / $safeGoal malas",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (goalReached) SageComplete else TempleSaffron,
                )
                if (goalReached) {
                    Text(
                        text = stringResource(R.string.sadhana_goal_done),
                        style = MaterialTheme.typography.labelMedium,
                        color = SageComplete,
                    )
                } else {
                    val left = safeGoal - todayMalas
                    Text(
                        text = "$left remaining today",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmUmber,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction },
                color = if (goalReached) SageComplete else TempleSaffron,
                trackColor = if (goalReached) Color.White.copy(alpha = 0.7f) else SandalwoodMid,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
    }
}

@Composable
private fun WeeklyActivityChartCard(points: List<DailyChartPoint>) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.sadhana_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = EspressoInk,
                    )
                    Text(
                        text = stringResource(R.string.sadhana_chart_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmUmber,
                    )
                }
                val weekSum = points.sumOf { it.malas }
                Surface(shape = RoundedCornerShape(10.dp), color = WarmApricot) {
                    Text(
                        text = "$weekSum malas",
                        style = MaterialTheme.typography.labelMedium,
                        color = TempleSaffron,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            val maxValue = (points.maxOfOrNull { it.malas } ?: 0).coerceAtLeast(3)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
                val chartHeight = size.height - 6.dp.toPx()

                // Baseline hairline
                drawLine(
                    color = SandalwoodMid,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 1.dp.toPx(),
                )

                points.forEachIndexed { index, pt ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val ratio = pt.malas.toFloat() / maxValue.toFloat()
                    val barHeight = if (pt.malas > 0) {
                        (ratio * (chartHeight - 10.dp.toPx())).coerceAtLeast(10.dp.toPx())
                    } else {
                        5.dp.toPx()
                    }
                    val color = when {
                        pt.malas == 0 -> SandalwoodMid.copy(alpha = 0.7f)
                        pt.isToday -> TempleSaffron
                        else -> AntiqueBrass.copy(alpha = 0.85f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(centerX - barWidth / 2f, chartHeight - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (pt.malas > 0) "${pt.malas}" else "·",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (pt.isToday) TempleSaffron else WarmUmber,
                        )
                        Text(
                            text = pt.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (pt.isToday) EspressoInk else WarmUmber,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionLogCard(
    session: ChantSessionEntity,
    onDeleteClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_card_${session.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(WarmApricot),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${session.beadsCompleted}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TempleSaffron,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.mantraTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = EspressoInk,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.formatTime(session.completedAtMillis)} · ${DateUtils.formatDuration(session.durationSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmUmber,
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_session_${session.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.sadhana_delete_session),
                    tint = WarmUmber,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptySadhanaState(onBeginChanting: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_sadhana)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = R.drawable.img_empty_sadhana,
                contentDescription = "Coiled Rudraksha mala and brass diya",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.sadhana_empty_title),
                style = MaterialTheme.typography.headlineMedium,
                color = EspressoInk,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.sadhana_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = WarmUmber,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onBeginChanting,
                colors = ButtonDefaults.buttonColors(containerColor = TempleSaffron),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("empty_sadhana_cta"),
            ) {
                Text(stringResource(R.string.sadhana_empty_cta))
            }
        }
    }
}
