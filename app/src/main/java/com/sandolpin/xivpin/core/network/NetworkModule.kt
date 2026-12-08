package com.sandolpin.xivpin.core.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.sandolpin.xivpin.BuildConfig
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TIMEOUT_SECONDS = 30L

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun baseClient(): OkHttpClient.Builder =
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)

    private fun loggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
        }

    /** 認証API用。Authenticatorを付けない(更新処理の中で自分自身を呼ぶ循環を避ける)。 */
    @Provides
    @Singleton
    @Named("auth")
    fun provideAuthClient(header: PixivHeaderInterceptor): OkHttpClient =
        baseClient()
            .addInterceptor(header)
            .apply { if (BuildConfig.DEBUG) addInterceptor(loggingInterceptor()) }
            .build()

    /** アプリAPI用。ヘッダー、アクセストークン、401時の自動更新を付ける。 */
    @Provides
    @Singleton
    @Named("api")
    fun provideApiClient(
        header: PixivHeaderInterceptor,
        authInterceptor: AuthInterceptor,
        authenticator: TokenAuthenticator,
    ): OkHttpClient =
        baseClient()
            .addInterceptor(header)
            .addInterceptor(authInterceptor)
            .authenticator(authenticator)
            .apply { if (BuildConfig.DEBUG) addInterceptor(loggingInterceptor()) }
            .build()

    /** 画像用。Refererを付ける。Coilがこのクライアントを使う。 */
    @Provides
    @Singleton
    @Named("image")
    fun provideImageClient(referer: ImageRefererInterceptor): OkHttpClient =
        baseClient()
            .addInterceptor(referer)
            .build()

    @Provides
    @Singleton
    fun providePixivAuthApi(@Named("auth") client: OkHttpClient, json: Json): PixivAuthApi =
        Retrofit.Builder()
            .baseUrl(PixivConstants.OAUTH_BASE)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PixivAuthApi::class.java)

    @Provides
    @Singleton
    fun providePixivApiService(@Named("api") client: OkHttpClient, json: Json): PixivApiService =
        Retrofit.Builder()
            .baseUrl(PixivConstants.APP_API_BASE)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PixivApiService::class.java)
}
