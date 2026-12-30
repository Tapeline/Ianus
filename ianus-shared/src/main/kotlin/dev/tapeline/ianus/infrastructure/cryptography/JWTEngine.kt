package dev.tapeline.ianus.infrastructure.cryptography

import com.nimbusds.jose.*
import com.nimbusds.jose.crypto.AESDecrypter
import com.nimbusds.jose.crypto.AESEncrypter
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jwt.SignedJWT
import dev.tapeline.ianus.configuration.ENCRYPTION_MODE
import dev.tapeline.ianus.configuration.ENCRYPTION_ALGORITHM
import dev.tapeline.ianus.configuration.RS_TOKEN_SIGNING_ALGORITHM
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.text.ParseException

class JWTEngine<ClaimsT>(
    private val serialiser: ClaimsSerialiser<ClaimsT>,
    private val signingPrivateKey: RSAPrivateKey,
    private val signingPublicKey: RSAPublicKey,
    private val encryptionKey: String = "",
    private val signingAlgorithm: JWSAlgorithm = RS_TOKEN_SIGNING_ALGORITHM,
    private val encryptionAlgorithm: JWEAlgorithm = ENCRYPTION_ALGORITHM,
    private val encryptionMethod: EncryptionMethod = ENCRYPTION_MODE,
    private val keyId: String? = null,
) {
    private val encryptionKeyByteArray = encryptionKey.toByteArray()

    private fun jwsHeader() =
        JWSHeader.Builder(signingAlgorithm)
            .keyID(keyId)
            .build()

    fun createEncryptedToken(claims: ClaimsT): String {
        val claims = serialiser.serialiseClaims(claims)

        val signedJWT = SignedJWT(jwsHeader(), claims)
        signedJWT.sign(RSASSASigner(signingPrivateKey))

        val jwe = JWEObject(JWEHeader(encryptionAlgorithm, encryptionMethod), Payload(signedJWT))
        jwe.encrypt(AESEncrypter(encryptionKeyByteArray))

        return jwe.serialize()
    }

    fun verifyAndExtractEncryptedClaims(token: String): ClaimsT {
        try {
            val jweObject = JWEObject.parse(token)
            jweObject.decrypt(AESDecrypter(encryptionKeyByteArray))

            val signedJWT = jweObject.payload.toSignedJWT()
                ?: throw CannotDeserialiseTokenException()

            if (!signedJWT.verify(RSASSAVerifier(signingPublicKey)))
                throw CannotDeserialiseTokenException()

            return serialiser.deserialiseClaims(signedJWT.jwtClaimsSet)
        } catch (e: Exception) {
            when (e) {
                is ParseException, is JOSEException -> throw CannotDeserialiseTokenException()
                else -> throw e
            }
        }
    }

    fun createOpenToken(claims: ClaimsT): String {
        val claims = serialiser.serialiseClaims(claims)

        val signedJWT = SignedJWT(jwsHeader(), claims)
        signedJWT.sign(RSASSASigner(signingPrivateKey))

        return signedJWT.serialize()
    }

    fun verifyAndExtractOpenClaims(token: String): ClaimsT {
        try {
            val jwt = SignedJWT.parse(token)

            if (!jwt.verify(RSASSAVerifier(signingPublicKey)))
                throw CannotDeserialiseTokenException()

            return serialiser.deserialiseClaims(jwt.jwtClaimsSet)
        } catch (e: Exception) {
            when (e) {
                is ParseException, is JOSEException -> throw CannotDeserialiseTokenException()
                else -> throw e
            }
        }
    }

}
