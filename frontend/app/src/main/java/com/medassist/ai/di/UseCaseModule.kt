package com.medassist.ai.di

import com.medassist.ai.domain.repository.*
import com.medassist.ai.domain.usecase.auth.*
import com.medassist.ai.domain.usecase.chat.*
import com.medassist.ai.domain.usecase.labreport.*
import com.medassist.ai.domain.usecase.symptom.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object UseCaseModule {

    @Provides
    @ViewModelScoped
    fun provideLoginUseCase(repository: AuthRepository): LoginUseCase {
        return LoginUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideRegisterUseCase(repository: AuthRepository): RegisterUseCase {
        return RegisterUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideRefreshTokenUseCase(repository: AuthRepository): RefreshTokenUseCase {
        return RefreshTokenUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideAnalyzeSymptomsUseCase(repository: SymptomRepository): AnalyzeSymptomsUseCase {
        return AnalyzeSymptomsUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideGetSymptomHistoryUseCase(repository: SymptomRepository): GetSymptomHistoryUseCase {
        return GetSymptomHistoryUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideUploadLabReportUseCase(repository: LabReportRepository): UploadLabReportUseCase {
        return UploadLabReportUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideGetLabReportStatusUseCase(repository: LabReportRepository): GetLabReportStatusUseCase {
        return GetLabReportStatusUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideSendMessageUseCase(repository: ChatRepository): SendMessageUseCase {
        return SendMessageUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideGetConversationHistoryUseCase(repository: ChatRepository): GetConversationHistoryUseCase {
        return GetConversationHistoryUseCase(repository)
    }
}
