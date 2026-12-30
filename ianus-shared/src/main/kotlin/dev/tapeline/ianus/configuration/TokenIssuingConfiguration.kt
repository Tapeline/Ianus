package dev.tapeline.ianus.configuration

import com.nimbusds.jose.EncryptionMethod
import com.nimbusds.jose.JWEAlgorithm
import com.nimbusds.jose.JWSAlgorithm
import org.springframework.boot.context.properties.ConfigurationProperties
import java.security.interfaces.RSAPublicKey

val RS_TOKEN_SIGNING_ALGORITHM: JWSAlgorithm = JWSAlgorithm.RS256
const val RS_TOKEN_SIGNING_ALGORITHM_STR = "RS256"
const val RS_TOKEN_SIGNING_ALGORITHM_FAMILY = "RSA"

val ENCRYPTION_ALGORITHM: JWEAlgorithm = JWEAlgorithm.A256GCMKW
val ENCRYPTION_MODE: EncryptionMethod = EncryptionMethod.A256GCM

fun RSAPublicKey.publicKeyId() = "pub-rsa-${modulus.hashCode().toHexString()}"

@ConfigurationProperties(prefix = "issuer")
data class TokenIssuingConfiguration(
    val issuer: String,
)
