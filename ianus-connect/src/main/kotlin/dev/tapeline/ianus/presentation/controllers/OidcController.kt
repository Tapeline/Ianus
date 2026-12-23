package dev.tapeline.ianus.presentation.controllers

import com.nimbusds.jose.util.Base64URL
import dev.tapeline.ianus.configuration.AuthorisationCodeConfiguration
import dev.tapeline.ianus.configuration.RS_TOKEN_SIGNING_ALGORITHM_FAMILY
import dev.tapeline.ianus.configuration.RS_TOKEN_SIGNING_ALGORITHM_STR
import dev.tapeline.ianus.configuration.TokenIssuingConfiguration
import dev.tapeline.ianus.presentation.openapi.api.OpenIdConnect10Api
import dev.tapeline.ianus.presentation.openapi.model.Jwk
import dev.tapeline.ianus.presentation.openapi.model.Jwks
import dev.tapeline.ianus.presentation.openapi.model.OauthUserInfoResponse
import dev.tapeline.ianus.presentation.openapi.model.OidConfig
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import java.security.interfaces.RSAPublicKey

@RestController
class OidcController(
    private val tokenIssuingConfig: TokenIssuingConfiguration,
    private val autorisationCodeConfig: AuthorisationCodeConfiguration,
) : OpenIdConnect10Api {
    override fun getApiV1Oauth2Userinfo(): ResponseEntity<OauthUserInfoResponse>? {
        TODO("Not yet implemented")
    }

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
                null,
                "${tokenIssuingConfig.issuer}/api/v1/oauth2/jwks",
                arrayOf("openid"),
                arrayOf("code", "id_token", "code id_token", "id_token code"),
                arrayOf("public"),
                arrayOf(RS_TOKEN_SIGNING_ALGORITHM_STR)
            )
        )

}

private fun RSAPublicKey.toJwk() =
    Jwk(
        RS_TOKEN_SIGNING_ALGORITHM_FAMILY,
        "pub-rsa-${modulus.hashCode().toHexString()}",
        "sig",
        RS_TOKEN_SIGNING_ALGORITHM_STR,
        Base64URL.encode(modulus).toString(),
        Base64URL.encode(publicExponent).toString()
    )
