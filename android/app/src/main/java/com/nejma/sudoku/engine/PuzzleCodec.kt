package com.nejma.sudoku.engine

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/**
 * Pure Import / Export codec for Nejma puzzles.
 * - Regular: 81-char strings ('.' or '0' = blank), .sdm (one puzzle per line), and OpenSudoku XML.
 * - Killer: 81-char grid line followed by cages formatted as "sum:cells" (supports R1C1 or 0..80 index).
 */
object PuzzleCodec {

    /** Canonical 81-char key ('0' for blanks) used for duplicate detection across Regular imports. */
    fun canonicalGivensKey(givens: IntArray): String = buildString(81) {
        for (i in 0 until 81) {
            val d = givens.getOrElse(i) { 0 }
            append(if (d in 1..9) ('0' + d) else '0')
        }
    }

    /** Exports a Regular puzzle as an 81-character string ('.' for empty cells). */
    fun exportRegular(givens: IntArray): String =
        buildString(81) {
            for (i in 0 until 81) {
                val d = givens.getOrElse(i) { 0 }
                append(if (d in 1..9) ('0' + d) else '.')
            }
        }

    /** Exports multiple Regular puzzles in .sdm format (one 81-char puzzle per line). */
    fun exportSdm(puzzles: List<IntArray>): String =
        puzzles.joinToString("\n") { exportRegular(it) }

    /**
     * Exports a Killer puzzle as:
     * Line 1: 81-char grid string
     * Remaining lines: "sum:r1c1,r1c2"
     */
    fun exportKiller(puzzle: SudokuPuzzle): String = buildString {
        appendLine(exportRegular(puzzle.givens))
        for (cage in puzzle.cages) {
            val cells = cage.cells.joinToString(",") { CellPos.fromIndex(it).toLabel().lowercase() }
            appendLine("${cage.sum}:$cells")
        }
    }.trimEnd()

    /**
     * Grades an imported puzzle using the exact same technique grader as generated puzzles.
     * If the logical solver cannot finish the puzzle, marks it [SudokuPuzzle.isUnrated] = true.
     */
    fun gradeImportedPuzzle(base: SudokuPuzzle): SudokuPuzzle {
        val analysis = TechniqueDetector.analyzePuzzle(base)
        return if (analysis.solvedLogically) {
            base.copy(
                difficulty = analysis.difficulty,
                hardestTechnique = analysis.hardestTechnique,
                isUnrated = false
            )
        } else {
            base.copy(
                difficulty = Difficulty.LEGENDARY,
                hardestTechnique = analysis.hardestTechnique,
                isUnrated = true
            )
        }
    }

    /**
     * Imports an OpenSudoku XML file, Regular 81-char / .sdm text, or Killer "sum:cells" text.
     * Ignores file level names, grades every valid entry with [TechniqueDetector.analyzePuzzle],
     * skips duplicates/invalid entries, and reports grading progress via [onProgress].
     */
    fun importText(
        rawText: String,
        existingGivensKeys: Set<String> = emptySet(),
        onProgress: ((done: Int, total: Int) -> Unit)? = null
    ): ImportValidationResult {
        val cleanedRaw = rawText.removePrefix("\uFEFF").trim()
        if (cleanedRaw.isEmpty()) {
            return ImportValidationResult.Invalid(
                "No puzzle text found. Paste an 81-character grid, .sdm lines, OpenSudoku XML, or a Killer cage definition."
            )
        }

        // Detect XML before checking for ':' so XML declarations/attributes never route to Killer import.
        if (cleanedRaw.startsWith("<")) {
            return runCatching {
                importOpenSudokuXml(cleanedRaw, existingGivensKeys, onProgress)
            }.getOrElse { err ->
                val detail = err.localizedMessage?.takeIf { it.isNotBlank() } ?: err::class.java.simpleName
                ImportValidationResult.Invalid("OpenSudoku XML import failed: $detail")
            }
        }

        val lines = cleanedRaw
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("//") }
            .toList()

        if (lines.isEmpty()) {
            return ImportValidationResult.Invalid(
                "No puzzle text found. Paste an 81-character grid, .sdm lines, OpenSudoku XML, or a Killer cage definition."
            )
        }

