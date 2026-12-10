package com.example.data

import androidx.room.withTransaction
import com.example.domain.AdVerificationReceipt
import com.example.domain.PlaySessionTicket
import com.example.domain.RewardSettlementEngine
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GamingRepository(
    private val db: ArbahiDatabase,
    private val settlementEngine: RewardSettlementEngine
) {
    val walletProfile: Flow<WalletProfileEntity?> = db.walletDao().observeProfile()
    val games: Flow<List<GameConfigEntity>> = db.gameConfigDao().observeGames()
    val transactions: Flow<List<RewardTransactionEntity>> = db.rewardTransactionDao().observeTransactions()
    val competitions: Flow<List<CompetitionEntity>> = db.competitionDao().observeCompetitions()
    val leaderboard: Flow<List<LeaderboardEntryEntity>> = db.leaderboardDao().observeLeaderboard()

    suspend fun ensureSeededAndResetDailyIfNeeded() {
        val today = settlementEngine.currentDayKey()
        db.withTransaction {
            val existingProfile = db.walletDao().getProfileOnce()
            if (existingProfile == null) {
                db.walletDao().upsertProfile(
                    WalletProfileEntity(
                        id = 1,
                        displayName = "محمد العلي",
                        isVerifiedAccount = true,
                        walletBalanceCents = 1500L,
                        globalDailyCapPoints = 1200,
                        todayEarnedPoints = 0,
                        lastResetDayKey = today,
                        loginStreakDays = 3,
                        lastDailyBoxDayKey = "",
                        rewardBudgetPoolCents = 500000L,
                        blockedCheatAttempts = 0
                    )
                )
            } else if (existingProfile.lastResetDayKey != today) {
                db.walletDao().upsertProfile(
                    existingProfile.copy(
                        todayEarnedPoints = 0,
                        lastResetDayKey = today
                    )
                )
            }

            val existingGames = db.gameConfigDao().getGamesOnce()
            if (existingGames.isEmpty()) {
                db.gameConfigDao().insertGames(defaultGames(today))
            } else {
                existingGames.filter { it.lastPlayedDayKey != today }.forEach { g ->
                    db.gameConfigDao().updateGame(
                        g.copy(todayAttemptsUsed = 0, todayPointsEarned = 0, lastPlayedDayKey = today)
                    )
                }
            }

            val existingCompetitions = db.competitionDao().getCompetitionsOnce()
            if (existingCompetitions.isEmpty()) {
                db.competitionDao().insertCompetitions(defaultCompetitions())
            }

            if (db.leaderboardDao().getById("user_me") == null) {
                db.leaderboardDao().insertEntries(defaultLeaderboard())
            }
        }
    }

    suspend fun startSession(gameId: String): SessionStartResult {
        ensureSeededAndResetDailyIfNeeded()
        val game = db.gameConfigDao().getGameById(gameId)
            ?: return SessionStartResult.Denied("اللعبة غير موجودة.")
        val profile = db.walletDao().getProfileOnce()
            ?: return SessionStartResult.Denied("ملف المستخدم غير مهيأ.")
        return settlementEngine.issueSession(game, profile)
    }

    suspend fun settleGameReward(
        ticket: PlaySessionTicket,
        rawScore: Int,
        minDurationMs: Long,
        maxAllowedPoints: Int,
        detailLabel: String
    ): SettlementOutcome {
        return db.withTransaction {
            val today = settlementEngine.currentDayKey()
            val game = db.gameConfigDao().getGameById(ticket.gameId)
                ?: return@withTransaction SettlementOutcome.Rejected(true, "اللعبة غير موجودة.")
            val profile = db.walletDao().getProfileOnce()
                ?: return@withTransaction SettlementOutcome.Rejected(true, "ملف اللاعب غير موجود.")

            val outcome = settlementEngine.validateAndComputeSettlement(
                ticket = ticket,
                game = game,
                profile = profile,
                rawScore = rawScore,
                minDurationMs = minDurationMs,
                maxAllowedPoints = maxAllowedPoints
            )

            when (outcome) {
                is SettlementOutcome.Credited -> {
                    val pts = outcome.awardedPoints
                    db.gameConfigDao().updateGame(
                        game.copy(
                            todayAttemptsUsed = game.todayAttemptsUsed + 1,
                            todayPointsEarned = game.todayPointsEarned + pts,
                            gamePointsBalance = game.gamePointsBalance + pts,
                            totalPlays = game.totalPlays + 1,
                            totalPointsDistributed = game.totalPointsDistributed + pts,
                            lastPlayedDayKey = today
                        )
                    )
                    db.walletDao().upsertProfile(
                        profile.copy(
                            todayEarnedPoints = profile.todayEarnedPoints + pts,
                            rewardBudgetPoolCents = (profile.rewardBudgetPoolCents - pts).coerceAtLeast(0L)
                        )
                    )
                    db.rewardTransactionDao().insertTransaction(
                        RewardTransactionEntity(
                            gameId = game.gameId,
                            gameTitleAr = game.titleAr,
                            type = "GAME_WIN",
                            pointsDelta = pts,
                            descriptionAr = detailLabel,
                            verificationHash = outcome.signatureHash,
                            status = "VERIFIED"
                        )
                    )
                    advanceCompetitionsAndLeaderboard(pts, profile.displayName)
                }

                is SettlementOutcome.Rejected -> {
                    if (outcome.isTamperSuspected) {
                        db.walletDao().upsertProfile(
                            profile.copy(blockedCheatAttempts = profile.blockedCheatAttempts + 1)
                        )
                        db.rewardTransactionDao().insertTransaction(
                            RewardTransactionEntity(
                                gameId = game.gameId,
                                gameTitleAr = game.titleAr,
                                type = "BLOCKED_CHEAT",
                                pointsDelta = 0,
                                descriptionAr = outcome.reasonAr,
                                verificationHash = settlementEngine.createIntegrityHash("${ticket.sessionId}:blocked"),
                                status = "REJECTED_CHEAT"
                            )
                        )
                    }
                }
            }
            outcome
        }
    }

    suspend fun claimVerifiedAdBonus(gameId: String, receipt: AdVerificationReceipt): SettlementOutcome {
        return db.withTransaction {
            val game = db.gameConfigDao().getGameById(gameId)
                ?: return@withTransaction SettlementOutcome.Rejected(false, "اللعبة غير موجودة.")
            val profile = db.walletDao().getProfileOnce()
                ?: return@withTransaction SettlementOutcome.Rejected(false, "ملف اللاعب غير موجود.")

            val gameRemaining = (game.dailyEarnCap - game.todayPointsEarned).coerceAtLeast(0)
            val globalRemaining = (profile.globalDailyCapPoints - profile.todayEarnedPoints).coerceAtLeast(0)
            val budgetCap = profile.rewardBudgetPoolCents.toInt().coerceAtLeast(0)
            val award = minOf(receipt.bonusPointsGranted, gameRemaining, globalRemaining, budgetCap)

            if (award <= 0) {
                return@withTransaction SettlementOutcome.Rejected(false, "تم بلوغ السقف اليومي للأرباح — لا يمكن تجاوز الحد المسموح.")
            }

            db.gameConfigDao().updateGame(
                game.copy(
                    todayPointsEarned = game.todayPointsEarned + award,
                    gamePointsBalance = game.gamePointsBalance + award,
                    totalPointsDistributed = game.totalPointsDistributed + award
                )
            )
            db.walletDao().upsertProfile(
                profile.copy(
                    todayEarnedPoints = profile.todayEarnedPoints + award,
                    rewardBudgetPoolCents = (profile.rewardBudgetPoolCents - award).coerceAtLeast(0L)
                )
            )
            db.rewardTransactionDao().insertTransaction(
                RewardTransactionEntity(
                    gameId = game.gameId,
                    gameTitleAr = game.titleAr,
                    type = "AD_BONUS",
                    pointsDelta = award,
                    descriptionAr = "مكافأة إعلان اختياري (${receipt.networkName})",
                    verificationHash = receipt.receiptToken,
                    status = "VERIFIED"
                )
            )
            advanceCompetitionsAndLeaderboard(award, profile.displayName)
            SettlementOutcome.Credited(
                awardedPoints = award,
                cappedByDailyLimit = award < receipt.bonusPointsGranted,
                signatureHash = receipt.receiptToken,
                messageAr = "تم تأكيد الإعلان من الشبكة وإضافة $award نقطة!"
            )
        }
    }

    suspend fun convertGamePointsToWallet(gameId: String, pointsToConvert: Int): Result<String> {
        if (pointsToConvert < 100 || pointsToConvert % 10 != 0) {
            return Result.failure(IllegalArgumentException("الحد الأدنى للتحويل هو 100 نقطة وبمضاعفات 10."))
        }
        return db.withTransaction {
            val game = db.gameConfigDao().getGameById(gameId)
                ?: return@withTransaction Result.failure(IllegalStateException("اللعبة غير موجودة."))
            val profile = db.walletDao().getProfileOnce()
                ?: return@withTransaction Result.failure(IllegalStateException("ملف المحفظة غير موجود."))
            if (game.gamePointsBalance < pointsToConvert) {
                return@withTransaction Result.failure(IllegalStateException("رصيد نقاط اللعبة غير كافٍ للتحويل."))
            }

            val walletCentsDelta = pointsToConvert.toLong() // 100 نقطة = 1.00 ر.س (100 هللة)
            db.gameConfigDao().updateGame(
                game.copy(gamePointsBalance = game.gamePointsBalance - pointsToConvert)
            )
            db.walletDao().upsertProfile(
                profile.copy(
                    walletBalanceCents = profile.walletBalanceCents + walletCentsDelta,
                    totalConvertedPoints = profile.totalConvertedPoints + pointsToConvert
                )
            )
            val hash = settlementEngine.createIntegrityHash("convert:$gameId:$pointsToConvert:${System.currentTimeMillis()}")
            db.rewardTransactionDao().insertTransaction(
                RewardTransactionEntity(
                    gameId = game.gameId,
                    gameTitleAr = game.titleAr,
                    type = "WALLET_CONVERT",
                    pointsDelta = -pointsToConvert,
                    walletDeltaCents = walletCentsDelta,
                    descriptionAr = "تحويل $pointsToConvert نقطة إلى رصيد المحفظة (+${String.format("%.2f", walletCentsDelta / 100.0)} ر.س)",
                    verificationHash = hash,
                    status = "VERIFIED"
                )
            )
            Result.success("تم تحويل $pointsToConvert نقطة بنجاح إلى رصيد المحفظة الداخلية.")
        }
    }

    suspend fun convertAllGamesToWallet(): Result<String> {
        return db.withTransaction {
            val gamesList = db.gameConfigDao().getGamesOnce()
            val profile = db.walletDao().getProfileOnce()
                ?: return@withTransaction Result.failure(IllegalStateException("ملف المحفظة غير موجود."))
            val convertibleTotal = gamesList.sumOf { it.gamePointsBalance }
            if (convertibleTotal < 100) {
                return@withTransaction Result.failure(IllegalStateException("يجب أن يكون إجمالي النقاط القابلة للتحويل 100 نقطة على الأقل."))
            }
            gamesList.filter { it.gamePointsBalance > 0 }.forEach { g ->
                db.gameConfigDao().updateGame(g.copy(gamePointsBalance = 0))
            }
            val walletDelta = convertibleTotal.toLong()
            db.walletDao().upsertProfile(
                profile.copy(
                    walletBalanceCents = profile.walletBalanceCents + walletDelta,
                    totalConvertedPoints = profile.totalConvertedPoints + convertibleTotal
                )
            )
            val hash = settlementEngine.createIntegrityHash("convertAll:$convertibleTotal:${System.currentTimeMillis()}")
            db.rewardTransactionDao().insertTransaction(
                RewardTransactionEntity(
                    gameId = "all_games",
                    gameTitleAr = "جميع الألعاب",
                    type = "WALLET_CONVERT",
                    pointsDelta = -convertibleTotal,
                    walletDeltaCents = walletDelta,
                    descriptionAr = "تحويل مجمع ($convertibleTotal نقطة) إلى المحفظة (+${String.format("%.2f", walletDelta / 100.0)} ر.س)",
                    verificationHash = hash,
                    status = "VERIFIED"
                )
            )
            Result.success("تم تحويل $convertibleTotal نقطة من كافة الألعاب إلى المحفظة!")
        }
    }

    suspend fun claimCompetitionPrize(competitionId: String): Result<String> {
        return db.withTransaction {
            val comp = db.competitionDao().getCompetitionsOnce().find { it.id == competitionId }
                ?: return@withTransaction Result.failure(IllegalStateException("المسابقة غير موجودة."))
            val profile = db.walletDao().getProfileOnce()
                ?: return@withTransaction Result.failure(IllegalStateException("ملف اللاعب غير موجود."))
            if (!profile.isVerifiedAccount) {
                return@withTransaction Result.failure(IllegalStateException("الحساب غير موثق."))
            }
            if (!comp.isActive || comp.isClaimed || comp.currentProgress < comp.targetScore) {
                return@withTransaction Result.failure(IllegalStateException("لم تكتمل شروط استلام الجائزة بعد."))
            }
            val gamesList = db.gameConfigDao().getGamesOnce()
            val targetGame = gamesList.firstOrNull() ?: return@withTransaction Result.failure(IllegalStateException("لا توجد ألعاب."))

            val prize = comp.prizePoolPoints.coerceAtMost(profile.rewardBudgetPoolCents.toInt().coerceAtLeast(0))
            db.competitionDao().upsertCompetition(comp.copy(isClaimed = true))
            db.gameConfigDao().updateGame(
                targetGame.copy(
                    gamePointsBalance = targetGame.gamePointsBalance + prize,
                    totalPointsDistributed = targetGame.totalPointsDistributed + prize
                )
            )
            db.walletDao().upsertProfile(
                profile.copy(rewardBudgetPoolCents = (profile.rewardBudgetPoolCents - prize).coerceAtLeast(0L))
            )
            db.rewardTransactionDao().insertTransaction(
                RewardTransactionEntity(
                    gameId = targetGame.gameId,
                    gameTitleAr = comp.titleAr,
                    type = "COMPETITION_PRIZE",
                    pointsDelta = prize,
                    descriptionAr = "جائزة مسابقة: ${comp.titleAr}",
                    verificationHash = settlementEngine.createIntegrityHash("comp:$competitionId:$prize"),
                    status = "VERIFIED"
                )
            )
            advanceCompetitionsAndLeaderboard(prize, profile.displayName)
            Result.success("تم استلام جائزة المسابقة (+$prize نقطة) بنجاح!")
        }
    }

    // Admin actions
    suspend fun adminUpdateGameConfig(updated: GameConfigEntity) {
        db.gameConfigDao().upsertGame(updated)
    }

    suspend fun adminEmergencyStop(gameId: String, stop: Boolean, reason: String) {
        val game = db.gameConfigDao().getGameById(gameId) ?: return
        db.gameConfigDao().updateGame(
            game.copy(
                isEmergencyStopped = stop,
                emergencyReason = if (stop) reason.ifBlank { "إيقاف طارئ من الإدارة عند رصد خلل فني." } else ""
            )
        )
    }

    suspend fun adminAddNewGame(
        titleAr: String,
        subtitleAr: String,
        rewardPointsBase: Int,
        maxDailyAttempts: Int,
        dailyEarnCap: Int
    ) {
        val today = settlementEngine.currentDayKey()
        val count = db.gameConfigDao().getGamesOnce().size
        val newGame = GameConfigEntity(
            gameId = "custom_${System.currentTimeMillis()}",
            typeKey = "CUSTOM_TRIVIA",
            titleAr = titleAr.trim(),
            subtitleAr = subtitleAr.trim(),
            rulesAr = "أجب عن تحدي السرعة الثقافي المضاف من الإدارة لجمع النقاط ضمن السقف اليومي.",
            isEnabled = true,
            isEmergencyStopped = false,
            rewardPointsBase = rewardPointsBase.coerceIn(10, 500),
            maxDailyAttempts = maxDailyAttempts.coerceIn(1, 20),
            dailyEarnCap = dailyEarnCap.coerceIn(20, 1000),
            adBonusPoints = 20,
            lastPlayedDayKey = today,
            accentStyle = "VIOLET",
            sortOrder = count + 1
        )
        db.gameConfigDao().upsertGame(newGame)
    }

    suspend fun adminSaveCompetition(competition: CompetitionEntity) {
        db.competitionDao().upsertCompetition(competition)
    }

    suspend fun adminUpdateGlobalCapAndBudget(globalCap: Int, addBudgetRiyal: Int) {
        val profile = db.walletDao().getProfileOnce() ?: return
        db.walletDao().upsertProfile(
            profile.copy(
                globalDailyCapPoints = globalCap.coerceIn(100, 5000),
                rewardBudgetPoolCents = profile.rewardBudgetPoolCents + (addBudgetRiyal * 100L)
            )
        )
    }

    suspend fun toggleAccountVerificationForDemo(verified: Boolean) {
        val profile = db.walletDao().getProfileOnce() ?: return
        db.walletDao().upsertProfile(profile.copy(isVerifiedAccount = verified))
        val userEntry = db.leaderboardDao().getById("user_me")
        if (userEntry != null) {
            db.leaderboardDao().upsertEntry(userEntry.copy(isVerified = verified))
        }
    }

    private suspend fun advanceCompetitionsAndLeaderboard(earnedPoints: Int, playerName: String) {
        val comps = db.competitionDao().getCompetitionsOnce()
        comps.filter { it.isActive && !it.isClaimed }.forEach { comp ->
            db.competitionDao().upsertCompetition(
                comp.copy(currentProgress = (comp.currentProgress + earnedPoints).coerceAtMost(comp.targetScore))
            )
        }
        val me = db.leaderboardDao().getById("user_me")
        if (me != null) {
            db.leaderboardDao().upsertEntry(
                me.copy(playerName = playerName, points = me.points + earnedPoints)
            )
        }
    }

    private fun defaultGames(today: String): List<GameConfigEntity> = listOf(
        GameConfigEntity(
            gameId = "spin_wheel",
            typeKey = "SPIN_WHEEL",
            titleAr = "عجلة الحظ",
            subtitleAr = "دوّر العجلة يومياً واجمع النقاط بجوائز مضمونة",
            rulesAr = "نتيجة التدوير تُحدد داخل محرك التحقق باحتمالات معلنة ومحاولة يومية محددة.",
            rewardPointsBase = 50,
            maxDailyAttempts = 3,
            dailyEarnCap = 300,
            gamePointsBalance = 140,
            adBonusPoints = 30,
            lastPlayedDayKey = today,
            accentStyle = "GOLD",
            sortOrder = 1
        ),
        GameConfigEntity(
            gameId = "quiz_intel",
            typeKey = "QUIZ",
            titleAr = "الأسئلة والذكاء",
            subtitleAr = "اختبر ثقافتك العامة في 3 مستويات صعوبة",
            rulesAr = "اختر مستوى الصعوبة وأجب عن 5 أسئلة ثقافية وعلمية ضمن المهلة.",
            rewardPointsBase = 40,
            maxDailyAttempts = 5,
            dailyEarnCap = 350,
            gamePointsBalance = 120,
            adBonusPoints = 25,
            lastPlayedDayKey = today,
            accentStyle = "EMERALD",
            sortOrder = 2
        ),
        GameConfigEntity(
            gameId = "memory_match",
            typeKey = "MEMORY",
            titleAr = "لعبة الذاكرة",
            subtitleAr = "طابق البطاقات المتشابهة بأقل عدد حركات",
            rulesAr = "مستويات متعددة (3×4 و 4×4). كلما قلّت الحركات زادت مكافأتك.",
            rewardPointsBase = 45,
            maxDailyAttempts = 4,
            dailyEarnCap = 280,
            gamePointsBalance = 85,
            adBonusPoints = 25,
            lastPlayedDayKey = today,
            accentStyle = "SAPPHIRE",
            sortOrder = 3
        ),
        GameConfigEntity(
            gameId = "number_puzzle",
            typeKey = "NUMBER_PUZZLE",
            titleAr = "لغز الأرقام",
            subtitleAr = "رتّب المربعات الرقمية تصاعدياً لحل اللغز",
            rulesAr = "حرّك الأرقام إلى الخانة الفارغة لترتيبها من 1 إلى 8 أو 15.",
            rewardPointsBase = 60,
            maxDailyAttempts = 4,
            dailyEarnCap = 300,
            gamePointsBalance = 60,
            adBonusPoints = 30,
            lastPlayedDayKey = today,
            accentStyle = "VIOLET",
            sortOrder = 4
        ),
        GameConfigEntity(
            gameId = "speed_challenge",
            typeKey = "SPEED",
            titleAr = "تحدي السرعة",
            subtitleAr = "اختبار سرعة البديهة والتركيز البصري خلال 20 ثانية",
            rulesAr = "طابق لون الكلمة الفعلي وليس معناها بأقصى سرعة ودقة.",
            rewardPointsBase = 50,
            maxDailyAttempts = 5,
            dailyEarnCap = 300,
            gamePointsBalance = 95,
            adBonusPoints = 20,
            lastPlayedDayKey = today,
            accentStyle = "CORAL",
            sortOrder = 5
        ),
        GameConfigEntity(
            gameId = "daily_luck",
            typeKey = "DAILY_LUCK",
            titleAr = "صندوق الحظ اليومي",
            subtitleAr = "افتح صندوق تسجيل الدخول باحتمالات شفافة ومعلنة",
            rulesAr = "مكافأة يومية مجانية تزداد مع سلسلة أيام الدخول المتتالية.",
            rewardPointsBase = 50,
            maxDailyAttempts = 1,
            dailyEarnCap = 285,
            gamePointsBalance = 75,
            adBonusPoints = 25,
            lastPlayedDayKey = today,
            accentStyle = "GOLD",
            sortOrder = 6
        )
    )

    private fun defaultCompetitions(): List<CompetitionEntity> = listOf(
        CompetitionEntity(
            id = "daily_sprint",
            titleAr = "التحدي اليومي السريع",
            descriptionAr = "اجمع 150 نقطة من أي ألعاب اليوم للفوز بصندوق النخبة",
            periodType = "DAILY",
            prizePoolPoints = 120,
            targetScore = 150,
            currentProgress = 65,
            minGamesRequired = 2,
            isActive = true,
            isClaimed = false,
            rulesAr = "المشاركة مجانية للحسابات الموثقة فقط. يتم فحص الجلسات ومنع أي تكرار آلي.",
            endsAtLabel = "ينتهي خلال 14 ساعة"
        ),
        CompetitionEntity(
            id = "weekly_champions",
            titleAr = "بطولة أرباحي الأسبوعية",
            descriptionAr = "حقّق 600 نقطة خلال الأسبوع لدخول سحب الجوائز الكبرى",
            periodType = "WEEKLY",
            prizePoolPoints = 450,
            targetScore = 600,
            currentProgress = 290,
            minGamesRequired = 5,
            isActive = true,
            isClaimed = false,
            rulesAr = "تُحتسب النقاط الصالحة فقط. الحسابات الوهمية أو المتلاعبة تُستبعد تلقائياً.",
            endsAtLabel = "متبقي 4 أيام"
        )
    )

    private fun defaultLeaderboard(): List<LeaderboardEntryEntity> = listOf(
        LeaderboardEntryEntity("p1", "سارة المنصور", 1840, isVerified = true, rankBadge = "المركز الأول 🥇"),
        LeaderboardEntryEntity("p2", "خالد الدوسري", 1520, isVerified = true, rankBadge = "المركز الثاني 🥈"),
        LeaderboardEntryEntity("p3", "نورة الحربي", 1290, isVerified = true, rankBadge = "المركز الثالث 🥉"),
        LeaderboardEntryEntity("user_me", "محمد العلي (أنت)", 575, isVerified = true, isCurrentUser = true, rankBadge = "حساب موثق ✓"),
        LeaderboardEntryEntity("p5", "عمر الشهري", 490, isVerified = true, rankBadge = "لاعب موثق")
    )
}
