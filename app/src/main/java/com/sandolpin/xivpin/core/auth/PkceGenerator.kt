package com.sandolpin.xivpin.core.auth

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/** PKCE用の code_verifier と code_challenge(SHA-256をBase64URL化)を作る。 */
object PkceGenerator {

    data class Pkce(val verifier: String, val challenge: String)

    private const val FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    fun generate(): Pkce {
        val random = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(random, FLAGS)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(digest, FLAGS)
        return Pkce(verifier = verifier, challenge = challenge)
    }
}
