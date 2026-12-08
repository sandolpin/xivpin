package com.sandolpin.xivpin.core.network

import com.sandolpin.xivpin.data.remote.dto.AuthTokenResponse
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/** oauth.secure.pixiv.net 向け。トークンの取得と更新だけを担当する。 */
interface PixivAuthApi {

    @FormUrlEncoded
    @POST("auth/token")
    suspend fun authorizationCode(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("grant_type") grantType: String,
        @Field("code") code: String,
        @Field("code_verifier") codeVerifier: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("include_policy") includePolicy: Boolean,
    ): AuthTokenResponse

    @FormUrlEncoded
    @POST("auth/token")
    suspend fun refresh(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("grant_type") grantType: String,
        @Field("refresh_token") refreshToken: String,
        @Field("include_policy") includePolicy: Boolean,
    ): AuthTokenResponse
}
