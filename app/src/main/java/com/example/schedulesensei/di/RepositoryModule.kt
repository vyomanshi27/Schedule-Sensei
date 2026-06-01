package com.example.schedulesensei.di

import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.data.repository.SettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    // Repositories are usually annotated with @Singleton and @Inject in their constructor,
    // but if we want to provide them explicitly:
}
