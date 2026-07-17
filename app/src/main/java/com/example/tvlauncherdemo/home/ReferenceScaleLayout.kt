package com.example.tvlauncherdemo.home

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup

class ReferenceScaleLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ViewGroup(context, attrs, defStyleAttr) {
    override fun addView(child: View?, index: Int, params: LayoutParams?) {
        check(childCount == 0) {
            "ReferenceScaleLayout accepts exactly one child"
        }
        super.addView(child, index, params)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val measuredWidth = MeasureSpec.getSize(widthMeasureSpec)
        val measuredHeight = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(measuredWidth, measuredHeight)
        getChildAt(0)?.measure(
            MeasureSpec.makeMeasureSpec(ReferenceLayoutSpec.WIDTH, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(ReferenceLayoutSpec.HEIGHT, MeasureSpec.EXACTLY),
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val child = getChildAt(0) ?: return
        child.layout(0, 0, ReferenceLayoutSpec.WIDTH, ReferenceLayoutSpec.HEIGHT)
        val viewport = ReferenceLayoutSpec.viewport(right - left, bottom - top)
        child.pivotX = 0f
        child.pivotY = 0f
        child.scaleX = viewport.scale
        child.scaleY = viewport.scale
        child.translationX = viewport.offsetX
        child.translationY = viewport.offsetY
    }

    override fun generateDefaultLayoutParams(): LayoutParams =
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)

    override fun generateLayoutParams(attrs: AttributeSet): LayoutParams =
        LayoutParams(context, attrs)

    override fun generateLayoutParams(params: LayoutParams): LayoutParams =
        LayoutParams(params)

    override fun checkLayoutParams(params: LayoutParams): Boolean = true
}
