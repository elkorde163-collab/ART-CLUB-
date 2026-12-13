package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalAppStrings
import com.example.model.ClubPermission
import com.example.model.Department
import com.example.model.MembershipApplication
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.KpiStatTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryGrowthChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury
import com.example.util.ExportHelper
import com.example.viewmodel.ArtClubViewModel

@Composable
fun ApplicationsScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val applications by viewModel.applications.collectAsStateWithLifecycle()
    val departments by viewModel.departments.collectAsStateWithLifecycle()
    val canReview = viewModel.hasPerm(ClubPermission.ADD_MEMBERS) || viewModel.hasPerm(ClubPermission.EDIT_MEMBERS)

    var filterStatus by remember { mutableStateOf("ALL") }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf<MembershipApplication?>(null) }

    val filtered = remember(applications, filterStatus) {
        if (filterStatus == "ALL") applications else applications.filter { it.status == filterStatus }
    }
    val totalCount = applications.size
    val approvedCount = applications.count { it.status == "APPROVED" }
    val pendingCount = applications.count { it.status in listOf("NEW", "UNDER_REVIEW", "NEEDS_INFO") }
    val acceptancePct = if (totalCount > 0) (approvedCount * 100) / totalCount else 0
    val reviewedRatio = if (totalCount > 0) (totalCount - pendingCount).toFloat() / totalCount.toFloat() else 0f

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.membershipApplications, canNavigateBack = true, onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showSubmitDialog = true },
                containerColor = lux.goldAccent,
                contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                modifier = Modifier.testTag("fab_submit_application")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.submitApplication)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Recruitment Statistics & Progress
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(
                        title = strings.totalApplications,
                        value = totalCount.toString(),
                        icon = Icons.Default.HowToReg,
                        accent = lux.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatTile(
                        title = strings.acceptanceRate,
                        value = "$acceptancePct%",
                        icon = Icons.Default.CheckCircle,
                        accent = StatusEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                LuxuryCard(highlightGold = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.recruitmentStats, style = MaterialTheme.typography.titleSmall, color = lux.headlineGold)
                        Text(
                            "${totalCount - pendingCount}/$totalCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = lux.goldAccent
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { reviewedRatio },
                        color = lux.goldAccent,
                        trackColor = lux.borderHairline,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                }
            }

            item {
                val onChipFg = if (lux.isDark) ObsidianBlack else PearlCard
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to strings.filterAll,
                        "NEW" to strings.newStatus,
                        "UNDER_REVIEW" to strings.underReview,
                        "APPROVED" to strings.approved,
                        "REJECTED" to strings.rejected,
                        "NEEDS_INFO" to strings.needsInfo
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterStatus == key,
                            onClick = { filterStatus = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = lux.goldAccent,
                                selectedLabelColor = onChipFg
                            )
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.HowToReg, message = strings.noData) }
            } else {
                items(filtered, key = { it.id }) { app ->
                    LuxuryCard(
                        highlightGold = app.status == "APPROVED",
                        onClick = if (canReview) { { reviewing = app } } else null,
                        modifier = Modifier.testTag("application_card_${app.id}")
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(app.applicantName, style = MaterialTheme.typography.titleMedium, color = lux.textPrimary)
                                Text("@${app.username} • ${app.phone}", style = MaterialTheme.typography.bodySmall, color = lux.textSecondary)
                                Text("${app.applicationDate} ${app.applicationTime} • ${app.departmentName.ifBlank { app.membershipType }}", style = MaterialTheme.typography.labelSmall, color = lux.headlineGold)
                                if (app.generatedMembershipNumber.isNotBlank()) {
                                    Text("ID: ${app.generatedMembershipNumber}", style = MaterialTheme.typography.labelLarge, color = lux.goldAccent)
                                }
                            }
                            StatusPill(app.status)
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        var name by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        val firstDept = departments.firstOrNull()

        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(strings.submitApplication) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) })
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.username) })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) })
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.email) })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.runAction("✔") {
                        viewModel.managementRepo.submitApplication(
                            actor = viewModel.actorOrDefault(),
                            applicantName = name,
                            username = username,
                            phone = phone,
                            email = email,
                            membershipType = "General",
                            departmentId = firstDept?.id.orEmpty(),
                            departmentName = firstDept?.nameEn.orEmpty(),
                            photoUrl = "",
                            notes = notes
                        )
                    }
                    showSubmitDialog = false
                }) { Text(strings.save, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { showSubmitDialog = false }) { Text(strings.cancel) } }
        )
    }

    reviewing?.let { app ->
        var reviewNotes by remember(app.id) { mutableStateOf(app.notes) }
        AlertDialog(
            onDismissRequest = { reviewing = null },
            title = { Text(app.applicantName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${app.email} | ${app.phone}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reviewNotes, onValueChange = { reviewNotes = it }, label = { Text(strings.notes) })
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoldPrimaryButton(text = strings.approve, modifier = Modifier.fillMaxWidth()) {
                            viewModel.runAction("✔") {
                                viewModel.managementRepo.reviewApplication(viewModel.actorOrDefault(), app, "APPROVED", reviewNotes)
                            }
                            reviewing = null
                        }
                        OutlinedButton(onClick = {
                            viewModel.runAction("✔") {
                                viewModel.managementRepo.reviewApplication(viewModel.actorOrDefault(), app, "UNDER_REVIEW", reviewNotes)
                            }
                            reviewing = null
                        }, modifier = Modifier.fillMaxWidth()) { Text(strings.underReview, color = StatusAmber) }
                        OutlinedButton(onClick = {
                            viewModel.runAction("✔") {
                                viewModel.managementRepo.reviewApplication(viewModel.actorOrDefault(), app, "NEEDS_INFO", reviewNotes)
                            }
                            reviewing = null
                        }, modifier = Modifier.fillMaxWidth()) { Text(strings.needsInfo, color = lux.headlineGold) }
                        OutlinedButton(onClick = {
                            viewModel.runAction("✔") {
                                viewModel.managementRepo.reviewApplication(viewModel.actorOrDefault(), app, "REJECTED", reviewNotes)
                            }
                            reviewing = null
                        }, modifier = Modifier.fillMaxWidth()) { Text(strings.reject, color = StatusCrimson) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { reviewing = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun DepartmentsScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val departments by viewModel.departments.collectAsStateWithLifecycle()
    val canManage = viewModel.hasPerm(ClubPermission.MANAGE_DEPARTMENTS)
    var editingDept by remember { mutableStateOf<Department?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.departmentsAndGroups, canNavigateBack = true, onBack = onBack) },
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = lux.goldAccent,
                    contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                    modifier = Modifier.testTag("fab_add_department")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addDepartment)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (departments.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Category, message = strings.noData) }
            } else {
                items(departments, key = { it.id }) { dept ->
                    LuxuryCard(
                        onClick = if (canManage) { { editingDept = dept } } else null,
                        modifier = Modifier.testTag("dept_card_${dept.id}")
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(dept.localizedName(strings.isArabic), style = MaterialTheme.typography.titleMedium, color = lux.headlineGold)
                                Text("${dept.kind} • ${dept.headSupervisorName.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = lux.textSecondary)
                                Text("${strings.totalMembers}: ${dept.memberCount}", style = MaterialTheme.typography.labelSmall, color = lux.goldAccent)
                            }
                            StatusPill(if (dept.active) "ACTIVE" else "INACTIVE")
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editingDept != null) {
        val target = editingDept
        var nameAr by remember(target?.id) { mutableStateOf(target?.nameAr ?: "") }
        var nameEn by remember(target?.id) { mutableStateOf(target?.nameEn ?: "") }
        var desc by remember(target?.id) { mutableStateOf(target?.description ?: "") }
        var kind by remember(target?.id) { mutableStateOf(target?.kind ?: "DEPARTMENT") }
        var head by remember(target?.id) { mutableStateOf(target?.headSupervisorName ?: "") }
        var active by remember(target?.id) { mutableStateOf(target?.active ?: true) }

        AlertDialog(
            onDismissRequest = { showCreate = false; editingDept = null },
            title = { Text(strings.addDepartment) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(strings.arabicNameLabel) })
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(strings.englishNameLabel) })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.notes) })
                    OutlinedTextField(value = head, onValueChange = { head = it }, label = { Text(strings.registeringSupervisor) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = kind == "DEPARTMENT", onClick = { kind = "DEPARTMENT" }, label = { Text(strings.departmentKind) })
                        FilterChip(selected = kind == "GROUP", onClick = { kind = "GROUP" }, label = { Text(strings.groupKind) })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.active)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.runAction("✔") {
                        viewModel.managementRepo.saveDepartment(
                            actor = viewModel.actorOrDefault(),
                            existingId = target?.id,
                            nameAr = nameAr,
                            nameEn = nameEn,
                            description = desc,
                            kind = kind,
                            headSupervisorName = head,
                            active = active
                        )
                    }
                    showCreate = false; editingDept = null
                }) { Text(strings.save, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false; editingDept = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun ActivityLogsScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val filtered = remember(logs, query) {
        val q = query.trim()
        if (q.isBlank()) logs
        else logs.filter {
            it.actorName.contains(q, true) || it.actionType.contains(q, true) || it.targetName.contains(q, true)
        }
    }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.activityLogs, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = lux.surface,
                    border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = lux.goldAccent)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.immutableAuditNotice, style = MaterialTheme.typography.bodySmall, color = lux.headlineGold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(strings.search) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = lux.goldAccent) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("activity_logs_search")
                )
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.History, message = strings.noData) }
            } else {
                items(filtered, key = { it.id }) { log ->
                    LuxuryCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.actionType, color = lux.goldAccent, style = MaterialTheme.typography.titleSmall)
                            StatusPill(log.operationResult)
                        }
                        Text("${log.targetType}: ${log.targetName}", color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                            Text("${log.previousValue} → ${log.newValue}", color = lux.headlineGold, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${log.actorName} (${log.actorRole}) • ${log.dateText} ${log.timeText}", color = lux.textSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsAnalyticsScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current
    val members by viewModel.members.collectAsStateWithLifecycle()
    val supervisors by viewModel.supervisors.collectAsStateWithLifecycle()
    val departments by viewModel.departments.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val canExport = viewModel.hasPerm(ClubPermission.EXPORT_REPORTS)

    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }

    val rangeMembers = remember(members, fromDate, toDate) {
        members.filter { m ->
            val afterFrom = fromDate.isBlank() || m.registrationDate >= fromDate.trim()
            val beforeTo = toDate.isBlank() || m.registrationDate <= toDate.trim()
            afterFrom && beforeTo
        }
    }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.reportsAnalytics,
                canNavigateBack = true,
                onBack = onBack,
                actions = {
                    if (canExport) {
                        IconButton(onClick = {
                            ExportHelper.exportMembersCsvExcel(context, rangeMembers)
                                .onSuccess { ExportHelper.shareFile(context, it, "text/csv", strings.exportExcel) }
                        }, modifier = Modifier.testTag("reports_export_excel")) {
                            Icon(Icons.Default.TableChart, contentDescription = strings.exportExcel, tint = lux.goldAccent)
                        }
                        IconButton(onClick = {
                            val rows = rangeMembers.map { listOf(it.membershipNumber, it.fullName, it.membershipType, it.departmentName, it.status, it.registrationDate) }
                            ExportHelper.exportReportPdf(context, strings.reportsAnalytics, "Total: ${rangeMembers.size} | Active: ${metrics.activeMembers}", rows)
                                .onSuccess { ExportHelper.shareFile(context, it, "application/pdf", strings.exportPdf) }
                        }, modifier = Modifier.testTag("reports_export_pdf")) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = strings.exportPdf, tint = lux.headlineGold)
                        }
                        IconButton(onClick = {
                            val rows = rangeMembers.map { listOf(it.membershipNumber, it.fullName, it.membershipType, it.departmentName, it.status, it.registrationDate) }
                            ExportHelper.exportReportPdf(context, strings.reportsAnalytics, "ART CLUB Executive Report", rows)
                                .onSuccess { ExportHelper.printPdfFile(context, it, "ART_CLUB_Report") }
                        }, modifier = Modifier.testTag("reports_print_button")) {
                            Icon(Icons.Default.Print, contentDescription = strings.printCard, tint = lux.goldAccent)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fromDate, onValueChange = { fromDate = it }, label = { Text(strings.fromDateLabel) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = toDate, onValueChange = { toDate = it }, label = { Text(strings.toDateLabel) }, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.totalMembers, rangeMembers.size.toString(), Icons.Default.Assessment, lux.goldAccent, Modifier.weight(1f))
                    KpiStatTile(strings.activeMembers, rangeMembers.count { it.status == "ACTIVE" }.toString(), Icons.Default.Assessment, StatusEmerald, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.suspendedMembers, rangeMembers.count { it.status == "SUSPENDED" }.toString(), Icons.Default.Assessment, StatusCrimson, Modifier.weight(1f))
                    KpiStatTile(strings.registeredToday, metrics.registeredToday.toString(), Icons.Default.Assessment, lux.headlineGold, Modifier.weight(1f))
                }
            }
            item {
                LuxuryCard(highlightGold = true) {
                    Text(strings.membershipGrowth, style = MaterialTheme.typography.titleMedium, color = lux.headlineGold)
                    LuxuryGrowthChart(data = metrics.monthlyRegistrations)
                }
            }
            item { SectionHeader(title = strings.supervisorsManagement) }
            items(supervisors, key = { it.id }) { sup ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(sup.fullName, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                            Text(sup.departmentName, color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${sup.registeredMembersCount}", color = lux.goldAccent, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            item { SectionHeader(title = strings.departmentsAndGroups) }
            items(departments, key = { it.id }) { dept ->
                val count = members.count { it.departmentId == dept.id }.coerceAtLeast(dept.memberCount.toInt())
                LuxuryCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(dept.localizedName(strings.isArabic), color = lux.textPrimary)
                        Text("$count", color = lux.headlineGold)
                    }
                }
            }
        }
    }
}
