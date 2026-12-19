package id.gulamacro.service

import android.view.accessibility.AccessibilityNodeInfo
import id.gulamacro.plugins.actions.ScreenItem

class NodeItem(private val node: AccessibilityNodeInfo) : ScreenItem {
    override val packageName get() = node.packageName?.toString()
    override val labels get() = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
    override val visible get() = node.isVisibleToUser
    override val enabled get() = node.isEnabled
    override val clickable get() = node.isClickable
    override val children
        get() = (0 until node.childCount).asSequence().mapNotNull { node.getChild(it) }.map(::NodeItem)

    override fun click() = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
}
