package com.example.tvlauncherdemo.input

object HomeInputPolicy {
    private const val ACTION_DOWN = 0
    const val ALL_APPS_KEY_CODE = 82
    const val MY_APPS_INDEX = 7

    fun shouldOpenAllApps(
        action: Int,
        keyCode: Int,
        repeatCount: Int,
        focusedIndex: Int,
    ): Boolean {
        if (action != ACTION_DOWN || repeatCount != 0) return false
        return keyCode == ALL_APPS_KEY_CODE ||
            (focusedIndex == MY_APPS_INDEX && ConfirmKeyPolicy.isConfirmKey(keyCode))
    }
}
