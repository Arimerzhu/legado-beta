package io.legado.app.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import io.legado.app.data.entities.DailyReadStat
import io.legado.app.lib.theme.accentColor

class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var data: List<DailyReadStat> = emptyList()
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33000000")
        strokeWidth = 1f
    }

    fun setData(stats: List<DailyReadStat>) {
        data = stats
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val paddingBottom = 40f
        val paddingTop = 10f
        val chartHeight = h - paddingBottom - paddingTop

        val maxTime = data.maxOfOrNull { it.readTime } ?: 1L
        val barCount = data.size
        val barWidth = (w / barCount) * 0.6f
        val gap = (w / barCount) * 0.4f
        val barColor = accentColor

        data.forEachIndexed { i, stat ->
            val barHeight = if (maxTime > 0) (stat.readTime.toFloat() / maxTime) * chartHeight else 0f
            val left = i * (barWidth + gap) + gap / 2
            val top = paddingTop + chartHeight - barHeight
            val right = left + barWidth
            val bottom = paddingTop + chartHeight

            barPaint.color = barColor
            barPaint.alpha = 200
            canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, barPaint)

            // 日期标签（只显示后4位，如 "05-01"）
            textPaint.color = Color.parseColor("#66000000")
            textPaint.textSize = 22f
            val label = if (stat.date.length >= 5) stat.date.substring(5) else stat.date
            canvas.drawText(label, left + barWidth / 2, h - 4f, textPaint)

            // 时长标签（柱顶）
            if (barHeight > 30f) {
                textPaint.color = Color.parseColor("#99000000")
                textPaint.textSize = 20f
                val minutes = stat.readTime / 1000 / 60
                canvas.drawText("${minutes}m", left + barWidth / 2, top - 6f, textPaint)
            }
        }
    }
}
