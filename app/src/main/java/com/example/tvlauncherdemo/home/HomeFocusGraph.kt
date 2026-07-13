package com.example.tvlauncherdemo.home

enum class Direction {
    LEFT,
    RIGHT,
    UP,
    DOWN,
}

object HomeFocusGraph {
    private val transitions = mapOf(
        (0 to Direction.LEFT) to 0,
        (0 to Direction.RIGHT) to 1,
        (0 to Direction.UP) to 0,
        (0 to Direction.DOWN) to 4,
        (1 to Direction.LEFT) to 0,
        (1 to Direction.RIGHT) to 2,
        (1 to Direction.UP) to 1,
        (1 to Direction.DOWN) to 5,
        (2 to Direction.LEFT) to 1,
        (2 to Direction.RIGHT) to 3,
        (2 to Direction.UP) to 2,
        (2 to Direction.DOWN) to 7,
        (3 to Direction.LEFT) to 2,
        (3 to Direction.RIGHT) to 3,
        (3 to Direction.UP) to 3,
        (3 to Direction.DOWN) to 8,
        (4 to Direction.LEFT) to 4,
        (4 to Direction.RIGHT) to 5,
        (4 to Direction.UP) to 0,
        (4 to Direction.DOWN) to 4,
        (5 to Direction.LEFT) to 4,
        (5 to Direction.RIGHT) to 6,
        (5 to Direction.UP) to 1,
        (5 to Direction.DOWN) to 5,
        (6 to Direction.LEFT) to 5,
        (6 to Direction.RIGHT) to 7,
        (6 to Direction.UP) to 1,
        (6 to Direction.DOWN) to 6,
        (7 to Direction.LEFT) to 6,
        (7 to Direction.RIGHT) to 8,
        (7 to Direction.UP) to 2,
        (7 to Direction.DOWN) to 7,
        (8 to Direction.LEFT) to 7,
        (8 to Direction.RIGHT) to 8,
        (8 to Direction.UP) to 3,
        (8 to Direction.DOWN) to 8,
    )

    fun move(current: Int, direction: Direction): Int =
        transitions[current to direction] ?: current
}
