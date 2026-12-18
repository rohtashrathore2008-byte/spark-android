package app.spark.lang.di

import android.content.Context
import androidx.room.Room
import app.spark.lang.data.user.ActivityDao
import app.spark.lang.data.user.CheckpointDao
import app.spark.lang.data.user.FsrsDao
import app.spark.lang.data.user.LtProgressDao
import app.spark.lang.data.user.NewsDao
import app.spark.lang.data.user.SpeechLogDao
import app.spark.lang.data.user.StepDao
import app.spark.lang.data.user.UserDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideUserDatabase(@ApplicationContext context: Context): UserDatabase =
        Room.databaseBuilder(context, UserDatabase::class.java, "spark_user.db")
            .addMigrations(UserDatabase.MIGRATION_1_2, UserDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()

    @Provides
    fun provideFsrsDao(db: UserDatabase): FsrsDao = db.fsrsDao()

    @Provides
    fun provideActivityDao(db: UserDatabase): ActivityDao = db.activityDao()

    @Provides
    fun provideStepDao(db: UserDatabase): StepDao = db.stepDao()

    @Provides
    fun provideLtProgressDao(db: UserDatabase): LtProgressDao = db.ltProgressDao()

    @Provides
    fun provideNewsDao(db: UserDatabase): NewsDao = db.newsDao()

    @Provides
    fun provideCheckpointDao(db: UserDatabase): CheckpointDao = db.checkpointDao()

    @Provides
    fun provideSpeechLogDao(db: UserDatabase): SpeechLogDao = db.speechLogDao()
}
