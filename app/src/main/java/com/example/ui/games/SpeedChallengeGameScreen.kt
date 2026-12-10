package com.example.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameConfigEntity
import com.example.domain.PlaySessionTicket
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import com.example.ui.components.GameTopHeader
import com.example.ui.components.RulesAndTermsDialog
import com.example.ui.components.SettlementResultCard
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SapphireAccent
import com.example.ui.viewmodel.GamingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class SpeedColorOption(
    val nameAr: String,
    val color: Color
)

private val speedPalette = listOf(
    SpeedColorOption("أخضر", EmeraldPrimary),
    SpeedColorOption("ذهبي", GoldRich),
    SpeedColorOption("أزرق", SapphireAccent),
    SpeedColorOption("أحمر", CoralAccent)
)

@Composable
fun SpeedChallengeGameScreen(
    game: GameConfigEntity?,
    lastSettlement: SettlementOutcome?,
    viewModel: GamingViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeTicket by remember { mutableStateOf<PlaySessionTicket?>(null) }
    var secondsLeft by remember { mutableIntStateOf(20) }
    var hitsCount by remember { mutableIntStateOf(0) }
    var mistakesCount by remember { mutableIntStateOf(0) }
    var wordOption by remember { mutableStateOf(speedPalette[0]) }
    var inkOption by remember { mutableStateOf(speedPalette[1]) }
    var denialMessage by remember { mutableStateOf<String?>(null) }
    var showRules by remember { mutableStateOf(false) }

    fun nextRoundPrompt() {
        val w = speedPalette.random()
        val ink = speedPalette.filter { it.nameAr != w.nameAr }.random()
        wordOption = w
        inkOption = ink
    }

    LaunchedEffect(activeTicket) {
        val ticket = activeTicket ?: return@LaunchedEffect
        secondsLeft = 20
        while (secondsLeft > 0 && activeTicket == ticket) {
            delay(1000L)
            secondsLeft -= 1
        }
        if (activeTicket == ticket) {
            activeTicket = null
            val netHits = (hitsCount - mistakesCount).coerceAtLeast(0)
            val base = game?.rewardPointsBase ?: 50
            val rawPoints = (netHits * 5).coerceIn(0, base + 50)
            viewModel.submitGameResult(
                ticket = ticket,
                rawScore = rawPoints,
                minDurationMs = 15000L,
                maxAllowedPoints = base + 50,
                detailLabel = "تحدي السرعة: $hitsCount إجابة صحيحة و $mistakesCount أخطاء"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        GameTopHeader(
            title = game?.titleAr ?: "تحدي السرعة والتركيز",
            subtitle = "اختر لون الخط الفعلي للكلمة بأسرع ما يمكن خلال 20 ثانية",
            game = game,
            onBack = {
                activeTicket = null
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

            if (activeTicket == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("كيف تلعب؟", style = MaterialTheme.typography.titleMedium)
                        Text("• ستظهر كلمة اسم لون مكتوبة بلون مختلف.", style = MaterialTheme.typography.bodyMedium)
                        Text("• اضغط على اسم (لون الكتابة الفعلي) وليس الكلمة المقروءة.", style = MaterialTheme.typography.bodyMedium)
                        Text("• كل إجابة صحيحة تزيد نقاطك، والخطأ يخصم نقطة أداء.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (game == null) return@Button
                        denialMessage = null
                        viewModel.clearLastSettlement()
                        scope.launch {
                            when (val res = viewModel.startGameSession(game.gameId)) {
                                is SessionStartResult.Denied -> denialMessage = res.reasonAr
                                is SessionStartResult.Approved -> {
                                    hitsCount = 0
                                    mistakesCount = 0
                                    nextRoundPrompt()
                                    activeTicket = res.ticket
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAccent),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_speed_button")
                ) {
                    Text("ابدأ تحدي 20 ثانية", style = MaterialTheme.typography.titleMedium)
                }

                if (lastSettlement != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SettlementResultCard(
                        outcome = lastSettlement,
                        game = game,
                        onWatchOptionalAd = if (game != null) {
                            { viewModel.requestOptionalAdBonus(game) }
                        } else null,
                        onDismiss = { viewModel.clearLastSettlement() }
                    )
                }
            } else {
                LinearProgressIndicator(
                    progress = { secondsLeft / 20f },
                    color = CoralAccent,
                    modifier = Modifier.fillMaxWidth().height(10.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الوقت: $secondsLeft ث", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("صحيحة: $hitsCount | أخطاء: $mistakesCount", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(22.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ما لون هذه الكلمة؟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = wordOption.nameAr,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkOption.color
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                speedPalette.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { option ->
                            Button(
                                onClick = {
                                    if (option.nameAr == inkOption.nameAr) {
                                        hitsCount += 1
                                    } else {
                                        mistakesCount += 1
                                    }
                                    nextRoundPrompt()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("speed_option_${option.nameAr}")
                            ) {
                                Text(
                                    text = option.nameAr,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRules) {
        RulesAndTermsDialog(
            title = "قواعد تحدي السرعة",
            bodyLines = listOf(
                "اختر لون الحبر المكتوبة به الكلمة وليس معناها النصي.",
                "تستمر الجولة 20 ثانية كاملة وتُحتسب النقاط حسب صافي الدقة.",
                "يتحقق النظام من مدة اللعب الفعلية قبل اعتماد المكافأة."
            ),
            onDismiss = { showRules = false }
        )
    }
}
