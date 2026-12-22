// =====================================================================
// LockFlowTest.kt
// The step-aside gate: only ready glints start it, it waits for the
// user to move, and a tested glint is never tested again in one spot.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.Check
import com.blinkback.app.core.IrGlow
import com.blinkback.app.core.IrGlowFinder
import com.blinkback.app.core.LockJudge
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.LumaFrame
import com.blinkback.app.core.PixelShift
import com.blinkback.app.core.StepAsideJudge
import com.blinkback.app.core.StepAsideResult
import com.blinkback.app.vision.VisionConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockFlowTest {
   private val frame = LumaFrame(4, 4, ByteArray(16), 0L, true)
   private var seenIr: Boolean? = null

   private val judge = LockJudge { c, step, ir, _, _ ->
      seenIr = ir
      val level =
         if (step?.pinned == true) LockLevel.LOCKED else LockLevel.NONE
      LockResult(c, level, setOf(Check.BLINK), emptySet(), emptySet(), "")
   }
   // ----- Plays back one result per call, repeating the last one.
   private class Steps(vararg val list: StepAsideResult) : StepAsideJudge {
      private var i = 0
      override fun judge(
         before: LumaFrame,
         after: LumaFrame,
         candidate: Candidate,
         turned: PixelShift?,
      ) = list[minOf(i++, list.size - 1)]
   }

   private fun moved(dx: Float, dy: Float, pinned: Boolean = true) =
      StepAsideResult(pinned, 0f, 1f, PixelShift(dx, dy), 2f, 2f)

   private val aside = moved(0f, 30f)
   private val raise = moved(30f, 0f)

   private fun flow(
      steps: StepAsideJudge = Steps(aside, raise),
      ir: IrGlowFinder? = null,
   ) = LockFlow(judge, steps, ir) { _, _, _ -> PixelShift.NONE }

   // ----- Plays the first move and then the second, both on time.
   private fun LockFlow.bothMoves(dark: LumaFrame? = null): LockResult? {
      assertNull(finish(frame, listOf(ready), dark, null, LATE))
      return finish(frame, listOf(ready), dark, null, 2 * LATE)
   }

   private fun glint(id: Int, pairs: Int, point: Boolean = true) = Candidate(
      id, 2f, 2f, 1f, VisionConstants.LOCK_MIN_BLINK_SCORE, pairs, point,
   )

   private val ready = glint(1, VisionConstants.LOCK_MIN_BLINK_PAIRS)

   @Test
   fun weakOrWideGlintsDoNotStart() {
      val flow = flow()
      val weak = glint(1, VisionConstants.LOCK_MIN_BLINK_PAIRS - 1)
      val wide = glint(2, VisionConstants.LOCK_MIN_BLINK_PAIRS, point = false)
      assertNull(flow.maybeStart(listOf(weak, wide), frame, 0L))
      assertFalse(flow.busy)
   }

   @Test
   fun waitsForTheStepAsideThenLocks() {
      val flow = flow()
      assertNotNull(flow.maybeStart(listOf(ready), frame, 0L))
      assertFalse(flow.due(FlowConstants.STEP_ASIDE_WAIT_MS - 1))
      assertTrue(flow.due(FlowConstants.STEP_ASIDE_WAIT_MS))
      val r = flow.bothMoves()
      assertEquals(LockLevel.LOCKED, r?.level)
      assertFalse(flow.busy)
   }

   @Test
   fun testedGlintIsNotTestedAgainUntilReset() {
      val flow = flow()
      flow.maybeStart(listOf(ready), frame, 0L)
      flow.bothMoves()
      assertNull(flow.maybeStart(listOf(ready), frame, 0L))
      flow.reset()
      assertNotNull(flow.maybeStart(listOf(ready), frame, 0L))
   }

   @Test
   fun irIsNullWithoutFinderAndTrueWhenGlowIsClose() {
      flow().run {
         maybeStart(listOf(ready), frame, 0L)
         bothMoves(dark = frame)
      }
      assertNull(seenIr)
      val glow = IrGlowFinder { listOf(IrGlow(3f, 3f, 4, 2f)) }
      val near = flow(ir = glow)
      near.maybeStart(listOf(ready), frame, 0L)
      near.bothMoves(dark = frame)
      assertEquals(true, seenIr)
   }

   // A phone that never moved cannot lock: wait, then give up unlocked.
   @Test
   fun stillPhoneWaitsThenGivesUpWithoutALock() {
      val still = Steps(StepAsideResult(false, 0f, 0f))
      val flow = flow(still)
      flow.maybeStart(listOf(ready), frame, 0L)
      val early = FlowConstants.STEP_ASIDE_WAIT_MS
      assertNull(flow.finish(frame, listOf(ready), null, null, early))
      assertTrue(flow.busy)
      val end = FlowConstants.STEP_ASIDE_MAX_MS
      assertEquals(
         LockLevel.NONE,
         flow.finish(frame, listOf(ready), null, null, end)?.level,
      )
      assertFalse(flow.busy)
   }

   // Moving the same way twice proves nothing about a polished edge.
   @Test
   fun secondMoveInTheSameDirectionDoesNotLock() {
      val flow = flow(Steps(aside, moved(5f, 60f)))
      flow.maybeStart(listOf(ready), frame, 0L)
      assertNull(flow.bothMoves())
      assertTrue(flow.busy)
      val end = LATE + FlowConstants.STEP_ASIDE_MAX_MS
      assertEquals(
         LockLevel.NONE,
         flow.finish(frame, listOf(ready), null, null, end)?.level,
      )
   }

   // Glare on an edge survives the move aside, then slides on the raise.
   @Test
   fun glareThatSlidesOnTheSecondMoveDoesNotLock() {
      val flow = flow(Steps(aside, moved(30f, 0f, pinned = false)))
      flow.maybeStart(listOf(ready), frame, 0L)
      assertEquals(LockLevel.NONE, flow.bothMoves()?.level)
      assertFalse(flow.busy)
   }

   // Something bright is at the spot, but nothing blinks there any more.
   @Test
   fun spotThatStoppedBlinkingDoesNotLock() {
      val flow = flow()
      flow.maybeStart(listOf(ready), frame, 0L)
      val far = ready.copy(id = 9, x = 50f)
      assertNull(flow.finish(frame, listOf(far), null, null, LATE))
      assertNull(flow.firstMove)
      val end = FlowConstants.STEP_ASIDE_MAX_MS
      assertEquals(
         LockLevel.NONE,
         flow.finish(frame, listOf(far), null, null, end)?.level,
      )
   }

   private companion object {
      const val LATE = FlowConstants.STEP_ASIDE_WAIT_MS
   }
}
// ===== end LockFlowTest =====
