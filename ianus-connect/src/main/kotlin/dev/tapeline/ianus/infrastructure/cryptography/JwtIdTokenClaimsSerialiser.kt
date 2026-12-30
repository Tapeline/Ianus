package dev.tapeline.ianus.infrastructure.cryptography

import com.nimbusds.jwt.JWTClaimsSet
import dev.tapeline.ianus.domain.idtoken.IdTokenClaims
import java.util.Date

class JwtIdTokenClaimsSerialiser : ClaimsSerialiser<IdTokenClaims> {

    override fun serialiseClaims(claims: IdTokenClaims) =
        JWTClaimsSet.Builder()
            .issuer(claims.issuer)
            .subject(claims.userId.value)
            .audience(claims.appId.value)
            .claim("nonce", claims.nonce)
            .issueTime(Date.from(claims.issuedAt))
            .expirationTime(Date.from(claims.expiresAt))
            .build()

    override fun deserialiseClaims(claims: JWTClaimsSet): IdTokenClaims =
        throw UnsupportedOperationException("ID tokens are never deserialised")

}
