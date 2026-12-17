// =======================================================================
// AgentStep.kt
// One decision of the sweep planner, with the reason in plain words.
// The list of these is the agent's step log: it shows a reviewer why
// the sweep went where it went, not just where.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.Spot

// -----------------------------------------------------------------------
//   seq         order of the decision in the sweep, from 0
//   stepIndex   plan position of the spot it belongs to; equals the
//               plan size for the closing DONE decision
//   spot        the spot the user is sent to or kept at; null once the
//               sweep is done
//   event       what triggered it; null for the opening decision
//   decision    what the planner chose
//   reason      why, e.g. "next: mirror, because it faces the shower"
// -----------------------------------------------------------------------
data class AgentStep(
   val seq: Int,
   val stepIndex: Int,
   val spot: Spot?,
   val event: PlanEvent?,
   val decision: Decision,
   val reason: String,
)
// ===== end AgentStep =====
