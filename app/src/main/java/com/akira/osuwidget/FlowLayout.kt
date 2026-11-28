package com.akira.osuwidget

import android.content.Context
import android.view.View
import android.view.ViewGroup
import kotlin.math.max

class FlowLayout(context: Context) : ViewGroup(context) {
    private val spacing: Int = (8 * resources.displayMetrics.density).toInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = View.MeasureSpec.getSize(widthMeasureSpec)
        var rowWidth = 0
        var rowHeight = 0
        var totalHeight = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            measureChild(child, widthMeasureSpec, heightMeasureSpec)
            val cw = child.measuredWidth
            val ch = child.measuredHeight
            if (rowWidth > 0 && rowWidth + spacing + cw > width) {
                totalHeight += rowHeight + spacing
                rowWidth = cw
                rowHeight = ch
            } else {
                rowWidth += (if (rowWidth > 0) spacing else 0) + cw
                rowHeight = max(rowHeight, ch)
            }
        }
        totalHeight += rowHeight
        setMeasuredDimension(
            View.resolveSize(width, widthMeasureSpec),
            View.resolveSize(totalHeight, heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        var x = 0
        var y = 0
        var rowHeight = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            val cw = child.measuredWidth
            val ch = child.measuredHeight
            if (x > 0 && x + cw > width) {
                x = 0
                y += rowHeight + spacing
                rowHeight = 0
            }
            child.layout(x, y, x + cw, y + ch)
            x += cw + spacing
            rowHeight = max(rowHeight, ch)
        }
    }
}
