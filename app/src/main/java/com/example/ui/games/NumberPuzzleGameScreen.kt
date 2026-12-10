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
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.GamingViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

private fun generateSolvableBoard(gridSize: Int): List<Int> {
    val total = gridSize * gridSize
    val board = MutableList(total) { idx -> if (idx == total - 1) 0 else idx + 1 }
    var blankIdx = total - 1
    var prevBlank = -1
    val steps = if (gridSize == 3) 32 else 55
    repeat(steps) {
        val row = blankIdx / gridSize
        val col = blankIdx % gridSize
        val neighbors = buildList {
            if (row > 0) add((row - 1) * gridSize + col)
            if (row < gridSize - 1) add((row + 1) * gridSize + col)
            if (col > 0) add(row * gridSize + (col - 1))
            if (col < gridSize - 1) add(row * gridSize + (col + 1))
        }.filter { it != prevBlank }
        val next = neighbors.random()
        board[blankIdx] = board[next]
        board[next] = 0
        prevBlank = blankIdx
        blankIdx = next
    }
    // Ensure it is not accidentally already solved
    val solved = List(total) { idx -> if (idx == total - 1) 0 else idx + 1 }
    return if (board == solved) generateSolvableBoard(gridSize) else board
}

private fun isBoardSolved(board: List<Int>): Boolean {
    for (i in 0 until board.size - 1) {
        if (board[i] != i + 1) return false
    }
    return board.last() == 0
}

@Composable
fun NumberPuzzleGameScreen(
    game: GameConfigEntity?,
    lastSettlement: SettlementOutcome?,
    viewModel: GamingViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var gridSize by remember { mutableIntStateOf(3) }
    var activeTicket by remember { mutableStateOf<PlaySessionTicket?>(null) }
    var board by remember { mutableStateOf<List<Int>>(emptyList()) }
    var movesCount by remember { mutableIntStateOf(0) }
    var denialMessage by remember { mutableStateOf<String?>(null) }
    var showRules by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        GameTopHeader(
            title = game?.titleAr ?: "لغز الأرقام",
            subtitle = "رتّب الأرقام تصاعدياً لإكمال المستوى وكسب النقاط",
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
                Text("اختر حجم اللغز:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = gridSize == 3,
                        onClick = { gridSize = 3 },
                        label = { Text("سهل (3×3)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = gridSize == 4,
                        onClick = { gridSize = 4 },
                        label = { Text("متقدم (4×4)") },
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
                                    board = generateSolvableBoard(gridSize)
                                    movesCount = 0
                                    activeTicket = res.ticket
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletAccent),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_number_puzzle_button")
                ) {
                    Text("بدء لغز الأرقام", style = MaterialTheme.typography.titleMedium)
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
                    Text(
                        text = "الهدف: ترتيب 1 إلى ${gridSize * gridSize - 1}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                board.chunked(gridSize).forEachIndexed { rowIdx, rowValues ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowValues.forEachIndexed { colIdx, value ->
                            val index = rowIdx * gridSize + colIdx
                            val isBlank = value == 0
                            val isInCorrectSpot = !isBlank && value == index + 1
                            OutlinedCard(
                                onClick = {
                                    if (isBlank) return@OutlinedCard
                                    val blankIdx = board.indexOf(0)
                                    val bRow = blankIdx / gridSize
                                    val bCol = blankIdx % gridSize
                                    val isAdjacent = abs(bRow - rowIdx) + abs(bCol - colIdx) == 1
                                    if (isAdjacent) {
                                        val nextBoard = board.toMutableList()
                                        nextBoard[blankIdx] = value
                                        nextBoard[index] = 0
                                        board = nextBoard
                                        movesCount += 1

                                        if (isBoardSolved(nextBoard)) {
                                            val ticket = activeTicket!!
                                            val base = game?.rewardPointsBase ?: 60
                                            val gridBonus = if (gridSize == 4) 40 else 0
                                            val rawScore = base + gridBonus
                                            activeTicket = null
                                            viewModel.submitGameResult(
                                                ticket = ticket,
                                                rawScore = rawScore,
                                                minDurationMs = 1500L,
                                                maxAllowedPoints = base + 60,
                                                detailLabel = "لغز الأرقام (${gridSize}×${gridSize}) خلال $movesCount حركة"
                                            )
                                        }
                                    }
                                },
                                border = BorderStroke(
                                    1.5.dp,
                                    when {
                                        isBlank -> Color.Transparent
                                        isInCorrectSpot -> SuccessGreen
                                        else -> VioletAccent.copy(alpha = 0.6f)
                                    }
                                ),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = when {
                                        isBlank -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        isInCorrectSpot -> SuccessGreen.copy(alpha = 0.14f)
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .testTag("puzzle_cell_$index")
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (!isBlank) {
                                        Text(
                                            text = value.toString(),
                                            fontSize = if (gridSize == 3) 26.sp else 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isInCorrectSpot) SuccessGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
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
            title = "قواعد لغز الأرقام",
            bodyLines = listOf(
                "اضغط على أي رقم مجاور للخانة الفارغة لتحريكه.",
                "رتّب الأرقام من اليسار لليمين ومن الأعلى للأسفل.",
                "تُمنح المكافأة فور إكمال الترتيب الصحيح."
            ),
            onDismiss = { showRules = false }
        )
    }
}
