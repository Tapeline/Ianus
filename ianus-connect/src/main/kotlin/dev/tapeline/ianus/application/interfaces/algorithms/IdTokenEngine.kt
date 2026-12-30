package dev.tapeline.ianus.application.interfaces.algorithms

import dev.tapeline.ianus.domain.idtoken.IdTokenClaims

interface IdTokenEngine {

    fun createIdToken(claims: IdTokenClaims): String

}