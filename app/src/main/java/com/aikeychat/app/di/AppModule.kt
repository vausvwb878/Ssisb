package com.aikeychat.app.di

import android.content.Context
import com.aikeychat.app.data.security.EncryptedPrefs
import com.aikeychat.app.data.remote.ChatStreamClient
import com.aikeychat.app.data.remote.ApiService
import com.aikeychat.app.data.repository.ChatRepository
import com.aikeychat.app.data.repository.ModelRepository
import com.aikeychat.app.data.repository.ProviderRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().setLenient().create()

    @Provides
    @Singleton
    fun provideOkHttpClient(logging: HttpLoggingInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY)

    @Provides
    @Singleton
    fun provideRetrofit(gson: Gson, client: OkHttpClient): Retrofit.Builder =
        Retrofit.Builder()
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(client)

    @Provides
    @Singleton
    fun provideApiService(builder: Retrofit.Builder): ApiService =
        builder.build().create(ApiService::class.java)

    @Provides
    @Singleton
    fun provideChatStreamClient(client: OkHttpClient): ChatStreamClient =
        ChatStreamClient(client)

    @Provides
    @Singleton
    fun provideProviderRepository(
        dao: com.aikeychat.app.data.local.dao.ProviderDao,
        encryptedPrefs: EncryptedPrefs
    ): ProviderRepository = ProviderRepository(dao, encryptedPrefs)

    @Provides
    @Singleton
    fun provideModelRepository(
        dao: com.aikeychat.app.data.local.dao.ModelDao,
        apiService: ApiService
    ): ModelRepository = ModelRepository(dao, apiService)

    @Provides
    @Singleton
    fun provideChatRepository(
        dao: com.aikeychat.app.data.local.dao.MessageDao,
        sessionDao: com.aikeychat.app.data.local.dao.ChatSessionDao,
        streamClient: ChatStreamClient,
        builder: Retrofit.Builder
    ): ChatRepository = ChatRepository(dao, sessionDao, streamClient, builder)
}
