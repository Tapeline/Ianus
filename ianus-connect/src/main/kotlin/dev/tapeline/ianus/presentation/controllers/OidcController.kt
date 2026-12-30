package dev.tapeline.ianus.presentation.controllers

import com.nimbusds.jose.util.Base64URL
import dev.tapeline.ianus.application.interfaces.environment.Clock
import dev.tapeline.ianus.application.interfaces.persistence.AccessGrantRepository
import dev.tapeline.ianus.application.interfaces.persistence.UserInfoFetcher
import dev.tapeline.ianus.configuration.AuthorisationCodeConfiguration
import dev.tapeline.ianus.configuration.RS_TOKEN_SIGNING_ALGORITHM_FAMILY
import dev.tapeline.ianus.configuration.RS_TOKEN_SIGNING_ALGORITHM_STR
import dev.tapeline.ianus.configuration.TokenIssuingConfiguration
import dev.tapeline.ianus.configuration.publicKeyId
import dev.tapeline.ianus.domain.grant.AccessToken
import dev.tapeline.ianus.presentation.openapi.api.OpenIdConnect10Api
import dev.tapeline.ianus.presentation.openapi.model.Jwk
import dev.tapeline.ianus.presentation.openapi.model.Jwks
import dev.tapeline.ianus.presentation.openapi.model.OauthUserInfoResponse
import dev.tapeline.ianus.presentation.openapi.model.OidConfig
import org.springframework.beans.factory.ObjectProvider
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import java.security.interfaces.RSAPublicKey

@RestController
class OidcController(
    private val tokenIssuingConfig: TokenIssuingConfiguration,
    private val autorisationCodeConfig: AuthorisationCodeConfiguration,
    private val accessGrants: AccessGrantRepository,
    private val clock: Clock,
    private val userInfoFetcherProvider: ObjectProvider<UserInfoFetcher>,
) : OpenIdConnect10Api {

    override fun getApiV1Oauth2Userinfo(): ResponseEntity<OauthUserInfoResponse>? {
        val request = (RequestContextHolder.currentRequestAttributes() as ServletRequestAttributes).request
        val authorization = request.getHeader(HttpHeaders.AUTHORIZATION) ?: return unauthorized()
        val token = authorization.removePrefix("Bearer ").trim()
        if (token.isEmpty() || authorization == token) return unauthorized()

        val grant = accessGrants.getGrant(AccessToken(token)) ?: return unauthorized()
        if (grant.revoked || clock.now() > grant.expiresAt) return unauthorized()
        if (grant.scopes.none { it.isOIDC }) return unauthorized()

        val claims = userInfoFetcherProvider.getObject()?.fetch(grant.userId) ?: return unauthorized()
        return ResponseEntity.status(HttpStatus.OK)
            .body(
                OauthUserInfoResponse(
                    claims.userId.value,
                    claims.username,
                    null,
                    null,
                    claims.email,
                    null
                )
            )
    }

    private fun unauthorized(): ResponseEntity<OauthUserInfoResponse> =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

    override fun getApiV1Oauth2Jwks(): ResponseEntity<Jwks> =
        ResponseEntity.status(200).body(
            Jwks(
                arrayOf(
                    autorisationCodeConfig.signingPublicKey.toJwk()
                )
            )
        )

    override fun getWellKnownOpenidConfiguration(): ResponseEntity<OidConfig> =
        ResponseEntity.status(200).body(
            OidConfig(
                tokenIssuingConfig.issuer,
                "${tokenIssuingConfig.issuer}/api/v1/oauth2/authorize",
                "${tokenIssuingConfig.issuer}/api/v1/oauth2/token",
                "${tokenIssuingConfig.issuer}/api/v1/oauth2/userinfo",
                "${tokenIssuingConfig.issuer}/api/v1/oauth2/jwks",
                arrayOf("openid"),
                arrayOf("code"),
                arrayOf("public"),
                arrayOf(RS_TOKEN_SIGNING_ALGORITHM_STR)
            )
        )

}

private fun RSAPublicKey.toJwk() =
    Jwk(
        RS_TOKEN_SIGNING_ALGORITHM_FAMILY,
        publicKeyId(),
        "sig",
        RS_TOKEN_SIGNING_ALGORITHM_STR,
        Base64URL.encode(modulus).toString(),
        Base64URL.encode(publicExponent).toString()
    )