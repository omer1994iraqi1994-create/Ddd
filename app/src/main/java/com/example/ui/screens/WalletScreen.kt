package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameConfigEntity
import com.example.data.RewardTransactionEntity
import com.example.ui.components.RulesAndTermsDialog
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.GamingUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    uiState: GamingUiState,
    onConvertGamePoints: (String, Int) -> Unit,
    onConvertAllPoints: () -> Unit
) {
    val profile = uiState.profile
    var showTerms by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Internal Wallet Balance Hero
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary)))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "المحفظة الداخلية — أرباحي",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            IconButton(
                                onClick = { showTerms = true },
                                modifier = Modifier.testTag("wallet_terms_button")
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = "شروط التحويل والسحب", tint = Color.White)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val balanceRiyal = String.format("%.2f", (profile?.walletBalanceCents ?: 0L) / 100.0)
                        Text(
                            text = "$balanceRiyal ر.س",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "نقاط الألعاب القابلة للتحويل: ${uiState.totalPendingGamePoints} نقطة (كل 100 نقطة = 1.00 ر.س)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onConvertAllPoints,
                            enabled = uiState.totalPendingGamePoints >= 100,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright),
                            modifier = Modifier.fillMaxWidth().testTag("convert_all_wallet_button")
                        ) {
                            Icon(Icons.Filled.CurrencyExchange, contentDescription = null, tint = EmeraldDeep)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تحويل جميع نقاط الألعاب إلى المحفظة",
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Funded Budget Pool & Transparency Card
        item {
            if (profile != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Savings, contentDescription = null, tint = GoldRich, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ميزانية المكافآت المعلنة: ${String.format("%.2f", profile.rewardBudgetPoolCents / 100.0)} ر.س",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تُموّل المكافآت من إيرادات التطبيق وشبكات الإعلانات المعتمدة بدون أرباح وهمية.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Conversion & Withdrawal Terms Summary
        item {
            OutlinedButton(
                onClick = { showTerms = true },
                modifier = Modifier.fillMaxWidth().testTag("open_terms_card_button")
            ) {
                Text("عرض شروط تحويل النقاط والسحب كاملة")
            }
        }

        // Per-Game Points Balance & Individual Conversion
        item {
            Text(
                text = "رصيد النقاط لكل لعبة",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(uiState.games, key = { it.gameId }) { game ->
            GamePointsBalanceRow(
                game = game,
                onConvert100 = { onConvertGamePoints(game.gameId, 100) },
                onConvertAllGame = {
                    val convertible = (game.gamePointsBalance / 10) * 10
                    if (convertible >= 100) onConvertGamePoints(game.gameId, convertible)
                }
            )
        }

        // Full Rewards & Integrity Ledger
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "سجل المكافآت والتحويلات (${uiState.transactions.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "لا توجد عمليات مسجلة بعد. ابدأ باللعب لكسب النقاط!",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(uiState.transactions, key = { it.id }) { tx ->
                TransactionRowCard(tx = tx)
            }
        }
    }

    if (showTerms) {
        RulesAndTermsDialog(
            title = "شروط تحويل النقاط والسحب",
            bodyLines = listOf(
                "معدل التحويل الثابت: كل 100 نقطة صالحة = 1.00 ر.س في المحفظة الداخلية.",
                "الحد الأدنى للتحويل الفردي أو المجمع هو 100 نقطة (بمضاعفات 10).",
                "يتم مراجعة رصيد المحفظة قبل السحب للتأكد من عدم وجود تلاعب أو حسابات وهمية.",
                "جميع الألعاب مجانية 100% ولا تتطلب أي إيداع مالي ولا تمثل مراهنات.",
                "الحد الأقصى للتحويل والسحب يخضع لميزانية المكافآت المعلنة والسقف اليومي."
            ),
            onDismiss = { showTerms = false }
        )
    }
}

@Composable
private fun GamePointsBalanceRow(
    game: GameConfigEntity,
    onConvert100: () -> Unit,
    onConvertAllGame: () -> Unit
) {
    val canConvert = game.gamePointsBalance >= 100
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(game.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "الرصيد الحالي: ${game.gamePointsBalance} نقطة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (canConvert) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onConvert100) {
                        Text("حوّل 100")
                    }
                    Button(
                        onClick = onConvertAllGame,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("الكل")
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "الحد الأدنى 100",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionRowCard(tx: RewardTransactionEntity) {
    val isRejected = tx.status == "REJECTED_CHEAT" || tx.status == "REJECTED_CAP"
    val timeFormat = remember { SimpleDateFormat("HH:mm • dd/MM", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isRejected) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isRejected) Icons.Filled.Block else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isRejected) CoralAccent else SuccessGreen,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.gameTitleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(tx.descriptionAr, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "${timeFormat.format(Date(tx.timestampMillis))} • #${tx.verificationHash}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = when {
                    isRejected -> "محظور"
                    tx.pointsDelta >= 0 -> "+${tx.pointsDelta} ن"
                    else -> "${tx.pointsDelta} ن"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    isRejected -> CoralAccent
                    tx.pointsDelta >= 0 -> SuccessGreen
                    else -> GoldRich
                }
            )
        }
    }
}
