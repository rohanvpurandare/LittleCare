package com.littlecare.babytracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.littlecare.babytracker.data.VaccineRecord
import com.littlecare.babytracker.domain.IndianVaccineSchedule
import com.littlecare.babytracker.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaccineScreen(
    vaccines: List<VaccineRecord>,
    babyBirthEpochDay: Long? = null,
    onOpenExport: () -> Unit = {},
    onToggleVaccine: (code: String, isGiven: Boolean, givenEpochDay: Long?) -> Unit
) {
    var selectedVaccineForDialog by remember { mutableStateOf<VaccineRecord?>(null) }
    var showCustomDatePicker by remember { mutableStateOf(false) }

    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    val formatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    val displayVaccines = remember(vaccines) {
        vaccines.ifEmpty { IndianVaccineSchedule.buildScheduleForBirthDate(LocalDate.now()) }
    }

    val (dueOrGiven, overdue) = remember(displayVaccines, babyBirthEpochDay, todayEpochDay) {
        displayVaccines.partition { record ->
            val dueEpochDay = babyBirthEpochDay?.let { it + record.dueOffsetDays.toLong() }
            val isOverdue = !record.isCompleted && dueEpochDay != null && dueEpochDay < todayEpochDay
            !isOverdue
        }
    }

    Scaffold(
        containerColor = OLEDBackground,
        topBar = {
            TopAppBar(
                title = { Text("Vaccination Schedule", color = Color.White, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenExport) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Export Vaccination Report",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OLEDBackground)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (overdue.isNotEmpty()) {
                item {
                    Text(
                        "Overdue",
                        color = AccentOverdue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                items(overdue, key = { it.code }) { vaccine ->
                    val dueEpochDay = babyBirthEpochDay?.let { it + vaccine.dueOffsetDays.toLong() }

                    VaccineCard(
                        name = vaccine.name,
                        ageGroupLabel = vaccine.ageGroupLabel,
                        description = vaccine.protectionAgainst,
                        isGiven = vaccine.isCompleted,
                        isOverdue = true,
                        dueEpochDay = dueEpochDay,
                        givenEpochDay = vaccine.completedEpochDay,
                        formatter = formatter,
                        onClick = { selectedVaccineForDialog = vaccine }
                    )
                }
            }

            item {
                Text(
                    if (overdue.isNotEmpty()) "Upcoming & Completed" else "All Vaccines",
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                )
            }

            items(dueOrGiven, key = { it.code }) { vaccine ->
                val dueEpochDay = babyBirthEpochDay?.let { it + vaccine.dueOffsetDays.toLong() }

                VaccineCard(
                    name = vaccine.name,
                    ageGroupLabel = vaccine.ageGroupLabel,
                    description = vaccine.protectionAgainst,
                    isGiven = vaccine.isCompleted,
                    isOverdue = false,
                    dueEpochDay = dueEpochDay,
                    givenEpochDay = vaccine.completedEpochDay,
                    formatter = formatter,
                    onClick = { selectedVaccineForDialog = vaccine }
                )
            }
        }
    }

    selectedVaccineForDialog?.let { vaccine ->
        AlertDialog(
            onDismissRequest = { selectedVaccineForDialog = null },
            containerColor = OLEDSurface,
            title = { Text(vaccine.name, color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(vaccine.protectionAgainst, color = TextSecondary, fontSize = 15.sp)

                    if (!vaccine.isCompleted) {
                        Button(
                            onClick = {
                                onToggleVaccine(vaccine.code, true, LocalDate.now().toEpochDay())
                                selectedVaccineForDialog = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentPee,
                                contentColor = OLEDBlack
                            )
                        ) {
                            Text("Mark Given Today", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        Button(
                            onClick = { showCustomDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentVaccine.copy(alpha = 0.2f),
                                contentColor = AccentVaccine
                            )
                        ) {
                            Text("Pick Administered Date", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                onToggleVaccine(vaccine.code, false, null)
                                selectedVaccineForDialog = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentOverdue.copy(alpha = 0.2f),
                                contentColor = AccentOverdue
                            )
                        ) {
                            Text("Unmark as Not Given", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedVaccineForDialog = null }) {
                    Text("Close", color = TextSecondary, fontSize = 16.sp)
                }
            }
        )
    }

    if (showCustomDatePicker && selectedVaccineForDialog != null) {
        val vaccine = selectedVaccineForDialog!!
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showCustomDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val chosenDay = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.of("UTC"))
                            .toLocalDate()
                            .toEpochDay()
                        onToggleVaccine(vaccine.code, true, chosenDay)
                    }
                    showCustomDatePicker = false
                    selectedVaccineForDialog = null
                }) {
                    Text("Save Date", color = AccentPee, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun VaccineCard(
    name: String,
    ageGroupLabel: String,
    description: String,
    isGiven: Boolean,
    isOverdue: Boolean,
    dueEpochDay: Long?,
    givenEpochDay: Long?,
    formatter: DateTimeFormatter,
    onClick: () -> Unit
) {
    val dueStr = dueEpochDay?.let { "Due: ${LocalDate.ofEpochDay(it).format(formatter)}" } ?: "Schedule: $ageGroupLabel"
    val givenStr = givenEpochDay?.let { LocalDate.ofEpochDay(it).format(formatter) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = OLEDSurface,
        border = BorderStroke(
            1.dp,
            if (isGiven) AccentPee.copy(alpha = 0.3f)
            else if (isOverdue) AccentOverdue.copy(alpha = 0.4f)
            else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isGiven) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (isGiven) AccentPee else if (isOverdue) AccentOverdue else TextSecondary,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = description,
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (isGiven && givenStr != null) {
                    StatusBadge(text = "Given on $givenStr", color = AccentPee)
                } else if (isOverdue) {
                    StatusBadge(text = "Overdue • $dueStr", color = AccentOverdue)
                } else {
                    StatusBadge(text = dueStr, color = AccentVaccine)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
