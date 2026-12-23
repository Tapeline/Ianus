package dev.tapeline.ianus.configuration

import org.springframework.boot.context.properties.ConfigurationProperties
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.time.Duration

@ConfigurationProperties(prefix = "connect.intent")
data class IntentConfiguration(
    val ttl: Duration,
    val signingPrivateKey: RSAPrivateKey,
    val signingPublicKey: RSAPublicKey,
)