        // Detect Killer format if any line contains ":"
        val hasCages = lines.any { it.contains(":") }
        return if (hasCages) {
            importKiller(lines, onProgress)
        } else {
            importRegularOrSdm(lines, existingGivensKeys, onProgress)
        }
    }

    private fun importOpenSudokuXml(
        xmlText: String,
        existingGivensKeys: Set<String>,
        onProgress: ((done: Int, total: Int) -> Unit)? = null
    ): ImportValidationResult {
        var sawRoot = false
        var packName: String? = null
        val rawGameDatas = mutableListOf<String>()

        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xmlText))

            var activeMetaTag: String? = null
            var textBuf = StringBuilder()
            var eventType = parser.eventType

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.orEmpty()
                        if (!sawRoot) {
                            sawRoot = true
                            if (!tag.equals("opensudoku", ignoreCase = true)) {
                                return ImportValidationResult.Invalid(
                                    "Unsupported XML root element '<$tag>'; expected <opensudoku>."
                                )
                            }
                        } else if (tag.equals("name", ignoreCase = true) && packName == null) {
                            activeMetaTag = "name"
                            textBuf = StringBuilder()
                        } else if (tag.equals("game", ignoreCase = true)) {
                            var dataVal = parser.getAttributeValue(null, "data")
                            if (dataVal == null) {
                                for (i in 0 until parser.attributeCount) {
                                    if (parser.getAttributeName(i).equals("data", ignoreCase = true)) {
                                        dataVal = parser.getAttributeValue(i)
                                        break
                                    }
                                }
                            }
                            rawGameDatas.add(dataVal.orEmpty())
                        }
                    }

                    XmlPullParser.TEXT -> {
                        if (activeMetaTag != null) {
                            textBuf.append(parser.text.orEmpty())
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.orEmpty()
                        if (activeMetaTag != null && tag.equals(activeMetaTag, ignoreCase = true)) {
                            val value = textBuf.toString().trim()
                            if (value.isNotEmpty() && activeMetaTag == "name") {
                                packName = value
                            }
                            activeMetaTag = null
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            val reason = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
            return ImportValidationResult.Invalid("Invalid XML: $reason")
        }

        if (!sawRoot) {
            return ImportValidationResult.Invalid("XML document has no root element; expected <opensudoku>.")
        }

        if (rawGameDatas.isEmpty()) {
            return ImportValidationResult.Invalid("OpenSudoku XML contains no <game data=\"...\"/> entries.")
        }

        val totalEntries = rawGameDatas.size
        onProgress?.invoke(0, totalEntries)
        val puzzles = mutableListOf<SudokuPuzzle>()
        val suggestedNames = mutableListOf<String>()
        val seenKeys = existingGivensKeys.toMutableSet()
        var duplicateCount = 0
        var invalidCount = 0
        var firstInvalidReason: String? = null

        for (idx in rawGameDatas.indices) {
            onProgress?.invoke(idx + 1, totalEntries)
            val rawData = rawGameDatas[idx].replace(Regex("\\s+"), "")
            val parsedGivens = parseRegularGridString(rawData, allowDot = true)
            if (parsedGivens == null) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = if (rawData.length != 81) {
                        "game ${idx + 1} has ${rawData.length} digits (expected 81)"
                    } else {
                        "game ${idx + 1} contains invalid characters"
                    }
                }
                continue
            }

            val key = canonicalGivensKey(parsedGivens)
            if (!seenKeys.add(key)) {
                duplicateCount++
                continue
            }

            if (!SudokuSolver.isConsistent(parsedGivens)) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = "game ${idx + 1} has conflicting digits"
                }
                continue
            }
            val solCount = SudokuSolver.countSolutions(parsedGivens, limit = 2)
            if (solCount != 1) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = if (solCount == 0) {
                        "game ${idx + 1} has no valid solution"
                    } else {
                        "game ${idx + 1} has multiple solutions"
                    }
                }
                continue
            }
            val solution = SudokuSolver.solveOne(parsedGivens)
            if (solution == null) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = "could not solve game ${idx + 1}"
                }
                continue
            }

            val base = SudokuPuzzle(
                id = "imp_os_${System.nanoTime()}_$idx",
                mode = GameMode.REGULAR,
                difficulty = Difficulty.MEDIUM,
                seed = key.hashCode().toLong(),
                givens = parsedGivens,
                solution = solution
            )
            // Always ignore file level name; grade every import with the technique grader.
            val finalPuzzle = gradeImportedPuzzle(base)
            puzzles.add(finalPuzzle)
            if (!packName.isNullOrBlank()) {
                suggestedNames.add(if (rawGameDatas.size == 1) packName else "$packName ${idx + 1}")
            } else {
                suggestedNames.add("")
            }
        }

        val skipped = duplicateCount + invalidCount
        if (puzzles.isEmpty()) {
            val detailParts = buildList {
                if (duplicateCount > 0) add("$duplicateCount duplicate")
                if (invalidCount > 0) {
                    add(if (firstInvalidReason != null) "$invalidCount invalid: $firstInvalidReason" else "$invalidCount invalid")
                }
            }
            val detail = detailParts.joinToString(", ").ifBlank { "no valid puzzles found" }
            return ImportValidationResult.Invalid("Imported 0, skipped $skipped ($detail).")
        }

        val summary = "Imported ${puzzles.size}, skipped $skipped"
        return ImportValidationResult.Valid(
            puzzles = puzzles,
            message = summary,
            skippedCount = skipped,
            suggestedNames = suggestedNames
        )
    }

    private fun parseRegularGridString(raw: String, allowDot: Boolean): IntArray? {
        if (raw.length != 81) return null
        val givens = IntArray(81)
        for (i in 0 until 81) {
            val ch = raw[i]
            givens[i] = when {
                ch == '0' -> 0
                allowDot && (ch == '.' || ch == '_' || ch == '-') -> 0
                ch in '1'..'9' -> ch - '0'
                else -> return null
            }
        }
        return givens
    }

    private fun importRegularOrSdm(
        lines: List<String>,
        existingGivensKeys: Set<String>,
        onProgress: ((done: Int, total: Int) -> Unit)? = null
    ): ImportValidationResult {
        val totalEntries = lines.size
        onProgress?.invoke(0, totalEntries)
        val puzzles = mutableListOf<SudokuPuzzle>()
        val seenKeys = existingGivensKeys.toMutableSet()
        var duplicateCount = 0
        var invalidCount = 0
        var firstInvalidReason: String? = null

        for ((lineIdx, line) in lines.withIndex()) {
            onProgress?.invoke(lineIdx + 1, totalEntries)
            // Strip optional whitespace and .sdm comment/tab metadata after the 81 chars
            val token = line.split(Regex("\\s+")).firstOrNull()?.trim() ?: ""
            val cleaned = token.replace('_', '.').replace('-', '.')
            val givens = parseRegularGridString(cleaned, allowDot = true)
            if (givens == null) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = if (cleaned.length != 81) {
                        "Line ${lineIdx + 1} has ${cleaned.length} characters; expected 81 digits or '.'/'0' blanks."
                    } else {
                        "Invalid character on line ${lineIdx + 1}."
                    }
                }
                continue
            }
            val key = canonicalGivensKey(givens)
            if (!seenKeys.add(key)) {
                duplicateCount++
                continue
            }
            if (!SudokuSolver.isConsistent(givens)) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = "Puzzle ${lineIdx + 1} has conflicting duplicate digits in a row, column, or 3×3 box."
                }
                continue
            }
            val solCount = SudokuSolver.countSolutions(givens, limit = 2)
            if (solCount == 0) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = "Puzzle ${lineIdx + 1} has no valid solution."
                }
                continue
            }
            if (solCount > 1) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = "Puzzle ${lineIdx + 1} has multiple solutions. A valid Nejma puzzle requires exactly one."
                }
                continue
            }
            val solution = SudokuSolver.solveOne(givens)
            if (solution == null) {
                invalidCount++
                if (firstInvalidReason == null) {
                    firstInvalidReason = "Could not solve puzzle ${lineIdx + 1}."
                }
                continue
            }

            val base = SudokuPuzzle(
                id = "imp_reg_${System.nanoTime()}_$lineIdx",
                mode = GameMode.REGULAR,
                difficulty = Difficulty.MEDIUM,
                seed = key.hashCode().toLong(),
                givens = givens,
                solution = solution
            )
            puzzles.add(gradeImportedPuzzle(base))
        }

        val skipped = duplicateCount + invalidCount
        if (puzzles.isEmpty()) {
            return if (lines.size == 1 && firstInvalidReason != null) {
                ImportValidationResult.Invalid(firstInvalidReason)
            } else {
                val detailParts = buildList {
                    if (duplicateCount > 0) add("$duplicateCount duplicate")
                    if (invalidCount > 0) {
                        add(if (firstInvalidReason != null) "$invalidCount invalid: $firstInvalidReason" else "$invalidCount invalid")
                    }
                }
                ImportValidationResult.Invalid(
                    "Imported 0, skipped $skipped (${detailParts.joinToString(", ").ifBlank { "no valid puzzles" }})"
                )
            }
        }

        val summary = "Imported ${puzzles.size}, skipped $skipped"
        return ImportValidationResult.Valid(puzzles, summary, skippedCount = skipped)
    }

    private fun importKiller(
        lines: List<String>,
        onProgress: ((done: Int, total: Int) -> Unit)? = null
    ): ImportValidationResult {
        onProgress?.invoke(0, 1)
        val gridLine = lines.firstOrNull { !it.contains(":") }
        val cageLines = lines.filter { it.contains(":") }
        val givens = IntArray(81)
        if (gridLine != null) {
            val cleaned = gridLine.replace(Regex("\\s+"), "")
            if (cleaned.length != 81) {
                return ImportValidationResult.Invalid("Killer grid line must be 81 characters ('.' or '0' for blanks).")
            }
            for (i in 0 until 81) {
                val ch = cleaned[i]
                givens[i] = when {
                    ch == '.' || ch == '0' -> 0
                    ch in '1'..'9' -> ch - '0'
                    else -> return ImportValidationResult.Invalid("Invalid character '$ch' in Killer grid.")
                }
            }
        }

        val cages = mutableListOf<KillerCage>()
        val usedCells = mutableSetOf<Int>()
        for ((idx, line) in cageLines.withIndex()) {
            val parts = line.split(":")
            if (parts.size != 2) {
                return ImportValidationResult.Invalid("Cage line ${idx + 1} must be formatted as \"sum:cells\".")
            }
            val sum = parts[0].trim().toIntOrNull()
            if (sum == null || sum !in 1..45) {
                return ImportValidationResult.Invalid("Invalid cage sum '${parts[0].trim()}' on cage line ${idx + 1} (expected 1..45).")
            }
            val cellTokens = parts[1].split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (cellTokens.isEmpty()) {
                return ImportValidationResult.Invalid("Cage line ${idx + 1} lists no cells.")
            }
            val cellIndices = mutableListOf<Int>()
            for (tok in cellTokens) {
                val parsed = parseCellToken(tok)
                    ?: return ImportValidationResult.Invalid("Cannot parse cell '$tok' on cage line ${idx + 1}. Use r1c1 or 0..80.")
                if (!usedCells.add(parsed)) {
                    return ImportValidationResult.Invalid("Cell ${CellPos.fromIndex(parsed).toLabel()} appears in more than one cage.")
                }
                cellIndices.add(parsed)
            }
            cages.add(KillerCage(id = idx, sum = sum, cells = cellIndices.sorted(), patternIndex = idx % 4))
        }

        if (cages.isEmpty()) {
            return ImportValidationResult.Invalid("No Killer cages found. Add lines like \"12:r1c1,r1c2\".")
        }
        if (!SudokuSolver.isConsistent(givens, cages)) {
            return ImportValidationResult.Invalid("Killer grid or cage sums contain a contradiction.")
        }
        val check = SudokuSolver.checkUniqueness(givens, cages, maxNodes = 250_000)
        val solCount = check.solutions.size
        if (check.exhaustedBudget) {
            return ImportValidationResult.Invalid("Could not verify that this Killer puzzle has a single solution.")
        }
        if (solCount == 0) {
            return ImportValidationResult.Invalid("Killer puzzle has no valid solution.")
        }
        if (solCount > 1) {
            return ImportValidationResult.Invalid("Killer puzzle has multiple solutions. Provide more cages or givens.")
        }
        val solution = SudokuSolver.solveOne(givens, cages)
            ?: return ImportValidationResult.Invalid("Could not compute Killer solution.")
        val base = SudokuPuzzle(
            id = "imp_killer_${System.nanoTime()}",
            mode = GameMode.KILLER,
            difficulty = Difficulty.MEDIUM,
            seed = cages.hashCode().toLong(),
            givens = givens,
            solution = solution,
            cages = cages
        )
        val finalPuzzle = gradeImportedPuzzle(base)
        onProgress?.invoke(1, 1)
        return ImportValidationResult.Valid(
            listOf(finalPuzzle),
            "Valid Killer puzzle • ${finalPuzzle.levelLabel} (${cages.size} cages)"
        )
    }

    private fun parseCellToken(token: String): Int? {
        val lower = token.lowercase()
        val rcMatch = Regex("^r([1-9])c([1-9])$").matchEntire(lower)
        if (rcMatch != null) {
            val r = rcMatch.groupValues[1].toInt() - 1
            val c = rcMatch.groupValues[2].toInt() - 1
            return r * 9 + c
        }
        val idx = lower.toIntOrNull()
        return if (idx != null && idx in 0..80) idx else null
    }
}
