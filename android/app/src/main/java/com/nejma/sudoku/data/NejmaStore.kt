package com.nejma.sudoku.data

import android.content.Context
import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.KillerCage
import com.nejma.sudoku.engine.LessonMasteryState
import com.nejma.sudoku.engine.SudokuPuzzle
import com.nejma.sudoku.engine.Technique
import com.nejma.sudoku.ui.components.TileStyleId
import com.nejma.sudoku.ui.theme.ThemeMode
import com.nejma.sudoku.ui.theme.ThemePrizeId
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

/**
 * On-device JSON persistence store (Android equivalent of localStorage).
 * Saves settings, profile stats, Wall tiles, Academy progress, and active games locally.
 */
class NejmaStore(context: Context) {
    private val prefs = context.getSharedPreferences("nejma_storage_v1", Context.MODE_PRIVATE)
    private var historyCache: MutableList<GameHistoryEntry>? = null
    /** Bumped on every history change so an older queued write can never overwrite a newer one. */
    private var historyGeneration = 0L

    /** Keeps the first unreadable copy of a value, so a later save cannot destroy it for good. */
    private fun keepDamagedCopy(key: String, raw: String) {
        val copyKey = "${key}_damaged_copy"
        if (prefs.getString(copyKey, null) == null) prefs.edit().putString(copyKey, raw).apply()
    }

    /**
     * Writes history off the caller's thread; [flush] writes it before returning.
     * Call only while holding the lock on this store.
     */
    private fun persistHistory(list: List<GameHistoryEntry>, flush: Boolean) {
        val generation = ++historyGeneration
        val snapshot = list.toList()
        fun serialize(): String {
            val arr = JSONArray()
            snapshot.forEach { arr.put(serializeGameHistoryEntry(it)) }
            return arr.toString()
        }
        if (flush) {
            prefs.edit().putString(KEY_GAME_HISTORY, serialize()).commit()
            return
        }
        historyWriter.execute {
            if (synchronized(this) { generation != historyGeneration }) return@execute
            val json = serialize()
            synchronized(this) {
                if (generation == historyGeneration) prefs.edit().putString(KEY_GAME_HISTORY, json).apply()
            }
        }
    }

