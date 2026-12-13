package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalAppStrings
import com.example.model.ClubPermission
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury
import com.example.util.ExportHelper
import com.example.viewmodel.ArtClubViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AttendanceManagementScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current

    val members by viewModel.members.collectAsStateWithLifecycle()
    val records by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val actor = viewModel.actorOrDefault()
    val canRecord = actor.clubRole().isStaff() ||
        viewModel.hasPerm(ClubPermission.ADD_MEMBERS) ||
        viewModel.hasPerm(ClubPermission.EDIT_MEMBERS)
    val canExport = viewModel.hasPerm(ClubPermission.EXPORT_REPORTS) || actor.clubRole().isStaff()

    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedDate by remember { mutableStateOf(todayDate) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var tabIdx by remember { mutableIntStateOf(0) }

    val activeMembers = remember(members, searchQuery) {
        val q = searchQuery.trim()
        members.filter { !it.archived }.filter { m ->
            q.isBlank() ||
                m.fullName.contains(q, true) ||
                m.membershipNumber.contains(q, true) ||
                m.departmentName.contains(q, true)
        }
    }

    val dayRecordsMap = remember(records, selectedDate) {
        records.filter { it.attendanceDate == selectedDate.trim() }.associateBy { it.memberId }
    }

    val filteredHistory = remember(records, searchQuery, statusFilter, selectedDate) {
        val q = searchQuery.trim()
        records.filter { r ->
            val matchQuery = q.isBlank() ||
                r.memberName.contains(q, true) ||
                r.membershipNumber.contains(q, true) ||
                r.attendanceDate.contains(q, true)
            val matchStatus = statusFilter == "ALL" || r.status == statusFilter
            matchQuery && matchStatus
        }
    }

    val presentCount = remember(records, selectedDate) {
        records.count { it.attendanceDate == selectedDate.trim() && it.status == "PRESENT" }
    }
    val absentCount = remember(records, selectedDate) {
        records.count { it.attendanceDate == selectedDate.trim() && it.status == "ABSENT" }
    }
    val dayTotal = remember(records, selectedDate) {
        records.count { it.attendanceDate == selectedDate.trim() }
    }
    val attendanceRatePct = if (dayTotal > 0) (presentCount * 100) / dayTotal else 0

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.attendanceManagement,
                canNavigateBack = true,
                onBack = onBack,
                actions = {
                    if (canExport && filteredHistory.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                ExportHelper.exportAttendanceCsvExcel(context, filteredHistory)
                                    .onSuccess { ExportHelper.shareFile(context, it, "text/csv", strings.exportExcel) }
                            },
                            modifier = Modifier.testTag("export_attendance_excel")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = strings.exportExcel, tint = lux.goldAccent)
                        }
                        IconButton(
                            onClick = {
                                val rows = filteredHistory.map {
                                    listOf(it.attendanceDate, it.attendanceTime, it.membershipNumber, it.memberName, it.status)
                                }
                                ExportHelper.exportReportPdf(
                                    context,
                                    strings.attendanceReport,
                                    "$selectedDate • $presentCount / $dayTotal ($attendanceRatePct%)",
                                    rows
                                ).onSuccess { ExportHelper.shareFile(context, it, "application/pdf", strings.exportPdf) }
                            },
                            modifier = Modifier.testTag("export_attendance_pdf")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = strings.exportPdf, tint = lux.headlineGold)
                        }
                        IconButton(
                            onClick = {
                                val rows = filteredHistory.map {
                                    listOf(it.attendanceDate, it.attendanceTime, it.membershipNumber, it.memberName, it.status)
                                }
                                ExportHelper.exportReportPdf(
                                    context,
                                    strings.attendanceReport,
                                    "ART CLUB Attendance Summary",
                                    rows
                                ).onSuccess { ExportHelper.printPdfFile(context, it, "ART_CLUB_Attendance") }
                            },
                            modifier = Modifier.testTag("print_attendance_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = strings.printCard, tint = lux.goldAccent)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = tabIdx,
                containerColor = lux.surface,
                contentColor = lux.goldAccent
            ) {
                Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(strings.dailyCheckIn) })
                Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(strings.attendanceHistory) })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiStatTile(
                            title = strings.present,
                            value = presentCount.toString(),
                            icon = Icons.Default.CheckCircle,
                            accent = StatusEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        KpiStatTile(
                            title = strings.absent,
                            value = absentCount.toString(),
                            icon = Icons.Default.Cancel,
                            accent = StatusCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiStatTile(
                            title = strings.attendanceRate,
                            value = "$attendanceRatePct%",
                            icon = Icons.Default.Percent,
                            accent = lux.goldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiStatTile(
                            title = strings.totalRecords,
                            value = records.size.toString(),
                            icon = Icons.Default.FactCheck,
                            accent = lux.headlineGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = selectedDate,
                        onValueChange = { selectedDate = it },
                        label = { Text(strings.dateLabel) },
                        leadingIcon = { Icon(Icons.Default.EventAvailable, contentDescription = null, tint = lux.goldAccent) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_date_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(strings.searchMembersHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = lux.goldAccent) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_search_input")
                    )
                }

                if (tabIdx == 0) {
                    if (activeMembers.isEmpty()) {
                        item { EmptyStateCard(icon = Icons.Default.FactCheck, message = strings.noData) }
                    } else {
                        items(activeMembers, key = { it.id }) { member ->
                            val currentRec = dayRecordsMap[member.id]
                            LuxuryCard(highlightGold = currentRec?.status == "PRESENT") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MemberAvatar(photoUrl = member.photoUrl, size = 46.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.fullName, style = MaterialTheme.typography.titleSmall, color = lux.textPrimary)
                                        Text(
                                            "${member.membershipNumber} • ${member.departmentName.ifBlank { member.membershipType }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = lux.goldAccent
                                        )
                                        if (currentRec != null) {
                                            Text(
                                                "${currentRec.attendanceTime} • ${currentRec.recordedByName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = lux.textSecondary
                                            )
                                        }
                                    }
                                    StatusPill(currentRec?.status ?: "PENDING")
                                }
                                if (canRecord) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val onGoldFg = if (lux.isDark) ObsidianBlack else PearlCard
                                        FilterChip(
                                            selected = currentRec?.status == "PRESENT",
                                            onClick = {
                                                viewModel.runAction("✔ ${member.fullName}") {
                                                    viewModel.managementRepo.recordOrUpdateAttendance(
                                                        actor = actor,
                                                        member = member,
                                                        attendanceDate = selectedDate,
                                                        status = "PRESENT"
                                                    )
                                                }
                                            },
                                            label = { Text(strings.present) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = StatusEmerald,
                                                selectedLabelColor = onGoldFg
                                            ),
                                            modifier = Modifier.weight(1f).testTag("mark_present_${member.membershipNumber}")
                                        )
                                        FilterChip(
                                            selected = currentRec?.status == "ABSENT",
                                            onClick = {
                                                viewModel.runAction("✔ ${member.fullName}") {
                                                    viewModel.managementRepo.recordOrUpdateAttendance(
                                                        actor = actor,
                                                        member = member,
                                                        attendanceDate = selectedDate,
                                                        status = "ABSENT"
                                                    )
                                                }
                                            },
                                            label = { Text(strings.absent) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = StatusCrimson,
                                                selectedLabelColor = PearlCard
                                            ),
                                            modifier = Modifier.weight(1f).testTag("mark_absent_${member.membershipNumber}")
                                        )
                                        FilterChip(
                                            selected = currentRec?.status == "EXCUSED",
                                            onClick = {
                                                viewModel.runAction("✔ ${member.fullName}") {
                                                    viewModel.managementRepo.recordOrUpdateAttendance(
                                                        actor = actor,
                                                        member = member,
                                                        attendanceDate = selectedDate,
                                                        status = "EXCUSED"
                                                    )
                                                }
                                            },
                                            label = { Text(strings.excused) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = StatusAmber,
                                                selectedLabelColor = ObsidianBlack
                                            ),
                                            modifier = Modifier.weight(1f).testTag("mark_excused_${member.membershipNumber}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to strings.filterAll,
                                "PRESENT" to strings.present,
                                "ABSENT" to strings.absent,
                                "EXCUSED" to strings.excused
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = statusFilter == key,
                                    onClick = { statusFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    if (filteredHistory.isEmpty()) {
                        item { EmptyStateCard(icon = Icons.Default.Schedule, message = strings.noData) }
                    } else {
                        items(filteredHistory, key = { it.id }) { rec ->
                            LuxuryCard(highlightGold = rec.status == "PRESENT") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(rec.memberName, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${rec.membershipNumber} • ${rec.attendanceDate} ${rec.attendanceTime}",
                                            color = lux.goldAccent,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text(
                                            "${rec.departmentName.ifBlank { "-" }} • ${rec.recordedByName}",
                                            color = lux.textSecondary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    StatusPill(rec.status)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
