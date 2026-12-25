package com.nejma.sudoku

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `openSudokuXml parses with XmlPullParser and reports imported and skipped counts`() {
    val validPuzzle = com.nejma.sudoku.engine.PuzzleGenerator.generateRegular(
      seed = 42L,
      targetDifficulty = com.nejma.sudoku.engine.Difficulty.EASY
    )
    val data81 = com.nejma.sudoku.engine.PuzzleCodec.canonicalGivensKey(validPuzzle.givens)
    val xml = """
      <?xml version="1.0" encoding="UTF-8"?>
      <opensudoku>
        <name>Starter Pack</name>
        <level>very_hard</level>
        <game data="$data81" />
        <game data="$data81" />
        <game data="12345" />
      </opensudoku>
    """.trimIndent()

    val progressCalls = mutableListOf<Pair<Int, Int>>()
    val result = com.nejma.sudoku.engine.PuzzleCodec.importText(xml) { done, total ->
      progressCalls.add(done to total)
    }
    org.junit.Assert.assertTrue("Expected Valid result, got $result", result is com.nejma.sudoku.engine.ImportValidationResult.Valid)
    val valid = result as com.nejma.sudoku.engine.ImportValidationResult.Valid
    org.junit.Assert.assertEquals(1, valid.puzzles.size)
    org.junit.Assert.assertEquals(2, valid.skippedCount)
    org.junit.Assert.assertEquals("Imported 1, skipped 2", valid.message)
    val imported = valid.puzzles.first()
    org.junit.Assert.assertEquals(com.nejma.sudoku.engine.Difficulty.EASY, imported.difficulty)
    org.junit.Assert.assertFalse(imported.isUnrated)
    org.junit.Assert.assertEquals("Gentle", imported.levelLabel)
    org.junit.Assert.assertEquals(listOf("Starter Pack 1"), valid.suggestedNames)
    org.junit.Assert.assertTrue("Expected onProgress callbacks", progressCalls.isNotEmpty())
    org.junit.Assert.assertEquals(progressCalls.last().second, progressCalls.last().first)

    val unrated = imported.copy(isUnrated = true)
    org.junit.Assert.assertEquals("Unrated", unrated.levelLabel)
    org.junit.Assert.assertEquals(0, unrated.levelRankOrder)

    val badRoot = com.nejma.sudoku.engine.PuzzleCodec.importText("<wrong><game data=\"$data81\"/></wrong>")
    org.junit.Assert.assertTrue(badRoot is com.nejma.sudoku.engine.ImportValidationResult.Invalid)
    org.junit.Assert.assertTrue((badRoot as com.nejma.sudoku.engine.ImportValidationResult.Invalid).reason.contains("<wrong>"))
  }
}   