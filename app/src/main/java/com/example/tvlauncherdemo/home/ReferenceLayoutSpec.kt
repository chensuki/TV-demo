package com.example.tvlauncherdemo.home

data class IntBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int
        get() = right - left
    val height: Int
        get() = bottom - top
}

data class ReferenceViewport(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
)

object ReferenceLayoutSpec {
    const val WIDTH = 1280
    const val HEIGHT = 720
    const val REFLECTION_HEIGHT = 46
    const val INITIAL_FOCUS_INDEX = 8

    val brandBounds = listOf(
        IntBounds(122, 132, 371, 433),
        IntBounds(384, 132, 634, 433),
        IntBounds(646, 132, 895, 433),
        IntBounds(908, 132, 1158, 433),
    )

    val functionBounds = listOf(120, 330, 540, 750, 960).map { left ->
        IntBounds(left, 516, left + 201, 638)
    }

    fun viewport(actualWidth: Int, actualHeight: Int): ReferenceViewport {
        require(actualWidth > 0 && actualHeight > 0)
        val scale = minOf(
            actualWidth / WIDTH.toFloat(),
            actualHeight / HEIGHT.toFloat(),
        )
        return ReferenceViewport(
            scale = scale,
            offsetX = (actualWidth - WIDTH * scale) / 2f,
            offsetY = (actualHeight - HEIGHT * scale) / 2f,
        )
    }
}
