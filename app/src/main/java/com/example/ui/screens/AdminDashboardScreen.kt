package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CompetitionEntity
import com.example.data.GameConfigEntity
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.viewmodel.GamingUiState

@Composable
fun AdminDashboardScreen(
    uiState: GamingUiState,
    onUpdateGame: (GameConfigEntity) -> Unit,
    onEmergencyStop: (String, Boolean, String) -> Unit,
    onAddNewGame: (String, String, Int, Int, Int) -> Unit,
    onSaveCompetition: (CompetitionEntity) -> Unit,
    onUpdateGlobalCapAndBudget: (Int, Int) -> Unit
) {
    val profile = uiState.profile
    var showAddGameDialog by remember { mutableStateOf(false) }
    var editingGame by remember { mutableStateOf<GameConfigEntity?>(null) }
    var showAddCompDialog by remember { mutableStateOf(false) }
    var globalCapInput by remember(profile?.globalDailyCapPoints) {
        mutableStateOf((profile?.globalDailyCapPoints ?: 1200).toString())
    }
    var addBudgetInput by remember { mutableStateOf("0") }

    val totalPlays = uiState.games.sumOf { it.totalPlays }
    val totalDistributed = uiState.games.sumOf { it.totalPointsDistributed }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("لوحة تحكم المدير للألعاب", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("إدارة النقاط والمحاولات والمسابقات والإيقاف الطارئ", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Analytics Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    label = "مرات اللعب",
                    value = totalPlays.toString(),
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    label = "النقاط الموزعة",
                    value = totalDistributed.toString(),
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    label = "محاولات غش مرفوضة",
                    value = (profile?.blockedCheatAttempts ?: 0).toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Global Daily Cap & Budget Pool Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("السقف اليومي العام وميزانية المكافآت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = globalCapInput,
                            onValueChange = { globalCapInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("السقف اليومي (نقطة)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = addBudgetInput,
                            onValueChange = { addBudgetInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("إضافة للميزانية (ر.س)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val cap = globalCapInput.toIntOrNull() ?: 1200
                            val addRiyal = addBudgetInput.toIntOrNull() ?: 0
                            onUpdateGlobalCapAndBudget(cap, addRiyal)
                            addBudgetInput = "0"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_global_cap_button")
                    ) {
                        Text("تحديث السقف العام والميزانية")
                    }
                }
            }
        }

        // Games Header + Add New Game button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إدارة الألعاب (${uiState.games.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { showAddGameDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldRich),
                    modifier = Modifier.testTag("admin_add_game_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("لعبة جديدة")
                }
            }
        }

        items(uiState.games, key = { it.gameId }) { game ->
            AdminGameControlCard(
                game = game,
                onToggleEnabled = { enabled -> onUpdateGame(game.copy(isEnabled = enabled)) },
                onToggleEmergency = { stop ->
                    onEmergencyStop(game.gameId, stop, "إيقاف طارئ من الإدارة عند رصد خلل")
                },
                onEditClick = { editingGame = game }
            )
        }

        // Competitions Management
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إدارة المسابقات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = { showAddCompDialog = true },
                    modifier = Modifier.testTag("admin_add_competition_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مسابقة جديدة")
                }
            }
        }

        items(uiState.competitions, key = { it.id }) { comp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(comp.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "الجائزة: ${comp.prizePoolPoints} نقطة • الهدف: ${comp.targetScore}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = comp.isActive,
                        onCheckedChange = { active -> onSaveCompetition(comp.copy(isActive = active)) }
                    )
                }
            }
        }
    }

    if (showAddGameDialog) {
        AddNewGameDialog(
            onDismiss = { showAddGameDialog = false },
            onConfirm = { title, sub, pts, attempts, cap ->
                onAddNewGame(title, sub, pts, attempts, cap)
                showAddGameDialog = false
            }
        )
    }

    val gameToEdit = editingGame
    if (gameToEdit != null) {
        EditGameConfigDialog(
            game = gameToEdit,
            onDismiss = { editingGame = null },
            onConfirm = { updated ->
                onUpdateGame(updated)
                editingGame = null
            }
        )
    }

    if (showAddCompDialog) {
        AddCompetitionDialog(
            onDismiss = { showAddCompDialog = false },
            onConfirm = { title, prize, target, isDaily ->
                onSaveCompetition(
                    CompetitionEntity(
                        id = "comp_${System.currentTimeMillis()}",
                        titleAr = title,
                        descriptionAr = "مسابقة مضافة من لوحة الإدارة لتحقيق $target نقطة",
                        periodType = if (isDaily) "DAILY" else "WEEKLY",
                        prizePoolPoints = prize,
                        targetScore = target,
                        currentProgress = 0,
                        isActive = true,
                        rulesAr = "متاحة للحسابات الموثقة مجاناً بدون إيداع.",
                        endsAtLabel = if (isDaily) "24 ساعة" else "7 أيام"
                    )
                )
                showAddCompDialog = false
            }
        )
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AdminGameControlCard(
    game: GameConfigEntity,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleEmergency: (Boolean) -> Unit,
    onEditClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (game.isEmergencyStopped) CoralAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(game.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "النقاط: ${game.rewardPointsBase} • المحاولات: ${game.maxDailyAttempts} • السقف: ${game.dailyEarnCap}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "إحصائيات: ${game.totalPlays} جولة • ${game.totalPointsDistributed} نقطة موزعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Switch(
                    checked = game.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("admin_toggle_${game.gameId}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier.weight(1f).testTag("admin_edit_${game.gameId}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل الحدود")
                }
                Button(
                    onClick = { onToggleEmergency(!game.isEmergencyStopped) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (game.isEmergencyStopped) EmeraldPrimary else CoralAccent
                    ),
                    modifier = Modifier.weight(1f).testTag("admin_emergency_${game.gameId}")
                ) {
                    Icon(
                        if (game.isEmergencyStopped) Icons.Filled.PowerSettingsNew else Icons.Filled.Warning,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (game.isEmergencyStopped) "إلغاء الإيقاف" else "إيقاف طارئ")
                }
            }
        }
    }
}

