package com.example.ui.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameConfigEntity
import com.example.data.WalletProfileEntity
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import com.example.ui.components.GameTopHeader
import com.example.ui.components.RulesAndTermsDialog
import com.example.ui.components.SettlementResultCard
import com.example.ui.theme.GoldRich
import com.example.ui.viewmodel.GamingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DailyLuckBoxScreen(
    game: GameConfigEntity?,
    profile: WalletProfileEntity?,
    lastSettlement: SettlementOutcome?,
    viewModel: GamingViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tiers = viewModel.settlementEngine.dailyBoxTiers
    var isOpening by remember { mutableStateOf(false) }
    var denialMessage by remember { mutableStateOf<String?>(null) }
    var showRules by remember { mutableStateOf(false) }
    var openedSummary by remember { mutableStateOf<String?>(null) }

    val chestScale by animateFloatAsState(
        targetValue = if (isOpening) 1.08f else 1f,
        animationSpec = spring(),
        label = "chestScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        GameTopHeader(
            title = game?.titleAr ?: "صندوق الحظ اليومي",
            subtitle = "مكافأة تسجيل الدخول اليومية باحتمالات معلنة",
            game = game,
            onBack = {
                viewModel.clearLastSettlement()
                onBack()
            },
            onShowRules = { showRules = true }
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (denialMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(denialMessage ?: "", modifier = Modifier.padding(14.dp))
                }
            }

            // Login Streak Pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = GoldRich,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    val streak = profile?.loginStreakDays ?: 1
                    Column {
                        Text(
                            text = "سلسلة تسجيل الدخول: $streak أيام متواصلة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مكافأة السلسلة الإضافية اليوم: +${(streak.coerceAtMost(7)) * 5} نقطة",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Image(
                painter = painterResource(id = R.drawable.img_daily_chest),
                contentDescription = "صندوق المكافآت اليومي",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .scale(chestScale)
                    .clip(RoundedCornerShape(22.dp))
            )

            if (openedSummary != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = openedSummary ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldRich,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (isOpening || game == null) return@Button
                    denialMessage = null
                    viewModel.clearLastSettlement()
                    scope.launch {
                        when (val session = viewModel.startGameSession(game.gameId)) {
                            is SessionStartResult.Denied -> denialMessage = session.reasonAr
                            is SessionStartResult.Approved -> {
                                isOpening = true
                                delay(1100L)
                                val streak = profile?.loginStreakDays ?: 1
                                val (tier, streakBonus) = viewModel.rollVerifiedDailyBox(streak)
                                val total = tier.points + streakBonus
                                openedSummary = "${tier.titleAr}: ${tier.points} + $streakBonus (سلسلة) = $total نقطة"
                                isOpening = false
                                viewModel.submitGameResult(
                                    ticket = session.ticket,
                                    rawScore = total,
                                    minDurationMs = 700L,
                                    maxAllowedPoints = 300,
                                    detailLabel = "الصندوق اليومي: ${tier.titleAr} (+$streakBonus سلسلة)"
                                )
                            }
                        }
                    }
                },
                enabled = !isOpening && game != null,
                colors = ButtonDefaults.buttonColors(containerColor = GoldRich),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("open_daily_box_button")
            ) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isOpening) "جارٍ فتح الصندوق..." else "افتح صندوق الحظ اليومي",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (lastSettlement != null) {
                Spacer(modifier = Modifier.height(10.dp))
                SettlementResultCard(
                    outcome = lastSettlement,
                    game = game,
                    onWatchOptionalAd = if (game != null) {
                        { viewModel.requestOptionalAdBonus(game) }
                    } else null,
                    onDismiss = { viewModel.clearLastSettlement() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Disclosed Probabilities Table
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الاحتمالات المعلنة لصندوق اليوم", style = MaterialTheme.typography.titleMedium)
                    tiers.forEach { tier ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tier.titleAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${tier.points} نقطة (${tier.probabilityPercent}%)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showRules) {
        RulesAndTermsDialog(
            title = "شروط صندوق الحظ اليومي",
            bodyLines = listOf(
                "الصندوق مجاني تماماً لمكافأة تسجيل الدخول اليومي.",
                "تُعرض نسب الاحتمالات بشفافية كاملة قبل الفتح.",
                "تزيد مكافأة السلسلة كل يوم متواصل وتُحتسب ضمن السقف اليومي."
            ),
            onDismiss = { showRules = false }
        )
    }
}
