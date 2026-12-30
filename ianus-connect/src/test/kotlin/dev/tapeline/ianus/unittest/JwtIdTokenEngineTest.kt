package dev.tapeline.ianus.unittest

import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jwt.SignedJWT
import dev.tapeline.ianus.configuration.AuthorisationCodeConfiguration
import dev.tapeline.ianus.configuration.publicKeyId
import dev.tapeline.ianus.domain.app.AppId
import dev.tapeline.ianus.domain.idtoken.IdTokenClaims
import dev.tapeline.ianus.domain.user.UserId
import dev.tapeline.ianus.infrastructure.cryptography.JwtIdTokenEngine
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.time.Duration
import java.time.Instant

class JwtIdTokenEngineTest : StringSpec({

    val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    val config = AuthorisationCodeConfiguration(
        ttl = Duration.ofMinutes(5),
        signingPrivateKey = keyPair.private as RSAPrivateKey,
        signingPublicKey = keyPair.public as RSAPublicKey,
    )
    val engine = JwtIdTokenEngine(config)

    "issued id token carries standard OIDC claims and is signed with the JWKS key" {
        val issuedAt = Instant.parse("2026-01-01T00:00:00Z")
        val token = engine.createIdToken(
            IdTokenClaims(
                issuer = "http://localhost:8080",
                appId = AppId("dockerclient"),
                userId = UserId("user-1"),
                nonce = "nonce-123",
                issuedAt = issuedAt,
                expiresAt = issuedAt.plusSeconds(3600),
            )
        )

        val jwt = SignedJWT.parse(token)
        jwt.header.algorithm.name shouldBe "RS256"
        jwt.header.keyID shouldBe config.signingPublicKey.publicKeyId()
        jwt.verify(RSASSAVerifier(config.signingPublicKey)) shouldBe true

        val claims = jwt.jwtClaimsSet
        claims.issuer shouldBe "http://localhost:8080"
        claims.subject shouldBe "user-1"
        claims.audience shouldBe listOf("dockerclient")
        claims.getStringClaim("nonce") shouldBe "nonce-123"
        claims.issueTime.toInstant() shouldBe issuedAt
        claims.expirationTime.toInstant() shouldBe issuedAt.plusSeconds(3600)
    }
})
