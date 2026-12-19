package com.example.callfilter.domain.port.output

enum class PurchaseState { PURCHASED, PENDING, NONE }

interface EntitlementPort {
    suspend fun currentPurchaseState(): PurchaseState?
}
