package dev.tapeline.ianus.infrastructure.cryptography

import dev.tapeline.ianus.application.interfaces.algorithms.IdTokenEngine
import dev.tapeline.ianus.configuration.AuthorisationCodeConfiguration
import dev.tapeline.ianus.configuration.publicKeyId
import dev.tapeline.ianus.domain.idtoken.IdTokenClaims
import org.springframework.stereotype.Component

@Component
class JwtIdTokenEngine(
    authCodeConfig: AuthorisationCodeConfiguration,
) : IdTokenEngine {

    private val jwtEngine = JWTEngine(
        JwtIdTokenClaimsSerialiser(),
        authCodeConfig.signingPrivateKey,
        authCodeConfig.signingPublicKey,
        keyId = authCodeConfig.signingPublicKey.publicKeyId(),
    )

    override fun createIdToken(claims: IdTokenClaims) =
        jwtEngine.createOpenToken(claims)

}
