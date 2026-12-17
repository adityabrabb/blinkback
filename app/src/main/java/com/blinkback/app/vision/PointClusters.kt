// =======================================================================
// PointClusters.kt
// Groups points that sit close together (single linkage): LEDs on one
// night-vision board end up in one group, stray points elsewhere in
// the room in their own.
// =======================================================================
package com.blinkback.app.vision

import kotlin.math.hypot

// -----------------------------------------------------------------------
// A point to cluster, in frame pixels.
// -----------------------------------------------------------------------
data class Point2(val x: Float, val y: Float)

// -----------------------------------------------------------------------
// Union-find clustering. Pure.
// -----------------------------------------------------------------------
object PointClusters {
   // --------------------------------------------------------------------
   // Clusters of points where each point is within linkPx of at least
   // one other point of its cluster. Every point lands in exactly one
   // cluster; order follows the first point of each cluster.
   // --------------------------------------------------------------------
   fun cluster(points: List<Point2>, linkPx: Float): List<List<Point2>> {
      val parent = IntArray(points.size) { it }
      for (i in points.indices) {
         for (j in i + 1 until points.size) {
            val d = hypot(points[i].x - points[j].x, points[i].y - points[j].y)
            if (d <= linkPx) union(parent, i, j)
         }
      }
      val groups = LinkedHashMap<Int, MutableList<Point2>>()
      for (i in points.indices) {
         groups.getOrPut(root(parent, i)) { ArrayList() }.add(points[i])
      }
      return groups.values.toList()
   }

   // --------------------------------------------------------------------
   // Root of i, halving the path as it goes (side effect on `parent`,
   // the scratch array owned by cluster()).
   // --------------------------------------------------------------------
   private fun root(parent: IntArray, i: Int): Int {
      var r = i
      while (parent[r] != r) {
         parent[r] = parent[parent[r]]
         r = parent[r]
      }
      return r
   }

   // --------------------------------------------------------------------
   // Joins the sets of a and b (side effect on `parent`).
   // --------------------------------------------------------------------
   private fun union(parent: IntArray, a: Int, b: Int) {
      val ra = root(parent, a)
      val rb = root(parent, b)
      if (ra != rb) parent[rb] = ra
   }
}
// ===== end PointClusters =====
