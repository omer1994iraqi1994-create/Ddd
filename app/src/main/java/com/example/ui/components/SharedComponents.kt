package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.GameConfigEntity
import com.example.domain.SettlementOutcome
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SapphireAccent
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.AdPromptState

@Composable
fun accentColorForStyle(style: String): Color = when (style) {
    "GOLD" -> GoldRich
    "SAPPHIRE" -> SapphireAccent
    "CORAL" -> CoralAccent
    "VIOLET" -> VioletAccent
    else -> EmeraldPrimary
}

@Composable
fun GameTopHeader(
    title: String,
    subtitle: String,
    game: GameConfigEntity?,
    onBack: () -> Unit,
    onShowRules: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "العودة لقسم الألعاب"
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onShowRules,
                    modifier = Modifier.testTag("game_rules_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "شروط اللعبة والاحتمالات",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (game != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniPill(
                        label = "رصيد اللعبة: ${game.gamePointsBalance} نقطة",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniPill(
                        label = "المحاولات: ${game.todayAttemptsUsed}/${game.maxDailyAttempts}",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniPill(
                        label = "السقف: ${game.todayPointsEarned}/${game.dailyEarnCap}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun StatMiniPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            maxLines = 1
        )
    }
}

@Composable
fun SettlementResultCard(
    outcome: SettlementOutcome,
    game: GameConfigEntity?,
    onWatchOptionalAd: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val isSuccess = outcome is SettlementOutcome.Credited
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .border(
                width = 1.dp,
                color = if (isSuccess) SuccessGreen.copy(alpha = 0.4f) else CoralAccent.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.medium
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSuccess) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (isSuccess) SuccessGreen else CoralAccent,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (outcome) {
                        is SettlementOutcome.Credited -> "مبروك! +${outcome.awardedPoints} نقطة موثقة"
                        is SettlementOutcome.Rejected -> "لم تُحتسب المكافأة"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (outcome) {
                    is SettlementOutcome.Credited -> outcome.messageAr
                    is SettlementOutcome.Rejected -> outcome.reasonAr
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (outcome is SettlementOutcome.Credited) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "بصمة التحقق: #${outcome.signatureHash} • فحص النزاهة سليم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onWatchOptionalAd != null && game != null && game.adBonusPoints > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onWatchOptionalAd,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldRich),
                        modifier = Modifier.fillMaxWidth().testTag("optional_ad_bonus_button")
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعلان اختياري: احصل على +${game.adBonusPoints} نقطة إضافية")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("متابعة")
            }
        }
    }
}

@Composable
fun OptionalRewardedAdDialog(
    state: AdPromptState,
    onConfirmWatch: () -> Unit,
    onSkip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!state.isShowingAd) onSkip() },
        icon = {
            Icon(
                imageVector = Icons.Filled.PlayCircle,
                contentDescription = null,
                tint = GoldRich,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = if (state.isShowingAd) "جارٍ عرض الإعلان المعتمد..." else "مكافأة إضافية اختيارية",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            if (state.isShowingAd) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CircularProgressIndicator(color = GoldRich)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "الشبكة المعتمدة: ${state.networkName}\nسيتم تأكيد المشاهدة خلال ${state.secondsRemaining} ثوانٍ...",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "يمكنك مشاهدة إعلان قصير اختيارياً للحصول على +${state.bonusPoints} نقطة إضافية للعبة «${state.gameTitleAr}».",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "الإعلان اختياري تماماً ولا يتم إجبارك عليه، وتُحتسب المكافأة بعد تأكيد ${state.networkName}.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isShowingAd) {
                Button(
                    onClick = onConfirmWatch,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldRich),
                    modifier = Modifier.testTag("confirm_watch_ad_button")
                ) {
                    Text("شاهد واربح +${state.bonusPoints}")
                }
            }
        },
        dismissButton = {
            if (!state.isShowingAd) {
                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("skip_ad_button")
                ) {
                    Text("تخطي (بدون إعلان)")
                }
            }
        }
    )
}

@Composable
fun FreePlayComplianceBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = EmeraldDeep
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldPrimary))
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(GoldBright.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "ألعاب مجانية 100% — بدون إيداع أو رهانات مالية",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Text(
                    text = "تُموّل المكافآت من ميزانية أرباح التطبيق وضمن سقف يومي معلن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun GameUnavailableNotice(reasonAr: String, onRetryOrBack: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = CoralAccent,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = reasonAr,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = onRetryOrBack) {
                Text("العودة")
            }
        }
    }
}

@Composable
fun RulesAndTermsDialog(
    title: String,
    bodyLines: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Star, contentDescription = null, tint = GoldRich) },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bodyLines.forEach { line ->
                    Text(text = "• $line", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("حسناً")
            }
        }
    )
}

@Composable
fun FloatingStatusBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = message != null) {
        if (message != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (isError) CoralAccent else EmeraldPrimary,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("إغلاق", color = Color.White)
                    }
                }
            }
        }
    }
}
