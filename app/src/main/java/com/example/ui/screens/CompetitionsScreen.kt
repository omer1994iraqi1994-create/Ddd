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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CompetitionEntity
import com.example.data.LeaderboardEntryEntity
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.GamingUiState

@Composable
fun CompetitionsScreen(
    uiState: GamingUiState,
    onClaimPrize: (String) -> Unit,
    onToggleVerificationDemo: (Boolean) -> Unit
) {
    val profile = uiState.profile
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "المسابقات والتحديات",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "جوائز محددة مسبقاً بمنافسة نزيهة ومنع للحسابات الوهمية",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Anti-fake account verification card
        item {
            if (profile != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.GppGood,
                            contentDescription = null,
                            tint = if (profile.isVerifiedAccount) SuccessGreen else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (profile.isVerifiedAccount) "الحساب موثق ومؤهل للمسابقات" else "الحساب غير موثق — المشاركة معلقة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تُمنع الحسابات الوهمية من دخول الجوائز واللعب.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = profile.isVerifiedAccount,
                            onCheckedChange = onToggleVerificationDemo,
                            modifier = Modifier.testTag("toggle_account_verified_switch")
                        )
                    }
                }
            }
        }

        // Active Competitions
        item {
            Text(
                text = "التحديات النشطة",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(uiState.competitions.size) { index ->
            val comp = uiState.competitions[index]
            CompetitionCard(
                comp = comp,
                onClaim = { onClaimPrize(comp.id) }
            )
        }

        // Leaderboard Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ترتيب أفضل اللاعبين",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        itemsIndexed(uiState.leaderboard, key = { _, item -> item.id }) { idx, entry ->
            LeaderboardRowCard(rank = idx + 1, entry = entry)
        }
    }
}

@Composable
private fun CompetitionCard(
    comp: CompetitionEntity,
    onClaim: () -> Unit
) {
    val isDaily = comp.periodType == "DAILY"
    val progress = (comp.currentProgress.toFloat() / comp.targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
    val canClaim = comp.isActive && !comp.isClaimed && comp.currentProgress >= comp.targetScore

    Card(
        modifier = Modifier.fillMaxWidth().testTag("competition_card_${comp.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isDaily) EmeraldPrimary.copy(alpha = 0.4f) else GoldRich.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDaily) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (isDaily) "تحدي يومي" else "تحدي أسبوعي",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(comp.endsAtLabel, style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = GoldRich,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(comp.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(comp.descriptionAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldRich.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${comp.prizePoolPoints} نقطة",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldRich,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = if (isDaily) EmeraldPrimary else GoldRich,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "التقدم: ${comp.currentProgress} / ${comp.targetScore} نقطة",
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "شروط المشاركة: ${comp.rulesAr}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onClaim,
                enabled = canClaim,
                colors = ButtonDefaults.buttonColors(containerColor = GoldRich),
                modifier = Modifier.fillMaxWidth().testTag("claim_comp_${comp.id}")
            ) {
                Text(
                    text = when {
                        comp.isClaimed -> "تم استلام الجائزة ✓"
                        canClaim -> "استلم جائزة التحدي (+${comp.prizePoolPoints} نقطة)"
                        else -> "أكمل النقاط المطلوبة للاستلام"
                    }
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntryEntity
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isCurrentUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (entry.isCurrentUser) BorderStroke(1.5.dp, EmeraldPrimary) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (rank <= 3) GoldRich.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (rank <= 3) GoldRich else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.playerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (entry.isVerified) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = "حساب موثق",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(entry.rankBadge, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "${entry.points} نقطة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
