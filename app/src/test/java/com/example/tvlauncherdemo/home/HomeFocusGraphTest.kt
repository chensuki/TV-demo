package com.example.tvlauncherdemo.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFocusGraphTest {
    @Test
    fun `moves left and right within each row including boundaries`() {
        val horizontalTransitions = listOf(
            0 to (0 to 1),
            1 to (0 to 2),
            2 to (1 to 3),
            3 to (2 to 3),
            4 to (4 to 5),
            5 to (4 to 6),
            6 to (5 to 7),
            7 to (6 to 8),
            8 to (7 to 8),
        )

        horizontalTransitions.forEach { (current, destinations) ->
            assertEquals(destinations.first, HomeFocusGraph.move(current, Direction.LEFT))
            assertEquals(destinations.second, HomeFocusGraph.move(current, Direction.RIGHT))
        }
    }

    @Test
    fun `moves up and down between rows including boundaries`() {
        val verticalTransitions = listOf(
            0 to (0 to 4),
            1 to (1 to 5),
            2 to (2 to 7),
            3 to (3 to 8),
            4 to (0 to 4),
            5 to (1 to 5),
            6 to (1 to 6),
            7 to (2 to 7),
            8 to (3 to 8),
        )

        verticalTransitions.forEach { (current, destinations) ->
            assertEquals(destinations.first, HomeFocusGraph.move(current, Direction.UP))
            assertEquals(destinations.second, HomeFocusGraph.move(current, Direction.DOWN))
        }
    }

    @Test
    fun `keeps invalid current index unchanged`() {
        listOf(-1, 9, Int.MIN_VALUE, Int.MAX_VALUE).forEach { current ->
            Direction.entries.forEach { direction ->
                assertEquals(current, HomeFocusGraph.move(current, direction))
            }
        }
    }
}