@Composable
private fun AddNewGameDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, Int, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("50") }
    var attempts by remember { mutableStateOf("4") }
    var cap by remember { mutableStateOf("250") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة لعبة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم اللعبة") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("وصف مختصر") }, singleLine = true)
                OutlinedTextField(value = points, onValueChange = { points = it.filter { c -> c.isDigit() } }, label = { Text("نقاط الجائزة الأساسية") }, singleLine = true)
                OutlinedTextField(value = attempts, onValueChange = { attempts = it.filter { c -> c.isDigit() } }, label = { Text("عدد المحاولات اليومية") }, singleLine = true)
                OutlinedTextField(value = cap, onValueChange = { cap = it.filter { c -> c.isDigit() } }, label = { Text("السقف اليومي للأرباح") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    title,
                    subtitle,
                    points.toIntOrNull() ?: 50,
                    attempts.toIntOrNull() ?: 4,
                    cap.toIntOrNull() ?: 250
                )
            }) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun EditGameConfigDialog(
    game: GameConfigEntity,
    onDismiss: () -> Unit,
    onConfirm: (GameConfigEntity) -> Unit
) {
    var points by remember { mutableStateOf(game.rewardPointsBase.toString()) }
    var attempts by remember { mutableStateOf(game.maxDailyAttempts.toString()) }
    var cap by remember { mutableStateOf(game.dailyEarnCap.toString()) }
    var adBonus by remember { mutableStateOf(game.adBonusPoints.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل إعدادات «${game.titleAr}»") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = points, onValueChange = { points = it.filter { c -> c.isDigit() } }, label = { Text("النقاط الأساسية") }, singleLine = true)
                OutlinedTextField(value = attempts, onValueChange = { attempts = it.filter { c -> c.isDigit() } }, label = { Text("الحد الأقصى للمحاولات") }, singleLine = true)
                OutlinedTextField(value = cap, onValueChange = { cap = it.filter { c -> c.isDigit() } }, label = { Text("سقف الأرباح اليومية") }, singleLine = true)
                OutlinedTextField(value = adBonus, onValueChange = { adBonus = it.filter { c -> c.isDigit() } }, label = { Text("مكافأة الإعلان الاختياري") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    game.copy(
                        rewardPointsBase = (points.toIntOrNull() ?: game.rewardPointsBase).coerceIn(10, 500),
                        maxDailyAttempts = (attempts.toIntOrNull() ?: game.maxDailyAttempts).coerceIn(1, 30),
                        dailyEarnCap = (cap.toIntOrNull() ?: game.dailyEarnCap).coerceIn(20, 2000),
                        adBonusPoints = (adBonus.toIntOrNull() ?: game.adBonusPoints).coerceIn(0, 200)
                    )
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AddCompetitionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var prize by remember { mutableStateOf("200") }
    var target by remember { mutableStateOf("300") }
    var isDaily by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء مسابقة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المسابقة") }, singleLine = true)
                OutlinedTextField(value = prize, onValueChange = { prize = it.filter { c -> c.isDigit() } }, label = { Text("الجائزة (نقطة)") }, singleLine = true)
                OutlinedTextField(value = target, onValueChange = { target = it.filter { c -> c.isDigit() } }, label = { Text("النقاط المطلوبة للفوز") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("تحدي يومي (أو أسبوعي عند الإيقاف)", modifier = Modifier.weight(1f))
                    Switch(checked = isDaily, onCheckedChange = { isDaily = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onConfirm(title, prize.toIntOrNull() ?: 200, target.toIntOrNull() ?: 300, isDaily)
                }
            }) { Text("إنشاء") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
