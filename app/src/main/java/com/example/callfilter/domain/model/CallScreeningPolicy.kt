package com.example.callfilter.domain.model

enum class ScreeningDecision {
    BLOCK_SPECIFIC,
    BLOCK_GLOBAL,
    ALLOW
}

data class ScreeningInput(
    val isSpecificallyBlocked: Boolean,
    val isGlobalBlockEnabled: Boolean,
    val isGlobalBlockInForce: Boolean,
    val isContact: () -> Boolean,
    val isRepeatedCall: () -> Boolean
)

object CallScreeningPolicy {
    fun decide(input: ScreeningInput): ScreeningDecision {
        if (input.isSpecificallyBlocked) return ScreeningDecision.BLOCK_SPECIFIC
        if (!input.isGlobalBlockEnabled || !input.isGlobalBlockInForce) return ScreeningDecision.ALLOW
        if (input.isRepeatedCall()) return ScreeningDecision.ALLOW
        if (input.isContact()) return ScreeningDecision.ALLOW
        return ScreeningDecision.BLOCK_GLOBAL
    }
}
