package com.example.ui.games

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameConfigEntity
import com.example.domain.GameContentBank
import com.example.domain.PlaySessionTicket
import com.example.domain.QuizDifficulty
import com.example.domain.QuizQuestion
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import com.example.ui.components.GameTopHeader
import com.example.ui.components.RulesAndTermsDialog
import com.example.ui.components.SettlementResultCard
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.GamingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QuizGameScreen(
    game: GameConfigEntity?,
    lastSettlement: SettlementOutcome?,
    viewModel: GamingViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedDifficulty by remember { mutableStateOf(QuizDifficulty.EASY) }
    var activeTicket by remember { mutableStateOf<PlaySessionTicket?>(null) }
    var questions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var denialMessage by remember { mutableStateOf<String?>(null) }
    var showRules by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        GameTopHeader(
            title = game?.titleAr ?: "الأسئلة والذكاء",
            subtitle = "أسئلة ثقافية وعامة حسب مستوى الصعوبة",
            game = game,
            onBack = {
                viewModel.clearLastSettlement()
                onBack()
            },
            onShowRules = { showRules = true }
        )

        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            if (denialMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(denialMessage ?: "", modifier = Modifier.padding(14.dp))
                }
            }

            if (activeTicket == null) {
                Text(
                    text = "اختر مستوى الصعوبة",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuizDifficulty.entries.forEach { diff ->
                        val ptsPerQ = ((game?.rewardPointsBase ?: 40) / 5) * diff.multiplier
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = diff },
                            label = { Text("${diff.labelAr} (+$ptsPerQ/سؤال)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تفاصيل الجولة:", style = MaterialTheme.typography.titleMedium)
                        Text("• 5 أسئلة ثقافية وعلمية متنوعة.", style = MaterialTheme.typography.bodyMedium)
                        Text("• كل إجابة صحيحة تمنح نقاطاً تتضاعف حسب الصعوبة.", style = MaterialTheme.typography.bodyMedium)
                        Text("• تُراجع الجلسة وتُحتسب النقاط وفق السقف اليومي.", style = MaterialTheme.typography.bodyMedium)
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
                                    val pool = GameContentBank.quizQuestions
                                        .filter { it.difficulty == selectedDifficulty }
                                        .shuffled()
                                    questions = pool.take(5)
                                    currentIndex = 0
                                    correctCount = 0
                                    selectedOption = null
                                    activeTicket = res.ticket
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_quiz_button")
                ) {
                    Text("ابدأ جولة الأسئلة", style = MaterialTheme.typography.titleMedium)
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
                val q = questions.getOrNull(currentIndex)
                if (q != null) {
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "السؤال ${currentIndex + 1} من ${questions.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${q.categoryAr} • ${q.difficulty.labelAr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = q.questionAr,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    q.options.forEachIndexed { idx, option ->
                        val isPicked = selectedOption == idx
                        val isCorrectOption = idx == q.correctIndex
                        val borderColor = when {
                            selectedOption == null -> MaterialTheme.colorScheme.outline
                            isCorrectOption -> SuccessGreen
                            isPicked -> CoralAccent
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        }
                        val bgColor = when {
                            selectedOption == null -> MaterialTheme.colorScheme.surface
                            isCorrectOption -> SuccessGreen.copy(alpha = 0.14f)
                            isPicked -> CoralAccent.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        OutlinedCard(
                            onClick = {
                                if (selectedOption != null) return@OutlinedCard
                                selectedOption = idx
                                val newCorrect = if (idx == q.correctIndex) correctCount + 1 else correctCount
                                correctCount = newCorrect
                                scope.launch {
                                    delay(750L)
                                    if (currentIndex + 1 < questions.size) {
                                        currentIndex += 1
                                        selectedOption = null
                                    } else {
                                        val ticket = activeTicket!!
                                        val basePerQ = ((game?.rewardPointsBase ?: 40) / 5).coerceAtLeast(4)
                                        val rawPoints = newCorrect * basePerQ * selectedDifficulty.multiplier
                                        val maxPossible = 5 * basePerQ * 3
                                        activeTicket = null
                                        viewModel.submitGameResult(
                                            ticket = ticket,
                                            rawScore = rawPoints,
                                            minDurationMs = 1500L,
                                            maxAllowedPoints = maxPossible,
                                            detailLabel = "الأسئلة (${selectedDifficulty.labelAr}): $newCorrect/${questions.size} إجابات صحيحة"
                                        )
                                    }
                                }
                            },
                            border = BorderStroke(1.5.dp, borderColor),
                            colors = CardDefaults.outlinedCardColors(containerColor = bgColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .testTag("quiz_option_$idx")
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Normal,
                                color = Color.Unspecified,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRules) {
        RulesAndTermsDialog(
            title = "قواعد لعبة الأسئلة والذكاء",
            bodyLines = listOf(
                "تحتوي اللعبة على مستويات سهل ومتوسط وصعب.",
                "يتم احتساب النقاط مقابل كل إجابة صحيحة ومضاعفتها للمستويات الأعلى.",
                "الحد الأدنى لزمن الجولة مراقب لمنع الإجابات الآلية."
            ),
            onDismiss = { showRules = false }
        )
    }
}
