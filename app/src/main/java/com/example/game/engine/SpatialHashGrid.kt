package com.example.game.engine

import kotlin.math.floor

/**
 * Spatial hash grid for fast collision and perception queries without O(N^2) scans.
 */
class SpatialHashGrid<T>(private val cellSize: Float = 160f) {
  private val cells = HashMap<Long, ArrayList<T>>(128)

  fun clear() {
    for (list in cells.values) {
      list.clear()
    }
  }

  private fun key(cx: Int, cy: Int): Long = (cx.toLong() shl 32) xor (cy.toLong() and 0xFFFFFFFFL)

  fun insert(x: Float, y: Float, item: T) {
    val cx = floor(x / cellSize).toInt()
    val cy = floor(y / cellSize).toInt()
    val k = key(cx, cy)
    val bucket = cells.getOrPut(k) { ArrayList(12) }
    bucket.add(item)
  }

  fun queryRadius(x: Float, y: Float, radius: Float, out: MutableList<T>) {
    out.clear()
    val minX = floor((x - radius) / cellSize).toInt()
    val maxX = floor((x + radius) / cellSize).toInt()
    val minY = floor((y - radius) / cellSize).toInt()
    val maxY = floor((y + radius) / cellSize).toInt()
    for (cx in minX..maxX) {
      for (cy in minY..maxY) {
        val bucket = cells[key(cx, cy)] ?: continue
        out.addAll(bucket)
      }
    }
  }
}

data class SegmentRef(
  val snake: SnakeEntity,
  val index: Int,
  val x: Float,
  val y: Float,
)

class ObjectPool<T>(
  private val capacity: Int,
  private val factory: () -> T,
  private val isActive: (T) -> Boolean,
) {
  val items: ArrayList<T> = ArrayList<T>(capacity).apply {
    repeat(capacity) { add(factory()) }
  }
  private var cursor = 0

  fun acquire(): T {
    // Scan from cursor for an inactive item first
    for (i in 0 until capacity) {
      val idx = (cursor + i) % capacity
      val candidate = items[idx]
      if (!isActive(candidate)) {
        cursor = (idx + 1) % capacity
        return candidate
      }
    }
    // Overwrite oldest slot if full
    val fallback = items[cursor]
    cursor = (cursor + 1) % capacity
    return fallback
  }

  fun clearAll(deactivate: (T) -> Unit) {
    for (item in items) {
      deactivate(item)
    }
    cursor = 0
  }
}
