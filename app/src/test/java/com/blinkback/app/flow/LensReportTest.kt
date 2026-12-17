// =====================================================================
// LensReportTest.kt
// The verdict says honestly whether the lens model ran, where, and
// what it was trained on.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LensReportTest {
   private fun lensCheck(info: LensInfo?) =
      VerdictMaker.checks(null, null, info)
         .single { it.check == Check.LENS_MODEL }

   @Test
   fun missingModelIsUnavailable() {
      val r = lensCheck(null)
      assertEquals(CheckStatus.UNAVAILABLE, r.status)
      assertEquals(FlowConstants.NO_LENS_MODEL, r.reason)
   }

   @Test
   fun loadFailureNamesTheError() {
      val r = lensCheck(LensInfo(false, false, "real", 0, "IOException"))
      assertEquals(CheckStatus.UNAVAILABLE, r.status)
      assertTrue(r.reason.contains("IOException"))
   }

   @Test
   fun syntheticModelSaysSo() {
      val r = lensCheck(LensInfo(true, true, "synthetic", 0, ""))
      assertEquals(CheckStatus.RAN, r.status)
      assertEquals("on the GPU, trained on drawn examples only", r.reason)
   }

   @Test
   fun realCropsAreCounted() {
      val r = lensCheck(LensInfo(true, false, "real", 412, ""))
      assertEquals("on the CPU, trained on 412 real crops", r.reason)
   }
}
// ===== end LensReportTest =====
