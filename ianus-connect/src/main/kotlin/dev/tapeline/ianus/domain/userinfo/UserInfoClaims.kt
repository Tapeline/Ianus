package dev.tapeline.ianus.domain.userinfo

import dev.tapeline.ianus.domain.user.UserId

data class UserInfoClaims(
    val userId: UserId,
    val username: String,
    val email: String?,
)
