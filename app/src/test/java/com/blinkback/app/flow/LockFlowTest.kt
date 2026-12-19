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
   private val pinned = object : StepAsideJudge {
      override fun judge(
         before: LumaFrame,
         after: LumaFrame,
         candidate: Candidate,
      ) = StepAsideResult(true, 0f, 1f)
   }

   private fun glint(id: Int, pairs: Int, point: Boolean = true) = Candidate(
      id, 2f, 2f, 1f, VisionConstants.LOCK_MIN_BLINK_SCORE, pairs, point,
   )

   private val ready = glint(1, VisionConstants.LOCK_MIN_BLINK_PAIRS)

   @Test
   fun weakOrWideGlintsDoNotStart() {
      val flow = LockFlow(judge, pinned, null)
      val weak = glint(1, VisionConstants.LOCK_MIN_BLINK_PAIRS - 1)
      val wide = glint(2, VisionConstants.LOCK_MIN_BLINK_PAIRS, point = false)
      assertNull(flow.maybeStart(listOf(weak, wide), frame, 0L))
      assertFalse(flow.busy)
   }

   @Test
   fun waitsForTheStepAsideThenLocks() {
      val flow = LockFlow(judge, pinned, null)
      assertNotNull(flow.maybeStart(listOf(ready), frame, 0L))
      assertFalse(flow.due(FlowConstants.STEP_ASIDE_WAIT_MS - 1))
      assertTrue(flow.due(FlowConstants.STEP_ASIDE_WAIT_MS))
      val r = flow.finish(frame, null, null, LATE)
      assertEquals(LockLevel.LOCKED, r?.level)
      assertFalse(flow.busy)
   }

   @Test
   fun testedGlintIsNotTestedAgainUntilReset() {
      val flow = LockFlow(judge, pinned, null)
      flow.maybeStart(listOf(ready), frame, 0L)
      flow.finish(frame, null, null, LATE)
      assertNull(flow.maybeStart(listOf(ready), frame, 0L))
      flow.reset()
      assertNotNull(flow.maybeStart(listOf(ready), frame, 0L))
   }

   @Test
   fun irIsNullWithoutFinderAndTrueWhenGlowIsClose() {
      LockFlow(judge, pinned, null).run {
         maybeStart(listOf(ready), frame, 0L)
         finish(frame, frame, null, LATE)
      }
      assertNull(seenIr)
      val glow = IrGlowFinder { listOf(IrGlow(3f, 3f, 4, 2f)) }
      val near = LockFlow(judge, pinned, glow)
      near.maybeStart(listOf(ready), frame, 0L)
      near.finish(frame, frame, null, LATE)
      assertEquals(true, seenIr)
   }

   // A phone that never moved cannot lock: wait, then give up unlocked.
   @Test
   fun stillPhoneWaitsThenGivesUpWithoutALock() {
      val still = object : StepAsideJudge {
         override fun judge(
            before: LumaFrame,
            after: LumaFrame,
            candidate: Candidate,
         ) = StepAsideResult(false, 0f, 0f)
      }
      val flow = LockFlow(judge, still, null)
      flow.maybeStart(listOf(ready), frame, 0L)
      val early = FlowConstants.STEP_ASIDE_WAIT_MS
      assertNull(flow.finish(frame, null, null, early))
      assertTrue(flow.busy)
      val end = FlowConstants.STEP_ASIDE_MAX_MS
      assertEquals(
         LockLevel.NONE, flow.finish(frame, null, null, end)?.level,
      )
      assertFalse(flow.busy)
   }

   private companion object {
      const val LATE = FlowConstants.STEP_ASIDE_WAIT_MS
   }
}
// ===== end LockFlowTest =====
