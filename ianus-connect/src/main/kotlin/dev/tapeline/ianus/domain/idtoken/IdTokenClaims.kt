package dev.tapeline.ianus.domain.idtoken

import dev.tapeline.ianus.domain.app.AppId
import dev.tapeline.ianus.domain.user.UserId
import java.time.Instant

data class IdTokenClaims(
    val issuer: String,
    val appId: AppId,
    val userId: UserId,
    val nonce: String?,
    val issuedAt: Instant,
    val expiresAt: Instant,
)