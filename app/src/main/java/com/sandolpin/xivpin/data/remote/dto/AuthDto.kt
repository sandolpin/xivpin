package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
    val user: AuthUser? = null,
)

@Serializable
data class AuthUser(
    val id: String,
    val name: String = "",
    val account: String = "",
    /** アイコン。キーは px_16x16 / px_50x50 / px_170x170 など */
    @SerialName("profile_image_urls") val profileImageUrls: Map<String, String> = emptyMap(),
)
