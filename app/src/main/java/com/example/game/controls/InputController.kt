package com.example.game.controls

data class DrivingInputState(
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val steer: Float = 0f,
    val handbrake: Boolean = false,
    val nitro: Boolean = false
)

class InputController {
    @Volatile
    var currentInput: DrivingInputState = DrivingInputState()
        private set

    fun update(
        throttle: Float,
        brake: Float,
        steer: Float,
        handbrake: Boolean = false,
        nitro: Boolean = false
    ) {
        currentInput = DrivingInputState(
            throttle = throttle.coerceIn(0f, 1f),
            brake = brake.coerceIn(0f, 1f),
            steer = steer.coerceIn(-1f, 1f),
            handbrake = handbrake,
            nitro = nitro
        )
    }

    fun reset() {
        currentInput = DrivingInputState()
    }
}