    fun loadSettings(): NejmaSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return NejmaSettings()
        return runCatching {
            val j = JSONObject(raw)
            NejmaSettings(
                themeMode = enumOrDefault(j.optString("themeMode"), ThemeMode.SYSTEM),
                highContrast = j.optBoolean("highContrast", false),
                decorativeFrame = if (j.has("decorativeFrame")) {
                    j.optBoolean("decorativeFrame", true)
                } else {
                    !j.optBoolean("plainBoard", false)
                },
                notesBehavior = enumOrDefault(j.optString("notesBehavior"), NotesBehavior.AUTO_CLEAR),
                fillCandidatesMode = enumOrDefault(j.optString("fillCandidatesMode"), FillCandidatesMode.POSSIBLE_ONLY),
                inputMethod = enumOrDefault(j.optString("inputMethod"), InputMethod.CELL_FIRST),
                hapticsEnabled = j.optBoolean("hapticsEnabled", true),
                soundEnabled = j.optBoolean("soundEnabled", true),
                hideTimer = j.optBoolean("hideTimer", false),
                limitMistakes = j.optBoolean("limitMistakes", true),
                allowHints = j.optBoolean("allowHints", true),
                reducedMotionOverride = j.optBoolean("reducedMotionOverride", false),
                highlightFilledMatches = j.optBoolean("highlightFilledMatches", true),
                fullScreen = j.optBoolean("fullScreen", true),
                digitStyle = enumOrDefault(j.optString("digitStyle"), DigitStyle.LATIN),
                activePrizeTheme = enumOrDefault(j.optString("activePrizeTheme"), ThemePrizeId.CLASSIC),
                activeTileStyle = enumOrDefault(j.optString("activeTileStyle"), TileStyleId.KHATAM),
                surpriseModes = jsonArrayToSet(j.optJSONArray("surpriseModes"))
                    .mapNotNull { runCatching { GameMode.valueOf(it) }.getOrNull() }
                    .toSet()
                    .ifEmpty { GameMode.entries.toSet() },
                surpriseLevels = jsonArrayToSet(j.optJSONArray("surpriseLevels"))
                    .mapNotNull { runCatching { Difficulty.valueOf(it) }.getOrNull() }
                    .toSet()
                    .ifEmpty { Difficulty.entries.toSet() }
            )
        }.getOrDefault(NejmaSettings())
    }

    fun saveSettings(s: NejmaSettings) {
        val j = JSONObject()
            .put("themeMode", s.themeMode.name)
            .put("highContrast", s.highContrast)
            .put("decorativeFrame", s.decorativeFrame)
            .put("notesBehavior", s.notesBehavior.name)
            .put("fillCandidatesMode", s.fillCandidatesMode.name)
            .put("inputMethod", s.inputMethod.name)
            .put("hapticsEnabled", s.hapticsEnabled)
            .put("soundEnabled", s.soundEnabled)
            .put("hideTimer", s.hideTimer)
            .put("limitMistakes", s.limitMistakes)
            .put("allowHints", s.allowHints)
            .put("reducedMotionOverride", s.reducedMotionOverride)
            .put("highlightFilledMatches", s.highlightFilledMatches)
            .put("fullScreen", s.fullScreen)
            .put("digitStyle", s.digitStyle.name)
            .put("activePrizeTheme", s.activePrizeTheme.name)
            .put("activeTileStyle", s.activeTileStyle.name)
            .put("surpriseModes", JSONArray(s.surpriseModes.map { it.name }))
            .put("surpriseLevels", JSONArray(s.surpriseLevels.map { it.name }))
        prefs.edit().putString(KEY_SETTINGS, j.toString()).apply()
    }

    fun loadProfile(): NejmaProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return NejmaProfile()
        return runCatching {
            val j = JSONObject(raw)
            val wallMap = mutableMapOf<String, WallTileEntry>()
            val wallObj = j.optJSONObject("wallTiles")
            wallObj?.keys()?.forEach { key ->
                val e = wallObj.optJSONObject(key)
                if (e == null) {
                    keepDamagedCopy(KEY_PROFILE, raw)
                    return@forEach
                }
                wallMap[key] = WallTileEntry(
                    dateKey = key,
                    mode = enumOrDefault(e.optString("mode"), GameMode.REGULAR),
                    isLate = e.optBoolean("isLate", false),
                    elapsedSeconds = e.optLong("elapsedSeconds", 0L),
                    pointsEarned = e.optInt("pointsEarned", 0),
                    mistakes = e.optInt("mistakes", 0)
                )
            }
            val lessons = jsonArrayToSet(j.optJSONArray("completedLessonIds"))
            val lessonStatesMap = mutableMapOf<String, LessonMasteryState>()
            val lsObj = j.optJSONObject("lessonStates")
            if (lsObj != null) {
                lsObj.keys().forEach { key ->
                    val st = enumOrDefault(lsObj.optString(key), LessonMasteryState.NONE)
                    if (st != LessonMasteryState.NONE) lessonStatesMap[key] = st
                }
            } else {
                // Backward-compatible migration: existing completed lessons become MASTERED
                lessons.forEach { lessonStatesMap[it] = LessonMasteryState.MASTERED }
            }
            val rewardedLessons = jsonArrayToSet(j.optJSONArray("rewardedLessonIds")) + lessons
            val themes = jsonArrayToSet(j.optJSONArray("unlockedThemeIds"))
                .mapNotNull { runCatching { ThemePrizeId.valueOf(it) }.getOrNull() }
                .toSet() + ThemePrizeId.CLASSIC
            val styles = jsonArrayToSet(j.optJSONArray("unlockedTileStyleIds"))
                .mapNotNull { runCatching { TileStyleId.valueOf(it) }.getOrNull() }
                .toSet() + TileStyleId.KHATAM
            val achievements = jsonArrayToSet(j.optJSONArray("unlockedAchievementIds"))
            val bestReg = if (j.has("bestRegularSeconds") && !j.isNull("bestRegularSeconds")) j.optLong("bestRegularSeconds", 0L).takeIf { it > 0L } else null
            val bestKil = if (j.has("bestKillerSeconds") && !j.isNull("bestKillerSeconds")) j.optLong("bestKillerSeconds", 0L).takeIf { it > 0L } else null

            val loadedPoints = j.optInt("points", 0)
            val loadedLifetime = if (j.has("lifetimePoints")) {
                maxOf(j.optInt("lifetimePoints", loadedPoints), loadedPoints)
            } else {
                loadedPoints
            }
            val hadStoredUnlocked = j.has("unlockedWallTileCount")
            val loadedUnlockedTiles = if (hadStoredUnlocked) {
                j.optInt("unlockedWallTileCount", 0)
            } else {
                NejmaProgressionConstants.oldUnlockedWallTileCount(loadedLifetime)
            }
            val effectiveUnlockedTiles = maxOf(
                loadedUnlockedTiles,
                NejmaProgressionConstants.unlockedWallTileCount(loadedLifetime)
            ).coerceIn(0, NejmaProgressionConstants.WALL_TILE_COUNT)
            if (!hadStoredUnlocked) {
                j.put("unlockedWallTileCount", effectiveUnlockedTiles)
                prefs.edit().putString(KEY_PROFILE, j.toString()).apply()
            }
            NejmaProfile(
                points = loadedPoints,
                lifetimePoints = loadedLifetime,
                unlockedWallTileCount = effectiveUnlockedTiles,
                totalSolved = j.optInt("totalSolved", 0),
                regularSolved = j.optInt("regularSolved", 0),
                killerSolved = j.optInt("killerSolved", 0),
                legendarySolved = j.optInt("legendarySolved", 0),
                legendaryNoHintSolved = j.optInt("legendaryNoHintSolved", 0),
                perfectSolved = j.optInt("perfectSolved", 0),
                noHintSolved = j.optInt("noHintSolved", 0),
                fastSolvedCount = j.optInt("fastSolvedCount", 0),
                currentStreak = j.optInt("currentStreak", 0),
                bestStreak = j.optInt("bestStreak", 0),
                lastDailyDateKey = j.optString("lastDailyDateKey", "").ifBlank { null },
                wallTiles = wallMap,
                completedLessonIds = lessons,
                lessonStates = lessonStatesMap,
                rewardedLessonIds = rewardedLessons,
                unlockedThemeIds = themes,
                unlockedTileStyleIds = styles,
                unlockedAchievementIds = achievements,
                importedCount = j.optInt("importedCount", 0),
                exportedCount = j.optInt("exportedCount", 0),
                hintsUsedTotal = j.optInt("hintsUsedTotal", 0),
                killerCombosOpened = j.optInt("killerCombosOpened", 0),
                bestRegularSeconds = bestReg,
                bestKillerSeconds = bestKil,
                revealedDailyDateKeys = jsonArrayToSet(j.optJSONArray("revealedDailyDateKeys"))
            )
        }.getOrElse {
            keepDamagedCopy(KEY_PROFILE, raw)
            NejmaProfile()
        }
    }

    fun saveProfile(p: NejmaProfile) {
        val wallObj = JSONObject()
        p.wallTiles.forEach { (k, v) ->
            wallObj.put(
                k,
                JSONObject()
                    .put("mode", v.mode.name)
                    .put("isLate", v.isLate)
                    .put("elapsedSeconds", v.elapsedSeconds)
                    .put("pointsEarned", v.pointsEarned)
                    .put("mistakes", v.mistakes)
            )
        }
        val lessonStatesObj = JSONObject()
        p.lessonStates.forEach { (k, v) ->
            if (v != LessonMasteryState.NONE) lessonStatesObj.put(k, v.name)
        }
        val persistedUnlocked = runCatching {
            val raw = prefs.getString(KEY_PROFILE, null)
            if (raw.isNullOrBlank()) 0 else JSONObject(raw).optInt("unlockedWallTileCount", 0)
        }.getOrDefault(0)
        val monotonicUnlocked = maxOf(
            persistedUnlocked,
            p.unlockedWallTileCount,
            NejmaProgressionConstants.unlockedWallTileCount(p.lifetimePoints)
        ).coerceIn(0, NejmaProgressionConstants.WALL_TILE_COUNT)
        val j = JSONObject()
            .put("points", p.points)
            .put("lifetimePoints", p.lifetimePoints)
            .put("unlockedWallTileCount", monotonicUnlocked)
            .put("totalSolved", p.totalSolved)
            .put("regularSolved", p.regularSolved)
            .put("killerSolved", p.killerSolved)
            .put("legendarySolved", p.legendarySolved)
            .put("legendaryNoHintSolved", p.legendaryNoHintSolved)
            .put("perfectSolved", p.perfectSolved)
            .put("noHintSolved", p.noHintSolved)
            .put("fastSolvedCount", p.fastSolvedCount)
            .put("currentStreak", p.currentStreak)
            .put("bestStreak", p.bestStreak)
            .put("lastDailyDateKey", p.lastDailyDateKey ?: "")
            .put("wallTiles", wallObj)
            .put("completedLessonIds", JSONArray(p.completedLessonIds.toList()))
            .put("lessonStates", lessonStatesObj)
            .put("rewardedLessonIds", JSONArray(p.rewardedLessonIds.toList()))
            .put("unlockedThemeIds", JSONArray(p.unlockedThemeIds.map { it.name }))
            .put("unlockedTileStyleIds", JSONArray(p.unlockedTileStyleIds.map { it.name }))
            .put("unlockedAchievementIds", JSONArray(p.unlockedAchievementIds.toList()))
            .put("importedCount", p.importedCount)
            .put("exportedCount", p.exportedCount)
            .put("hintsUsedTotal", p.hintsUsedTotal)
            .put("killerCombosOpened", p.killerCombosOpened)
            .put("revealedDailyDateKeys", JSONArray(p.revealedDailyDateKeys.toList()))
        if (p.bestRegularSeconds != null) j.put("bestRegularSeconds", p.bestRegularSeconds)
        if (p.bestKillerSeconds != null) j.put("bestKillerSeconds", p.bestKillerSeconds)
        prefs.edit().putString(KEY_PROFILE, j.toString()).apply()
    }

    fun saveActiveGame(game: SavedGame?) {
        if (game == null) {
            prefs.edit().remove(KEY_ACTIVE_GAME).apply()
            return
        }
        prefs.edit().putString(KEY_ACTIVE_GAME, serializeSavedGame(game).toString()).apply()
    }

    fun loadActiveGame(): SavedGame? {
        val raw = prefs.getString(KEY_ACTIVE_GAME, null) ?: return null
        return runCatching { deserializeSavedGame(JSONObject(raw)) }.getOrNull()
    }

    fun saveDailyGame(dateKey: String, game: SavedGame) {
        prefs.edit().putString("${KEY_DAILY_PREFIX}$dateKey", serializeSavedGame(game).toString()).apply()
    }

    fun loadDailyGame(dateKey: String): SavedGame? {
        val raw = prefs.getString("${KEY_DAILY_PREFIX}$dateKey", null) ?: return null
        return runCatching { deserializeSavedGame(JSONObject(raw)) }.getOrNull()
    }

    fun clearDailyGame(dateKey: String) {
        prefs.edit().remove("${KEY_DAILY_PREFIX}$dateKey").apply()
    }

    /** Pre-generated puzzles waiting to be played. The key changes whenever level rules change. */
    fun saveReadyPuzzles(puzzles: List<SudokuPuzzle>) {
        val arr = JSONArray()
        puzzles.forEach { arr.put(serializePuzzle(it)) }
        prefs.edit().putString("ready_puzzles_rules2", arr.toString()).apply()
    }

    fun loadReadyPuzzles(): List<SudokuPuzzle> {
        val raw = prefs.getString("ready_puzzles_rules2", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching { deserializePuzzle(arr.getJSONObject(i)) }.getOrNull()
        }
    }

    /** Player notes, keyed by puzzle id. */
    fun loadNotes(): Map<String, String> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val notes = linkedMapOf<String, String>()
        obj.keys().forEach { id -> notes[id] = obj.optString(id) }
        return notes
    }

    /** Saves a note; a blank one removes it. */
    fun saveNote(puzzleId: String, text: String) {
        val obj = JSONObject()
        loadNotes().forEach { (id, note) -> obj.put(id, note) }
        if (text.isBlank()) obj.remove(puzzleId) else obj.put(puzzleId, text.take(MAX_NOTE_CHARS))
        prefs.edit().putString(KEY_NOTES, obj.toString()).apply()
    }

    /** Puzzles removed from My Puzzles. Their history stays so deleting can't earn points twice. */
    fun loadHiddenPuzzles(): Set<String> {
        val raw = prefs.getString(KEY_HIDDEN, null) ?: return emptySet()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptySet()
        return (0 until arr.length()).mapNotNullTo(LinkedHashSet()) { arr.optString(it, null) }
    }

    fun saveHiddenPuzzles(ids: Set<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString(KEY_HIDDEN, arr.toString()).apply()
    }

    fun saveDailyPuzzle(dateKey: String, puzzle: SudokuPuzzle) {
        prefs.edit().putString("${KEY_DAILY_PUZZLE_PREFIX}$dateKey", serializePuzzle(puzzle).toString()).apply()
    }

    fun loadDailyPuzzle(dateKey: String): SudokuPuzzle? {
        val raw = prefs.getString("${KEY_DAILY_PUZZLE_PREFIX}$dateKey", null) ?: return null
        return runCatching { deserializePuzzle(JSONObject(raw)) }.getOrNull()
    }

    fun loadInProgressDailyKeys(): Set<String> {
        val out = mutableSetOf<String>()
        prefs.all.forEach { (k, v) ->
            if (k.startsWith(KEY_DAILY_PREFIX) && v is String) {
                val dateKey = k.removePrefix(KEY_DAILY_PREFIX)
                val saved = runCatching { deserializeSavedGame(JSONObject(v)) }.getOrNull()
                if (saved != null && !saved.isCompleted && saved.puzzle.mode == GameMode.REGULAR && saved.progressFraction > 0f) {
                    out.add(dateKey)
                }
            }
        }
        return out
    }

    fun saveGameResult(result: GameResult) {
        val existing = prefs.getString(KEY_GAME_RESULTS, null)
        val arr = runCatching { if (existing != null) JSONArray(existing) else JSONArray() }
            .getOrDefault(JSONArray())
        val obj = JSONObject()
            .put("puzzleId", result.puzzleId)
            .put("mode", result.mode.name)
            .put("outcome", result.outcome.name)
            .put("elapsedSeconds", result.elapsedSeconds)
            .put("mistakes", result.mistakes)
            .put("hintsUsed", result.hintsUsed)
            .put("pointsEarned", result.pointsEarned)
            .put("finishedAtMillis", result.finishedAtMillis)
        arr.put(obj)
        prefs.edit().putString(KEY_GAME_RESULTS, arr.toString()).apply()
    }

    fun loadGameResults(): List<GameResult> {
        val raw = prefs.getString(KEY_GAME_RESULTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                GameResult(
                    puzzleId = obj.getString("puzzleId"),
                    mode = enumOrDefault(obj.optString("mode"), GameMode.REGULAR),
                    outcome = enumOrDefault(obj.optString("outcome"), GameOutcome.SOLVED),
                    elapsedSeconds = obj.optLong("elapsedSeconds", 0L),
                    mistakes = obj.optInt("mistakes", 0),
                    hintsUsed = obj.optInt("hintsUsed", 0),
                    pointsEarned = obj.optInt("pointsEarned", 0),
                    finishedAtMillis = obj.optLong("finishedAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLibrary(items: List<LibraryPuzzle>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("name", item.name)
                .put("importedAtMillis", item.importedAtMillis)
                .put("puzzle", serializePuzzle(item.puzzle))
            if (item.bestTimeSeconds != null) {
                obj.put("bestTimeSeconds", item.bestTimeSeconds)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_LIBRARY, arr.toString()).apply()
    }

    fun loadLibrary(): List<LibraryPuzzle> {
        val raw = prefs.getString(KEY_LIBRARY, null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull()
        if (arr == null) {
            keepDamagedCopy(KEY_LIBRARY, raw)
            return emptyList()
        }
        val items = (0 until arr.length()).mapNotNull { i ->
            runCatching { deserializeLibraryPuzzle(arr.getJSONObject(i)) }.getOrNull()
        }
        if (items.size != arr.length()) keepDamagedCopy(KEY_LIBRARY, raw)
        return items
    }

    private fun deserializeLibraryPuzzle(obj: JSONObject): LibraryPuzzle {
        val best = if (obj.has("bestTimeSeconds") && !obj.isNull("bestTimeSeconds")) {
            obj.getLong("bestTimeSeconds")
        } else null
        return LibraryPuzzle(
            id = obj.getString("id"),
            name = obj.getString("name"),
            puzzle = deserializePuzzle(obj.getJSONObject("puzzle")),
            importedAtMillis = obj.optLong("importedAtMillis", System.currentTimeMillis()),
            bestTimeSeconds = best
        )
    }

    fun loadGameHistory(): List<GameHistoryEntry> {
        synchronized(this) {
            historyCache?.let { return it.toList() }
            val raw = prefs.getString(KEY_GAME_HISTORY, null)
            val parsed = if (raw == null) {
                mutableListOf()
            } else {
                val arr = runCatching { JSONArray(raw) }.getOrNull()
                val entries = if (arr == null) mutableListOf() else {
                    (0 until arr.length()).mapNotNull { i ->
                        runCatching { deserializeGameHistoryEntry(arr.getJSONObject(i)) }.getOrNull()
                    }.toMutableList()
                }
                if (arr == null || entries.size != arr.length()) keepDamagedCopy(KEY_GAME_HISTORY, raw)
                entries
            }
            historyCache = parsed
            return parsed.toList()
        }
    }

    fun saveGameHistory(entries: List<GameHistoryEntry>, flush: Boolean = false) {
        synchronized(this) {
            val copy = entries.toMutableList()
            historyCache = copy
            persistHistory(copy, flush)
        }
    }

    fun upsertGameHistory(entry: GameHistoryEntry, flush: Boolean = false) {
        synchronized(this) {
            val list = historyCache ?: loadGameHistory().toMutableList().also { historyCache = it }
            val idx = list.indexOfFirst { it.id == entry.id }
            val merged = if (idx != -1) {
                val prev = list.removeAt(idx)
                entry.copy(
                    createdAtMillis = minOf(prev.createdAtMillis, entry.createdAtMillis),
                    name = entry.name ?: prev.name,
                    bestTimeSeconds = entry.bestTimeSeconds ?: prev.bestTimeSeconds,
                    solvedBefore = entry.solvedBefore || prev.solvedBefore,
                    isNoRewardReplay = entry.isNoRewardReplay
                )
            } else {
                entry
            }
            list.add(0, merged)
            historyCache = list
            persistHistory(list, flush)
        }
    }

    fun migrateGameHistoryIfNeeded(
        library: List<LibraryPuzzle>,
        savedActive: SavedGame?,
        limitMistakes: Boolean
    ): List<GameHistoryEntry> {
        synchronized(this) {
            if (prefs.getBoolean(KEY_HISTORY_MIGRATED_V1, false)) {
                return loadGameHistory()
            }
            val list = loadGameHistory().toMutableList()
            val existingIds = list.map { it.id }.toMutableSet()
            val existingPuzzleIds = list.map { it.puzzle.id }.toMutableSet()

            // Migrate existing My Puzzles entries without altering KEY_LIBRARY
            library.forEach { item ->
                if (item.id !in existingIds && item.puzzle.id !in existingPuzzleIds) {
                    val hasBest = item.bestTimeSeconds != null
                    list.add(
                        GameHistoryEntry(
                            id = item.id,
                            puzzle = item.puzzle,
                            values = if (hasBest) item.puzzle.solution.clone() else item.puzzle.givens.clone(),
                            notes = Array(81) { 0 },
                            createdAtMillis = item.importedAtMillis,
                            lastPlayedAtMillis = item.importedAtMillis,
                            elapsedSeconds = item.bestTimeSeconds ?: 0L,
                            mistakes = 0,
                            hintsUsed = 0,
                            status = if (hasBest) GameStatus.SOLVED else GameStatus.UNSOLVED,
                            name = item.name,
                            bestTimeSeconds = item.bestTimeSeconds
                        )
                    )
                    existingIds.add(item.id)
                    existingPuzzleIds.add(item.puzzle.id)
                }
            }

            // Migrate any pre-existing active saved game so progress is preserved in history
            if (savedActive != null) {
                val now = System.currentTimeMillis()
                val activeStatus = when {
                    savedActive.isCompleted -> GameStatus.SOLVED
                    limitMistakes && savedActive.mistakes >= 3 -> GameStatus.FINISHED
                    else -> GameStatus.IN_PROGRESS
                }
                val matchIdx = list.indexOfFirst { it.puzzle.id == savedActive.puzzle.id }
                if (matchIdx != -1) {
                    val prev = list.removeAt(matchIdx)
                    list.add(
                        0,
                        prev.copy(
                            values = savedActive.values.clone(),
                            notes = savedActive.notes.clone(),
                            lastPlayedAtMillis = now,
                            elapsedSeconds = savedActive.elapsedSeconds,
                            mistakes = savedActive.mistakes,
                            hintsUsed = savedActive.hintsUsed,
                            status = activeStatus
                        )
                    )
                } else {
                    list.add(
                        0,
                        GameHistoryEntry(
                            id = savedActive.puzzle.id,
                            puzzle = savedActive.puzzle,
                            values = savedActive.values.clone(),
                            notes = savedActive.notes.clone(),
                            createdAtMillis = now,
                            lastPlayedAtMillis = now,
                            elapsedSeconds = savedActive.elapsedSeconds,
                            mistakes = savedActive.mistakes,
                            hintsUsed = savedActive.hintsUsed,
                            status = activeStatus
                        )
                    )
                }
            }

            historyCache = list
            persistHistory(list, flush = true)
            prefs.edit().putBoolean(KEY_HISTORY_MIGRATED_V1, true).apply()
            return list.toList()
        }
    }

    private fun serializeGameHistoryEntry(e: GameHistoryEntry): JSONObject {
        val obj = JSONObject()
            .put("id", e.id)
            .put("puzzle", serializePuzzle(e.puzzle))
            .put("values", JSONArray(e.values.toList()))
            .put("notes", JSONArray(e.notes.toList()))
            .put("createdAtMillis", e.createdAtMillis)
            .put("lastPlayedAtMillis", e.lastPlayedAtMillis)
            .put("elapsedSeconds", e.elapsedSeconds)
            .put("mistakes", e.mistakes)
            .put("hintsUsed", e.hintsUsed)
            .put("status", e.status.name)
            .put("solvedBefore", e.solvedBefore || e.status == GameStatus.SOLVED)
            .put("isNoRewardReplay", e.isNoRewardReplay)
        if (e.name != null) obj.put("name", e.name)
        if (e.bestTimeSeconds != null) obj.put("bestTimeSeconds", e.bestTimeSeconds)
        return obj
    }

    private fun deserializeGameHistoryEntry(j: JSONObject): GameHistoryEntry {
        val puzzle = deserializePuzzle(j.getJSONObject("puzzle"))
        val valsArr = j.optJSONArray("values")
        val notesArr = j.optJSONArray("notes")
        val values = if (valsArr != null && valsArr.length() == 81) {
            IntArray(81) { valsArr.getInt(it) }
        } else {
            puzzle.givens.clone()
        }
        val notes = if (notesArr != null && notesArr.length() == 81) {
            Array(81) { notesArr.getInt(it) }
        } else {
            Array(81) { 0 }
        }
        val created = j.optLong("createdAtMillis", 0L)
        val lastPlayed = j.optLong("lastPlayedAtMillis", created)
        val best = if (j.has("bestTimeSeconds") && !j.isNull("bestTimeSeconds")) {
            j.getLong("bestTimeSeconds")
        } else null
        val status = enumOrDefault(j.optString("status"), GameStatus.IN_PROGRESS)
        return GameHistoryEntry(
            id = j.getString("id"),
            puzzle = puzzle,
            values = values,
            notes = notes,
            createdAtMillis = created,
            lastPlayedAtMillis = lastPlayed,
            elapsedSeconds = j.optLong("elapsedSeconds", 0L),
            mistakes = j.optInt("mistakes", 0),
            hintsUsed = j.optInt("hintsUsed", 0),
            status = status,
            name = if (j.has("name") && !j.isNull("name")) j.optString("name").ifBlank { null } else null,
            bestTimeSeconds = best,
            solvedBefore = j.optBoolean("solvedBefore", status == GameStatus.SOLVED),
            isNoRewardReplay = j.optBoolean("isNoRewardReplay", false)
        )
    }

    private fun serializePuzzle(p: SudokuPuzzle): JSONObject {
        val cagesArr = JSONArray()
        p.cages.forEach { c ->
            cagesArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("sum", c.sum)
                    .put("cells", JSONArray(c.cells))
                    .put("patternIndex", c.patternIndex)
            )
        }
        return JSONObject()
            .put("id", p.id)
            .put("mode", p.mode.name)
            .put("difficulty", p.difficulty.name)
            .put("seed", p.seed)
            .put("givens", JSONArray(p.givens.toList()))
            .put("solution", JSONArray(p.solution.toList()))
            .put("cages", cagesArr)
            .put("dailyDateKey", p.dailyDateKey ?: "")
            .put("hardestTechnique", p.hardestTechnique.name)
            .put("isLateDaily", p.isLateDaily)
            .put("isUnrated", p.isUnrated)
    }

    private fun deserializePuzzle(pj: JSONObject): SudokuPuzzle {
        val cagesArr = pj.optJSONArray("cages") ?: JSONArray()
        val cages = (0 until cagesArr.length()).map { i ->
            val cj = cagesArr.getJSONObject(i)
            val cellsArr = cj.getJSONArray("cells")
            KillerCage(
                id = cj.getInt("id"),
                sum = cj.getInt("sum"),
                cells = (0 until cellsArr.length()).map { cellsArr.getInt(it) },
                patternIndex = cj.optInt("patternIndex", i % 4)
            )
        }
        val givensArr = pj.getJSONArray("givens")
        val solArr = pj.getJSONArray("solution")
        return SudokuPuzzle(
            id = pj.getString("id"),
            mode = enumOrDefault(pj.optString("mode"), GameMode.REGULAR),
            difficulty = enumOrDefault(pj.optString("difficulty"), Difficulty.MEDIUM),
            seed = pj.optLong("seed", 0L),
            givens = IntArray(81) { givensArr.getInt(it) },
            solution = IntArray(81) { solArr.getInt(it) },
            cages = cages,
            dailyDateKey = pj.optString("dailyDateKey", "").ifBlank { null },
            hardestTechnique = enumOrDefault(pj.optString("hardestTechnique"), Technique.NAKED_SINGLE),
            isLateDaily = pj.optBoolean("isLateDaily", false),
            isUnrated = pj.optBoolean("isUnrated", false)
        )
    }

    private fun serializeSavedGame(g: SavedGame): JSONObject {
        return JSONObject()
            .put("puzzle", serializePuzzle(g.puzzle))
            .put("values", JSONArray(g.values.toList()))
            .put("notes", JSONArray(g.notes.toList()))
            .put("elapsedSeconds", g.elapsedSeconds)
            .put("mistakes", g.mistakes)
            .put("hintsUsed", g.hintsUsed)
            .put("isCompleted", g.isCompleted)
            .put("isNoRewardReplay", g.isNoRewardReplay)
    }

    private fun deserializeSavedGame(j: JSONObject): SavedGame {
        val puzzle = deserializePuzzle(j.getJSONObject("puzzle"))
        val valsArr = j.getJSONArray("values")
        val notesArr = j.getJSONArray("notes")
        return SavedGame(
            puzzle = puzzle,
            values = IntArray(81) { valsArr.getInt(it) },
            notes = Array(81) { notesArr.getInt(it) },
            elapsedSeconds = j.optLong("elapsedSeconds", 0L),
            mistakes = j.optInt("mistakes", 0),
            hintsUsed = j.optInt("hintsUsed", 0),
            isCompleted = j.optBoolean("isCompleted", false),
            isNoRewardReplay = j.optBoolean("isNoRewardReplay", false)
        )
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("backupVersion", 4)
        val notes = JSONObject()
        loadNotes().forEach { (id, note) -> notes.put(id, note) }
        root.put("notes", notes)
        val hidden = JSONArray()
        loadHiddenPuzzles().forEach { hidden.put(it) }
        root.put("hidden", hidden)
        val settingsRaw = prefs.getString(KEY_SETTINGS, null)
        val profileRaw = prefs.getString(KEY_PROFILE, null)
        val libraryRaw = prefs.getString(KEY_LIBRARY, null)
        val resultsRaw = prefs.getString(KEY_GAME_RESULTS, null)
        // History comes from memory: its latest write may still be queued.
        val history = JSONArray()
        loadGameHistory().forEach { history.put(serializeGameHistoryEntry(it)) }
        val daily = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (isDailyKey(key) && value is String) daily.put(key, value)
        }
        root.put("daily", daily)
        root.put("settings", if (settingsRaw != null) JSONObject(settingsRaw) else JSONObject())
        root.put("profile", if (profileRaw != null) JSONObject(profileRaw) else JSONObject())
        root.put("library", if (libraryRaw != null) JSONArray(libraryRaw) else JSONArray())
        root.put("gameResults", if (resultsRaw != null) JSONArray(resultsRaw) else JSONArray())
        root.put("gameHistory", history)
        return root.toString()
    }

    fun restoreBackupJson(raw: String): Boolean {
        return runCatching {
            val root = JSONObject(raw)
            val hasCore = root.has("settings") || root.has("profile") || root.has("library")
            if (!hasCore) return false
            validateBackup(root)
            val editor = prefs.edit()
            editor.remove(KEY_ACTIVE_GAME)
            if (root.has("settings")) {
                val obj = root.getJSONObject("settings")
                editor.putString(KEY_SETTINGS, obj.toString())
            }
            if (root.has("profile")) {
                val obj = root.getJSONObject("profile")
                editor.putString(KEY_PROFILE, obj.toString())
            }
            if (root.has("library")) {
                val arr = root.getJSONArray("library")
                editor.putString(KEY_LIBRARY, arr.toString())
            }
            if (root.has("gameResults")) {
                val arr = root.getJSONArray("gameResults")
                editor.putString(KEY_GAME_RESULTS, arr.toString())
            }
            if (root.has("gameHistory")) {
                val arr = root.getJSONArray("gameHistory")
                editor.putString(KEY_GAME_HISTORY, arr.toString())
                editor.putBoolean(KEY_HISTORY_MIGRATED_V1, true)
            } else {
                editor.remove(KEY_GAME_HISTORY)
                editor.putBoolean(KEY_HISTORY_MIGRATED_V1, false)
            }
            // A backup made before notes existed leaves current notes alone
            root.optJSONObject("notes")?.let { editor.putString(KEY_NOTES, it.toString()) }
            root.optJSONArray("hidden")?.let { editor.putString(KEY_HIDDEN, it.toString()) }
            val daily = root.optJSONObject("daily")
            if (daily != null) {
                prefs.all.keys.filter { isDailyKey(it) }.forEach { editor.remove(it) }
                daily.keys().forEach { key ->
                    if (isDailyKey(key)) editor.putString(key, daily.getString(key))
                }
            }
            editor.putBoolean(KEY_IMPORTS_REGRADED_V1, false)
            synchronized(this) {
                historyGeneration++
                val ok = editor.commit()
                if (ok) historyCache = null
                ok
            }
        }.getOrDefault(false)
    }

    /** Throws if any entry is unreadable, so a damaged backup never replaces good data. */
    private fun validateBackup(root: JSONObject) {
        if (root.has("library")) {
            val arr = root.getJSONArray("library")
            for (i in 0 until arr.length()) deserializeLibraryPuzzle(arr.getJSONObject(i))
        }
        if (root.has("gameHistory")) {
            val arr = root.getJSONArray("gameHistory")
            for (i in 0 until arr.length()) deserializeGameHistoryEntry(arr.getJSONObject(i))
        }
        if (root.has("profile")) {
            val wall = root.getJSONObject("profile").optJSONObject("wallTiles")
            wall?.keys()?.forEach { wall.getJSONObject(it) }
        }
        if (root.has("notes")) root.getJSONObject("notes")
        val daily = root.optJSONObject("daily")
        daily?.keys()?.forEach { key ->
            val entry = JSONObject(daily.getString(key))
            if (key.startsWith(KEY_DAILY_PUZZLE_PREFIX)) deserializePuzzle(entry)
            else if (key.startsWith(KEY_DAILY_PREFIX)) deserializeSavedGame(entry)
        }
    }

    private fun isDailyKey(key: String): Boolean =
        key.startsWith(KEY_DAILY_PREFIX) || key.startsWith(KEY_DAILY_PUZZLE_PREFIX)

    fun resetAll() {
        synchronized(this) {
            historyGeneration++
            historyCache = null
            prefs.edit().clear().commit()
        }
    }

    private fun jsonArrayToSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        return (0 until arr.length()).mapNotNull { arr.optString(it, null) }.toSet()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)

    fun areImportsRegradedV1(): Boolean = prefs.getBoolean(KEY_IMPORTS_REGRADED_V1, false)

    fun markImportsRegradedV1() {
        prefs.edit().putBoolean(KEY_IMPORTS_REGRADED_V1, true).apply()
    }

    fun loadLastSurpriseKey(): String? = prefs.getString(KEY_LAST_SURPRISE_KEY, null)

    fun saveLastSurpriseKey(key: String) {
        prefs.edit().putString(KEY_LAST_SURPRISE_KEY, key).apply()
    }

    companion object {
        private val historyWriter = Executors.newSingleThreadExecutor()

        /** Puts every pending save on disk. Call before the app restarts itself. */
        fun flushToDisk(context: Context) {
            historyWriter.submit {}.get()
            context.getSharedPreferences("nejma_storage_v1", Context.MODE_PRIVATE).edit().commit()
        }

        private const val KEY_SETTINGS = "settings"
        private const val KEY_PROFILE = "profile"
        private const val KEY_ACTIVE_GAME = "active_game"
        private const val KEY_DAILY_PREFIX = "daily_game_"
        private const val KEY_DAILY_PUZZLE_PREFIX = "daily_puzzle_"
        private const val KEY_LIBRARY = "my_puzzles_library"
        private const val KEY_GAME_RESULTS = "game_results"
        private const val KEY_NOTES = "puzzle_notes"
        private const val KEY_HIDDEN = "hidden_puzzles"
        private const val KEY_GAME_HISTORY = "game_history_v1"
        private const val KEY_HISTORY_MIGRATED_V1 = "game_history_migrated_v1"
        private const val KEY_IMPORTS_REGRADED_V1 = "imports_regraded_v1"
        private const val KEY_LAST_SURPRISE_KEY = "last_surprise_key"
    }
}
