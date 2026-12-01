package io.github.unusul.hub.ui

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.AbsListView
import android.widget.ListView
import kotlin.math.abs

/**
 * Horizontal swipe on the rows of a ListView: the row follows the finger and, past a third of its
 * width, [onSwipe] is called with the row position and the direction. Shorter swipes spring back;
 * taps and vertical scrolling keep working.
 */
class ListSwipe private constructor(
    private val list: ListView,
    private val onSwipe: (position: Int, direction: Direction) -> Unit,
) : View.OnTouchListener {

    enum class Direction { LEFT, RIGHT }

    private val slop = ViewConfiguration.get(list.context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var position = AbsListView.INVALID_POSITION
    private var row: View? = null
    private var swiping = false
    private var startAlpha = 1f

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(view: View, event: MotionEvent): Boolean = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> start(event).let { false }
        MotionEvent.ACTION_MOVE -> move(event)
        MotionEvent.ACTION_UP -> finish(event)
        MotionEvent.ACTION_CANCEL -> cancel()
        else -> false
    }

    private fun start(event: MotionEvent) {
        downX = event.x
        downY = event.y
        swiping = false
        position = list.pointToPosition(event.x.toInt(), event.y.toInt())
        row = if (position == AbsListView.INVALID_POSITION) null else list.getChildAt(position - list.firstVisiblePosition)
        startAlpha = row?.alpha ?: 1f
    }

    private fun move(event: MotionEvent): Boolean {
        val target = row ?: return false
        val dx = event.x - downX
        if (!swiping && abs(dx) > slop && abs(dx) > abs(event.y - downY)) beginSwipe()
        if (!swiping) return false
        target.translationX = dx
        target.alpha = startAlpha * (1f - (abs(dx) / target.width).coerceAtMost(0.7f))
        return true
    }

    private fun beginSwipe() {
        swiping = true
        list.requestDisallowInterceptTouchEvent(true)
        val cancel = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        list.onTouchEvent(cancel)
        cancel.recycle()
    }

    private fun finish(event: MotionEvent): Boolean {
        val target = row
        if (!swiping || target == null) return false
        val dx = event.x - downX
        if (abs(dx) > target.width / 3f) dismiss(target, dx) else springBack(target)
        swiping = false
        return true
    }

    private fun cancel(): Boolean {
        row?.let { if (swiping) springBack(it) }
        swiping = false
        return false
    }

    private fun dismiss(target: View, dx: Float) {
        val direction = if (dx > 0) Direction.RIGHT else Direction.LEFT
        val swiped = position
        target.animate().translationX(if (dx > 0) target.width.toFloat() else -target.width.toFloat()).alpha(0f)
            .setDuration(ANIMATION_MS)
            .withEndAction { reset(target); onSwipe(swiped, direction) }
            .start()
    }

    private fun springBack(target: View) {
        target.animate().translationX(0f).alpha(startAlpha).setDuration(ANIMATION_MS).start()
    }

    private fun reset(target: View) {
        target.translationX = 0f
        target.alpha = startAlpha
    }

    companion object {
        private const val ANIMATION_MS = 150L

        @SuppressLint("ClickableViewAccessibility")
        fun attach(list: ListView, onSwipe: (position: Int, direction: Direction) -> Unit) {
            list.setOnTouchListener(ListSwipe(list, onSwipe))
        }
    }
}
