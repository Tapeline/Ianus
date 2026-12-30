package dev.tapeline.ianus.application.interfaces.persistence

import dev.tapeline.ianus.domain.user.UserId
import dev.tapeline.ianus.domain.userinfo.UserInfoClaims

interface UserInfoFetcher {

    fun fetch(userId: UserId): UserInfoClaims?

}
