package dev.tapeline.ianus.bootstrap

import dev.tapeline.ianus.application.interfaces.persistence.UserInfoFetcher
import dev.tapeline.ianus.application.interfaces.persistence.UserStorage
import dev.tapeline.ianus.domain.user.UserId
import dev.tapeline.ianus.domain.userinfo.UserInfoClaims
import org.springframework.stereotype.Component

@Component
class SpringUserInfoFetcher(
    private val users: UserStorage,
) : UserInfoFetcher {

    override fun fetch(userId: UserId) =
        users.getUser(userId)?.run {
            UserInfoClaims(
                userId = id,
                username = username.value,
                email = email?.value
            )
        }

}
