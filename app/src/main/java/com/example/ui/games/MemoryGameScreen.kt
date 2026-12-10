package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameConfigEntity
import com.example.domain.GameContentBank
import com.example.domain.PlaySessionTicket
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import com.example.ui.components.GameTopHeader
import com.example.ui.components.RulesAndTermsDialog
import com.example.ui.components.SettlementResultCard
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SapphireAccent
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.GamingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MemoryCardTile(
    val id: Int,
    val symbol: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

@Composable
fun MemoryGameScreen(
    game: GameConfigEntity?,
    lastSettlement: SettlementOutcome?,
    viewModel: GamingViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var levelPairs by remember { mutableIntStateOf(6) } // 6 pairs (3x4) or 8 pairs (4x4)
    var activeTicket by remember { mutableStateOf<PlaySessionTicket?>(null) }
    var tiles by remember { mutableStateOf<List<MemoryCardTile>>(emptyList()) }
    var firstFlippedIndex by remember { mutableStateOf<Int?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var movesCount by remember { mutableIntStateOf(0) }
    var denialMessage by remember { mutableStateOf<String?>(null) }
    var showRules by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        GameTopHeader(
            title = game?.titleAr ?: "لعبة الذاكرة",
            subtitle = "طابق البطاقات بأقل عدد حركات لمكافأة أعلى",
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
                Text("اختر مستوى اللعب:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = levelPairs == 6,
                        onClick = { levelPairs = 6 },
                        label = { Text("المستوى 1 (12 بطاقة)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = levelPairs == 8,
                        onClick = { levelPairs = 8 },
                        label = { Text("المستوى 2 (16 بطاقة)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (game == null) return@Button
                        denialMessage = null
                        viewModel.clearLastSettlement()
                        scope.launch {
                            when (val res = viewModel.startGameSession(game.gameId)) {
                                is SessionStartResult.Denied -> denialMessage = res.reasonAr
                                is SessionStartResult.Approved -> {
                                    val chosen = GameContentBank.memorySymbols.take(levelPairs)
                                    val deck = (chosen + chosen).shuffled().mapIndexed { idx, sym ->
                                        MemoryCardTile(id = idx, symbol = sym)
                                    }
                                    tiles = deck
                                    firstFlippedIndex = null
                                    movesCount = 0
                                    isBusy = false
                                    activeTicket = res.ticket
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SapphireAccent),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_memory_button")
                ) {
                    Text("بدء تحدي الذاكرة", style = MaterialTheme.typography.titleMedium)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "الحركات: $movesCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val matchedPairs = tiles.count { it.isMatched } / 2
                    Text(
                        text = "المتطابقة: $matchedPairs / $levelPairs",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                val columns = 4
                tiles.chunked(columns).forEachIndexed { rowIdx, rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTiles.forEachIndexed { colIdx, tile ->
                            val index = rowIdx * columns + colIdx
                            val revealed = tile.isFaceUp || tile.isMatched
                            OutlinedCard(
                                onClick = {
                                    if (isBusy || revealed) return@OutlinedCard
                                    val updated = tiles.toMutableList()
                                    updated[index] = tile.copy(isFaceUp = true)
                                    tiles = updated

                                    val firstIdx = firstFlippedIndex
                                    if (firstIdx == null) {
                                        firstFlippedIndex = index
                                    } else {
                                        movesCount += 1
                                        val firstTile = updated[firstIdx]
                                        if (firstTile.symbol == tile.symbol) {
                                            updated[firstIdx] = firstTile.copy(isMatched = true)
                                            updated[index] = updated[index].copy(isMatched = true)
                                            tiles = updated
                                            firstFlippedIndex = null

                                            if (updated.all { it.isMatched }) {
                                                val ticket = activeTicket!!
                                                val base = game?.rewardPointsBase ?: 45
                                                val levelBonus = if (levelPairs == 8) 25 else 0
                                                val efficiencyBonus = ((levelPairs * 2 - movesCount).coerceAtLeast(0)) * 3
                                                val rawPoints = base + levelBonus + efficiencyBonus
                                                activeTicket = null
                                                viewModel.submitGameResult(
                                                    ticket = ticket,
                                                    rawScore = rawPoints,
                                                    minDurationMs = 2000L,
                                                    maxAllowedPoints = base + 80,
                                                    detailLabel = "لعبة الذاكرة ($levelPairs أزواج) في $movesCount حركة"
                                                )
                                            }
                                        } else {
                                            isBusy = true
                                            scope.launch {
                                                delay(600L)
                                                val reset = tiles.toMutableList()
                                                reset[firstIdx] = reset[firstIdx].copy(isFaceUp = false)
                                                reset[index] = reset[index].copy(isFaceUp = false)
                                                tiles = reset
                                                firstFlippedIndex = null
                                                isBusy = false
                                            }
                                        }
                                    }
                                },
                                border = BorderStroke(
                                    1.5.dp,
                                    if (tile.isMatched) SuccessGreen else if (revealed) GoldRich else MaterialTheme.colorScheme.outline
                                ),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = when {
                                        tile.isMatched -> SuccessGreen.copy(alpha = 0.15f)
                                        revealed -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> SapphireAccent.copy(alpha = 0.10f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .testTag("memory_tile_$index")
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (revealed) tile.symbol else "؟",
                                        fontSize = if (revealed) 28.sp else 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRules) {
        RulesAndTermsDialog(
            title = "قواعد لعبة الذاكرة",
            bodyLines = listOf(
                "اقلب بطاقتين في كل مرة للعثور على الأزواج المتطابقة.",
                "إنهاء المستوى بعدد حركات أقل يمنحك نقاط أداء إضافية.",
                "تُحتسب النقاط بعد إتمام جميع الأزواج داخل الجلسة المعتمدة."
            ),
            onDismiss = { showRules = false }
        )
    }
}
