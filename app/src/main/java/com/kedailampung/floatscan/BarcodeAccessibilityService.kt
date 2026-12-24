package com.kedailampung.floatscan

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BarcodeAccessibilityService : AccessibilityService() {

    companion object {
        var instance: BarcodeAccessibilityService? = null
        private var lastFocusedNode: AccessibilityNodeInfo? = null

        fun fillLastField(text: String): Boolean {
            val node = lastFocusedNode ?: return false
            return try {
                val args = Bundle().apply {
                    putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        text
                    )
                }
                node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            } catch (_: Exception) {
                false
            }
        }

        fun goBackToPreviousApp(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val source = event?.source ?: return
        if (source.isEditable) {
            lastFocusedNode = source
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        lastFocusedNode = null
    }
}
