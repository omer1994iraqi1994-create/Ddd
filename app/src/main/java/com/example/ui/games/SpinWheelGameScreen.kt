package com.example.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.GameConfigEntity
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import com.example.ui.components.GameTopHeader
import com.example.ui.components.RulesAndTermsDialog
import com.example.ui.components.SettlementResultCard
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SapphireAccent
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.GamingViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpinWheelGameScreen(
    game: GameConfigEntity?,
    lastSettlement: SettlementOutcome?,
    viewModel: GamingViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val segments = viewModel.settlementEngine.wheelSegments
    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var denialMessage by remember { mutableStateOf<String?>(null) }
    var showRules by remember { mutableStateOf(false) }
    var lastWonLabel by remember { mutableStateOf<String?>(null) }

    val sliceColors = listOf(
        EmeraldPrimary,
        GoldRich,
        SapphireAccent,
        EmeraldDeep,
        VioletAccent,
        GoldBright,
        CoralAccent,
        Color(0xFF0D9488)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        GameTopHeader(
            title = game?.titleAr ?: "عجلة الحظ",
            subtitle = "النتيجة تُحدد داخل محرك التحقق لمنع التلاعب",
            game = game,
            onBack = {
                viewModel.clearLastSettlement()
                onBack()
            },
            onShowRules = { showRules = true }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (denialMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = denialMessage ?: "",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Wheel + Top Pointer
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val sweep = 360f / segments.size
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer golden rim
                    drawCircle(
                        color = GoldBright,
                        radius = radius + 12f,
                        center = center
                    )

                    rotate(degrees = wheelRotation.value, pivot = center) {
                        segments.forEachIndexed { idx, _ ->
                            val startAngle = -90f + idx * sweep
                            drawArc(
                                color = sliceColors[idx % sliceColors.size],
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2f, radius * 2f)
                            )
                            val rad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                            val dotCenter = Offset(
                                x = center.x + (radius * 0.65f * cos(rad)).toFloat(),
                                y = center.y + (radius * 0.65f * sin(rad)).toFloat()
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = 9f,
                                center = dotCenter
                            )
                        }
                    }

                    // Center Hub
                    drawCircle(color = Color.White, radius = radius * 0.19f, center = center)
                    drawCircle(color = GoldRich, radius = radius * 0.13f, center = center)

                    // Top Fixed Pointer Triangle
                    val pointerPath = Path().apply {
                        moveTo(center.x, 28f)
                        lineTo(center.x - 20f, -6f)
                        lineTo(center.x + 20f, -6f)
                        close()
                    }
                    drawPath(pointerPath, color = CoralAccent)
                }
            }

            if (lastWonLabel != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "نتيجة الدورة المعتمدة: $lastWonLabel",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (isSpinning || game == null) return@Button
                    denialMessage = null
                    viewModel.clearLastSettlement()
                    scope.launch {
                        when (val session = viewModel.startGameSession(game.gameId)) {
                            is SessionStartResult.Denied -> {
                                denialMessage = session.reasonAr
                            }
                            is SessionStartResult.Approved -> {
                                isSpinning = true
                                // Verified outcome rolled BEFORE animating wheel
                                val targetSegment = viewModel.rollVerifiedWheelSegment()
                                val sweep = 360f / segments.size
                                val segmentCenterOffset = -(targetSegment.index * sweep + sweep / 2f)
                                val currentMod = wheelRotation.value % 360f
                                val fullTurns = 360f * 5f
                                val targetAngle = wheelRotation.value - currentMod + fullTurns + segmentCenterOffset
                                wheelRotation.animateTo(
                                    targetValue = targetAngle,
                                    animationSpec = tween(durationMillis = 2700, easing = FastOutSlowInEasing)
                                )
                                lastWonLabel = targetSegment.labelAr
                                isSpinning = false
                                viewModel.submitGameResult(
                                    ticket = session.ticket,
                                    rawScore = targetSegment.points,
                                    minDurationMs = 1500L,
                                    maxAllowedPoints = 200,
                                    detailLabel = "عجلة الحظ: فوز بـ ${targetSegment.labelAr}"
                                )
                            }
                        }
                    }
                },
                enabled = !isSpinning && game != null,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("spin_wheel_button")
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSpinning) "جارٍ تدوير العجلة..." else "تدوير العجلة الآن",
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

            // Transparent prize & probability legend
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "جدول الجوائز والاحتمالات المعلنة",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    segments.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { seg ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(sliceColors[seg.index % sliceColors.size])
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = seg.labelAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${seg.probabilityPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (game != null) {
                OutlinedButton(
                    onClick = { viewModel.simulateAntiCheatRejection(game.gameId) },
                    modifier = Modifier.fillMaxWidth().testTag("test_anti_cheat_button")
                ) {
                    Text(
                        text = "اختبار حماية الغش (محاكاة إرسال نتيجة فورية مزورة)",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    if (showRules) {
        RulesAndTermsDialog(
            title = "شروط عجلة الحظ",
            bodyLines = listOf(
                "اللعبة مجانية تماماً ولا تتطلب أي إيداع أو رهان مالي.",
                "تُحسب النتيجة مسبقاً داخل محرك التحقق بتوقيع فريد ولا يمكن تعديلها من الواجهة.",
                "الحد اليومي للمحاولات محدد من الإدارة ويُقفل تلقائياً عند استهلاكه."
            ),
            onDismiss = { showRules = false }
        )
    }
}
