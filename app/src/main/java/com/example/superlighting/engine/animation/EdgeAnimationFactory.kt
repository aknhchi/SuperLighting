package com.example.superlighting.engine.animation

import com.example.superlighting.engine.AnimDirection

object EdgeAnimationFactory {
    fun create(direction: AnimDirection): EdgeAnimationStrategy {
        return when (direction) {
            AnimDirection.CLOCKWISE -> RotatingSweepStrategy(clockwise = true)
            AnimDirection.COUNTER_CLOCKWISE -> RotatingSweepStrategy(clockwise = false)
            AnimDirection.TOP_RIGHT_TO_BOTTOM_LEFT -> SlidingLinearStrategy(-1f, 1f)
            AnimDirection.BOTTOM_LEFT_TO_TOP_RIGHT -> SlidingLinearStrategy(1f, -1f)
            AnimDirection.BOTTOM_TO_TOP -> SlidingLinearStrategy(0f, -1f)
            AnimDirection.TOP_TO_BOTTOM -> SlidingLinearStrategy(0f, 1f)
            AnimDirection.FLICKER -> FlickerSweepStrategy
            AnimDirection.SNAKE -> SnakeSweepStrategy
        }
    }
}
