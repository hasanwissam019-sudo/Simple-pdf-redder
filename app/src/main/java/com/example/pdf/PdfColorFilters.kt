package com.example.pdf

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

object PdfColorFilters {
  /**
   * GPU-accelerated Smart Dark Inversion matrix:
   * Combines soft luminance inversion (mapping pure white #FFFFFF -> #141418 obsidian paper
   * and pure black #000000 -> #E4E4EA soft alabaster ink) with a 180-degree hue rotation so
   * colored diagrams, highlights, and links keep their original hue family in dark mode.
   */
  val SmartDark: ColorFilter by lazy {
    val scale = -0.815f
    val offset = 228f

    // 180-degree hue rotation matrix (Rec.709 luminance weights)
    val h00 = -0.574f
    val h01 = 1.430f
    val h02 = 0.144f

    val h10 = 0.426f
    val h11 = 0.430f
    val h12 = 0.144f

    val h20 = 0.426f
    val h21 = 1.430f
    val h22 = -0.856f

    ColorFilter.colorMatrix(
      ColorMatrix(
        floatArrayOf(
          h00 * scale, h01 * scale, h02 * scale, 0f, offset,
          h10 * scale, h11 * scale, h12 * scale, 0f, offset,
          h20 * scale, h21 * scale, h22 * scale, 0f, offset + 4f,
          0f, 0f, 0f, 1f, 0f,
        )
      )
    )
  }
}
