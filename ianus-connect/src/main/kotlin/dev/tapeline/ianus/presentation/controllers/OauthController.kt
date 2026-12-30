package dev.tapeline.ianus.presentation.controllers

import dev.tapeline.ianus.application.exceptions.AppUnauthenticatedException
import dev.tapeline.ianus.application.exceptions.ExpiredAuthorisationCodeException
import dev.tapeline.ianus.application.exceptions.UnauthenticatedException
import dev.tapeline.ianus.application.usecases.authcodeflow.BeginOauthAuthorisationAction
import dev.tapeline.ianus.application.usecases.authcodeflow.BeginOauthAuthorisationDTO
import dev.tapeline.ianus.application.usecases.authcodeflow.GetOauthTokenAction
import dev.tapeline.ianus.application.usecases.authcodeflow.GetOauthTokenDTO
import dev.tapeline.ianus.domain.app.AppId
import dev.tapeline.ianus.domain.authcode.AuthorisationCode
import dev.tapeline.ianus.domain.scope.Scope
import dev.tapeline.ianus.infrastructure.cryptography.CannotDeserialiseTokenException
import dev.tapeline.ianus.presentation.RequestAppAuthenticationEnvironment
import dev.tapeline.ianus.presentation.openapi.api.Oauth20Api
import dev.tapeline.ianus.presentation.openapi.model.OauthAuthorizeRequestResponseType
import dev.tapeline.ianus.presentation.openapi.model.OauthError
import dev.tapeline.ianus.presentation.openapi.model.OauthErrorError
import dev.tapeline.ianus.presentation.openapi.model.OauthTokenRequestGrantType
import dev.tapeline.ianus.presentation.openapi.model.OauthTokenResponse
import dev.tapeline.ianus.presentation.openapi.model.ResponseType
import org.springframework.beans.factory.ObjectProvider
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import org.springframework.web.util.UriComponentsBuilder
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64
import jakarta.servlet.http.HttpServletRequest
import javax.validation.constraints.NotNull

@RestController
class OauthController(
    private val beginOauthAuthroisationProvider: ObjectProvider<BeginOauthAuthorisationAction>,
    private val getOauthTokenActionProvider: ObjectProvider<GetOauthTokenAction>
) : Oauth20Api {

    override fun getApiV1Oauth2Authorize(
        responseType: ResponseType,
        clientId: String,
        redirectUri: String,
        scope: String?,
        state: String?,
        nonce: String?
    ) = runAuthorize(clientId, redirectUri, scope, state, nonce)

    override fun postApiV1Oauth2Authorize(
        responseType: OauthAuthorizeRequestResponseType,
        clientId: String,
        redirectUri: String,
        scope: String?,
        state: String?,
        nonce: String?
    ) = runAuthorize(clientId, redirectUri, scope, state, nonce)

    private fun runAuthorize(
        clientId: String,
        redirectUri: String,
        scope: String?,
        state: String?,
        nonce: String?,
    ): ResponseEntity<Void> {
        val scopes = scope?.split(" ")?.map(::Scope)?.toSet() ?: emptySet()
        val result = try {
            beginOauthAuthroisationProvider.getObject()(BeginOauthAuthorisationDTO(
                appId = AppId(clientId),
                scopes = scopes,
                includeUserInfo = scopes.any { it.isOIDC },
                redirectUri = URI.create(redirectUri),
                state = state,
                nonce = nonce,
            ))
        } catch (e: UnauthenticatedException) {
            return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(
                    "/entrypoint/login?returnTo=" + URLEncoder.encode(currentRequest().let(::fullRequestUrl), StandardCharsets.UTF_8)
                ))
                .build()
        }
        return ResponseEntity.status(HttpStatus.FOUND)
            .location(UriComponentsBuilder.fromUriString("/oauth/consent")
                .queryParam("appName", result.appName.value)
                .queryParam("scopes", result.scopes.joinToString(
                    " ", transform = Scope::value)
                )
                .queryParam("intent", result.intentToken.value)
                .build()
                .toUri())
            .build()
    }

    override fun postApiV1Oauth2Token(
        grantType: @NotNull OauthTokenRequestGrantType?,
        code: String?,
        redirectUri: String?,
        refreshToken: String?,
        clientId: String?,
        clientSecret: String?
    ): ResponseEntity<OauthTokenResponse> {
        if (grantType != OauthTokenRequestGrantType.AUTHORIZATION_CODE)
            return oauthError(HttpStatus.BAD_REQUEST, OauthErrorError.UNSUPPORTED_GRANT_TYPE)
        if (code == null)
            return oauthError(HttpStatus.BAD_REQUEST, OauthErrorError.INVALID_REQUEST)

        val request = currentRequest()
        val credentials = clientCredentials(clientId, clientSecret, request)
        if (credentials == null)
            return oauthError(HttpStatus.UNAUTHORIZED, OauthErrorError.INVALID_CLIENT)

        val action = getOauthTokenActionProvider.getObject()
        action.appAuthenticationEnvironment = RequestAppAuthenticationEnvironment(
            AppId(credentials.first),
            credentials.second
        )
        return try {
            val result = action(GetOauthTokenDTO(AuthorisationCode(code)))
            ResponseEntity.status(HttpStatus.OK)
                .body(
                    OauthTokenResponse(
                        result.grant.token.value,
                        "Bearer",
                        result.grant.ttl.seconds.toInt(),
                        result.grant.refreshToken.value,
                        result.idToken,
                        result.grant.scopes.joinToString(" ", transform = Scope::value)
                    )
                )
        } catch (e: AppUnauthenticatedException) {
            oauthError(HttpStatus.UNAUTHORIZED, OauthErrorError.INVALID_CLIENT)
        } catch (e: ExpiredAuthorisationCodeException) {
            oauthError(HttpStatus.BAD_REQUEST, OauthErrorError.INVALID_GRANT)
        } catch (e: CannotDeserialiseTokenException) {
            oauthError(HttpStatus.BAD_REQUEST, OauthErrorError.INVALID_GRANT)
        }
    }

    private fun clientCredentials(
        clientId: String?,
        clientSecret: String?,
        request: HttpServletRequest,
    ): Pair<String, String>? {
        if (clientId != null && clientSecret != null)
            return clientId to clientSecret

        val authorization = request.getHeader(HttpHeaders.AUTHORIZATION) ?: return null
        if (!authorization.startsWith("Basic ", ignoreCase = true)) return null
        val decoded = try {
            String(Base64.getDecoder().decode(authorization.removePrefix("Basic ").trim()), StandardCharsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            return null
        }
        val separator = decoded.indexOf(':')
        if (separator < 0) return null
        return decoded.substring(0, separator) to decoded.substring(separator + 1)
    }

    private fun oauthError(status: HttpStatus, error: OauthErrorError): ResponseEntity<OauthTokenResponse> {
        @Suppress("UNCHECKED_CAST")
        return ResponseEntity.status(status)
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(OauthError(error, null)) as ResponseEntity<OauthTokenResponse>
    }

    private fun currentRequest(): HttpServletRequest =
        (RequestContextHolder.currentRequestAttributes() as ServletRequestAttributes).request

    private fun fullRequestUrl(request: HttpServletRequest): String {
        val url = request.requestURL.toString()
        val query = request.queryString
        return if (query.isNullOrEmpty()) url else "$url?$query"
    }

}