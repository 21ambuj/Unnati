package com.shrishtiias.studentmanager.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.ktx.Firebase
import com.shrishtiias.studentmanager.data.repository.FirebaseAuthRepository
import com.shrishtiias.studentmanager.data.repository.FirestoreStudentRepository
import com.shrishtiias.studentmanager.data.repository.FirestoreAcademicRepository
import com.shrishtiias.studentmanager.data.repository.FirestoreRecoveryRepository
import com.shrishtiias.studentmanager.data.repository.FirestoreQuestionRepository
import com.shrishtiias.studentmanager.data.repository.FirestoreDiscussionRepository
import com.shrishtiias.studentmanager.data.repository.FirestoreNotificationRepository
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.RecoveryRepository
import com.shrishtiias.studentmanager.domain.repository.QuestionRepository
import com.shrishtiias.studentmanager.domain.repository.DiscussionRepository
import com.shrishtiias.studentmanager.domain.repository.NotificationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: FirebaseAuthRepository
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindStudentRepository(
        studentRepositoryImpl: FirestoreStudentRepository
    ): StudentRepository

    @Binds
    @Singleton
    abstract fun bindAcademicRepository(
        academicRepositoryImpl: FirestoreAcademicRepository
    ): AcademicRepository

    @Binds
    @Singleton
    abstract fun bindRecoveryRepository(
        recoveryRepositoryImpl: FirestoreRecoveryRepository
    ): RecoveryRepository

    @Binds
    @Singleton
    abstract fun bindQuestionRepository(
        questionRepositoryImpl: FirestoreQuestionRepository
    ): QuestionRepository

    @Binds
    @Singleton
    abstract fun bindDiscussionRepository(
        discussionRepositoryImpl: FirestoreDiscussionRepository
    ): DiscussionRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        notificationRepositoryImpl: FirestoreNotificationRepository
    ): NotificationRepository
}

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return Firebase.auth
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        val firestore = Firebase.firestore
        // Enable offline persistence
        val settings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                com.google.firebase.firestore.PersistentCacheSettings.newBuilder()
                    .setSizeBytes(com.google.firebase.firestore.FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                    .build()
            )
            .build()
        firestore.firestoreSettings = settings
        return firestore
    }
}
