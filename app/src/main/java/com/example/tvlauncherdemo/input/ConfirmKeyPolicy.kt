package com.example.tvlauncherdemo.input

object ConfirmKeyPolicy {
    private val confirmKeys = setOf(23, 66, 160)

    fun isConfirmKey(keyCode: Int) = keyCode in confirmKeys
}
