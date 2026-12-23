package dev.tapeline.ianus.configuration

import org.springframework.boot.context.properties.ConfigurationProperties
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.time.Duration

@ConfigurationProperties(prefix = "account.2fa")
data class TwoFactorConfiguration(
    val verificationTtl: Duration,
    val persistentTtl: Duration,
    val signingPrivateKey: RSAPrivateKey,
    val signingPublicKey: RSAPublicKey,
    val encryptionKey: String,
)
