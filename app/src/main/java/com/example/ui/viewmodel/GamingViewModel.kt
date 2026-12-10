package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArbahiDatabase
import com.example.data.CompetitionEntity
import com.example.data.GameConfigEntity
import com.example.data.GamingRepository
import com.example.data.LeaderboardEntryEntity
import com.example.data.RewardTransactionEntity
import com.example.data.WalletProfileEntity
import com.example.domain.AdWatchResult
import com.example.domain.CertifiedAdNetworkAdapter
import com.example.domain.DailyBoxTier
import com.example.domain.PlaySessionTicket
import com.example.domain.RewardSettlementEngine
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import com.example.domain.SpinWheelSegment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdPromptState(
    val gameId: String,
    val gameTitleAr: String,
    val bonusPoints: Int,
    val isShowingAd: Boolean = false,
    val secondsRemaining: Int = 0,
    val networkName: String = ""
)

data class GamingUiState(
    val isLoading: Boolean = true,
    val profile: WalletProfileEntity? = null,
    val games: List<GameConfigEntity> = emptyList(),
    val transactions: List<RewardTransactionEntity> = emptyList(),
    val competitions: List<CompetitionEntity> = emptyList(),
    val leaderboard: List<LeaderboardEntryEntity> = emptyList(),
    val totalPendingGamePoints: Int = 0,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false,
    val lastSettlement: SettlementOutcome? = null,
    val adPrompt: AdPromptState? = null
)

class GamingViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    val settlementEngine = RewardSettlementEngine()
    private val adAdapter = CertifiedAdNetworkAdapter()
    private val repository = GamingRepository(
        db = ArbahiDatabase.getInstance(application),
        settlementEngine = settlementEngine
    )

    private val _bannerMessage = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val _lastSettlement = MutableStateFlow<SettlementOutcome?>(null)
    private val _adPrompt = MutableStateFlow<AdPromptState?>(null)
    private val _isSeeded = MutableStateFlow(false)

    val uiState: StateFlow<GamingUiState> = combine(
        repository.walletProfile,
        repository.games,
        repository.transactions,
        repository.competitions,
        repository.leaderboard,
        _bannerMessage,
        _lastSettlement,
        _adPrompt,
        _isSeeded
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profile = values[0] as WalletProfileEntity?
        @Suppress("UNCHECKED_CAST")
        val games = values[1] as List<GameConfigEntity>
        @Suppress("UNCHECKED_CAST")
        val txs = values[2] as List<RewardTransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val comps = values[3] as List<CompetitionEntity>
        @Suppress("UNCHECKED_CAST")
        val board = values[4] as List<LeaderboardEntryEntity>
        @Suppress("UNCHECKED_CAST")
        val banner = values[5] as Pair<String, Boolean>?
        val settlement = values[6] as SettlementOutcome?
        val adPrompt = values[7] as AdPromptState?
        val seeded = values[8] as Boolean

        GamingUiState(
            isLoading = !seeded || profile == null,
            profile = profile,
            games = games,
            transactions = txs,
            competitions = comps,
            leaderboard = board,
            totalPendingGamePoints = games.sumOf { it.gamePointsBalance },
            bannerMessage = banner?.first,
            isErrorBanner = banner?.second == true,
            lastSettlement = settlement,
            adPrompt = adPrompt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GamingUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededAndResetDailyIfNeeded()
            _isSeeded.value = true
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun clearLastSettlement() {
        _lastSettlement.value = null
    }

    suspend fun startGameSession(gameId: String): SessionStartResult {
        return repository.startSession(gameId)
    }

    fun rollVerifiedWheelSegment(): SpinWheelSegment = settlementEngine.rollVerifiedWheelSegment()

    fun rollVerifiedDailyBox(streakDays: Int): Pair<DailyBoxTier, Int> =
        settlementEngine.rollVerifiedDailyBox(streakDays)

    fun submitGameResult(
        ticket: PlaySessionTicket,
        rawScore: Int,
        minDurationMs: Long,
        maxAllowedPoints: Int,
        detailLabel: String,
        offerOptionalAdAfterWin: Boolean = true
    ) {
        viewModelScope.launch {
            val outcome = repository.settleGameReward(
                ticket = ticket,
                rawScore = rawScore,
                minDurationMs = minDurationMs,
                maxAllowedPoints = maxAllowedPoints,
                detailLabel = detailLabel
            )
            _lastSettlement.value = outcome
            if (outcome is SettlementOutcome.Credited && offerOptionalAdAfterWin) {
                val game = uiState.value.games.find { it.gameId == ticket.gameId }
                if (game != null && game.adBonusPoints > 0 &&
                    game.todayPointsEarned < game.dailyEarnCap
                ) {
                    // Optional non-forced bonus ad prompt is shown smoothly inside the result card
                }
            }
        }
    }

    fun simulateAntiCheatRejection(gameId: String) {
        viewModelScope.launch {
            val start = repository.startSession(gameId)
            if (start is SessionStartResult.Approved) {
                // Intentionally submit impossible instant completion & inflated score to verify anti-cheat guard
                val outcome = repository.settleGameReward(
                    ticket = start.ticket,
                    rawScore = 99999,
                    minDurationMs = 5000L,
                    maxAllowedPoints = 300,
                    detailLabel = "اختبار فحص الحماية من التلاعب"
                )
                _lastSettlement.value = outcome
            } else if (start is SessionStartResult.Denied) {
                _bannerMessage.value = start.reasonAr to true
            }
        }
    }

    fun requestOptionalAdBonus(game: GameConfigEntity) {
        _adPrompt.value = AdPromptState(
            gameId = game.gameId,
            gameTitleAr = game.titleAr,
            bonusPoints = game.adBonusPoints,
            isShowingAd = false,
            networkName = adAdapter.certifiedNetworkName
        )
    }

    fun confirmWatchOptionalAd() {
        val prompt = _adPrompt.value ?: return
        viewModelScope.launch {
            _adPrompt.value = prompt.copy(isShowingAd = true, secondsRemaining = 3)
            when (val res = adAdapter.showOptionalRewardedAd(
                placementId = "rewarded_${prompt.gameId}",
                bonusPoints = prompt.bonusPoints,
                onProgress = { sec ->
                    _adPrompt.value = _adPrompt.value?.copy(secondsRemaining = sec)
                }
            )) {
                is AdWatchResult.RewardVerified -> {
                    val settled = repository.claimVerifiedAdBonus(prompt.gameId, res.receipt)
                    _adPrompt.value = null
                    when (settled) {
                        is SettlementOutcome.Credited -> _bannerMessage.value = settled.messageAr to false
                        is SettlementOutcome.Rejected -> _bannerMessage.value = settled.reasonAr to true
                    }
                }
                is AdWatchResult.SkippedByUser -> {
                    _adPrompt.value = null
                }
                is AdWatchResult.Failed -> {
                    _adPrompt.value = null
                    _bannerMessage.value = res.messageAr to true
                }
            }
        }
    }

    fun dismissOptionalAd() {
        _adPrompt.value = null
    }

    fun convertGamePoints(gameId: String, points: Int) {
        viewModelScope.launch {
            val res = repository.convertGamePointsToWallet(gameId, points)
            res.onSuccess { msg -> _bannerMessage.value = msg to false }
                .onFailure { err -> _bannerMessage.value = (err.message ?: "تعذر التحويل") to true }
        }
    }

    fun convertAllPoints() {
        viewModelScope.launch {
            val res = repository.convertAllGamesToWallet()
            res.onSuccess { msg -> _bannerMessage.value = msg to false }
                .onFailure { err -> _bannerMessage.value = (err.message ?: "تعذر التحويل") to true }
        }
    }

    fun claimCompetition(competitionId: String) {
        viewModelScope.launch {
            val res = repository.claimCompetitionPrize(competitionId)
            res.onSuccess { msg -> _bannerMessage.value = msg to false }
                .onFailure { err -> _bannerMessage.value = (err.message ?: "تعذر الاستلام") to true }
        }
    }

    // Admin actions
    fun adminUpdateGame(game: GameConfigEntity) {
        viewModelScope.launch {
            repository.adminUpdateGameConfig(game)
            _bannerMessage.value = "تم تحديث إعدادات «${game.titleAr}» بنجاح." to false
        }
    }

    fun adminToggleEmergencyStop(gameId: String, stop: Boolean, reason: String) {
        viewModelScope.launch {
            repository.adminEmergencyStop(gameId, stop, reason)
            _bannerMessage.value = if (stop) {
                "تم تفعيل الإيقاف الطارئ للعبة فوراً."
            } else {
                "تم استئناف تشغيل اللعبة بنجاح."
            } to false
        }
    }

    fun adminAddGame(
        titleAr: String,
        subtitleAr: String,
        rewardPointsBase: Int,
        maxDailyAttempts: Int,
        dailyEarnCap: Int
    ) {
        if (titleAr.isBlank()) {
            _bannerMessage.value = "يرجى كتابة اسم اللعبة الجديدة." to true
            return
        }
        viewModelScope.launch {
            repository.adminAddNewGame(
                titleAr = titleAr,
                subtitleAr = subtitleAr.ifBlank { "تحدي معرفي سريع بمكافآت يومية" },
                rewardPointsBase = rewardPointsBase,
                maxDailyAttempts = maxDailyAttempts,
                dailyEarnCap = dailyEarnCap
            )
            _bannerMessage.value = "تمت إضافة اللعبة الجديدة لقسم الألعاب!" to false
        }
    }

    fun adminSaveCompetition(comp: CompetitionEntity) {
        viewModelScope.launch {
            repository.adminSaveCompetition(comp)
            _bannerMessage.value = "تم حفظ المسابقة «${comp.titleAr}»." to false
        }
    }

    fun adminUpdateGlobalCapAndBudget(globalCap: Int, addBudgetRiyal: Int) {
        viewModelScope.launch {
            repository.adminUpdateGlobalCapAndBudget(globalCap, addBudgetRiyal)
            _bannerMessage.value = "تم تحديث السقف العام وميزانية المكافآت." to false
        }
    }

    fun toggleDemoAccountVerification(verified: Boolean) {
        viewModelScope.launch {
            repository.toggleAccountVerificationForDemo(verified)
            _bannerMessage.value = if (verified) {
                "تم توثيق الحساب بنجاح."
            } else {
                "تم تعيين الحساب كغير موثق (اختبار منع الحسابات الوهمية)."
            } to false
        }
    }
}
