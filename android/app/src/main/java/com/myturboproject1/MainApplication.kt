package com.myturboproject1

import android.app.Application
import androidx.work.Configuration
import com.facebook.react.PackageList
import com.facebook.react.ReactApplication
import com.facebook.react.ReactHost
import com.facebook.react.ReactNativeHost
import com.facebook.react.ReactPackage
import com.facebook.react.defaults.DefaultNewArchitectureEntryPoint.load
import com.facebook.react.defaults.DefaultReactHost.getDefaultReactHost
import com.facebook.react.defaults.DefaultReactNativeHost
import com.facebook.soloader.SoLoader
import com.myturboproject1.turbomodule.MathModulePackage
import com.myturboproject1.turbomodule.MatrixModulePackage
import org.matrix.android.sdk.api.Matrix
import org.matrix.android.sdk.api.MatrixConfiguration
import org.matrix.android.sdk.api.RoomDisplayNameFallbackProvider
import timber.log.Timber

class MainApplication : Application(), ReactApplication, Configuration.Provider {

    override val reactNativeHost: ReactNativeHost =
        object : DefaultReactNativeHost(this) {
            override fun getPackages(): List<ReactPackage> =
                PackageList(this).packages.apply {
                    add(MathModulePackage())
                    add(MatrixModulePackage())
                }

            override fun getJSMainModuleName(): String = "index"

            override fun getUseDeveloperSupport(): Boolean = BuildConfig.DEBUG

            override val isNewArchEnabled: Boolean = BuildConfig.IS_NEW_ARCHITECTURE_ENABLED
            override val isHermesEnabled: Boolean = BuildConfig.IS_HERMES_ENABLED
        }

    override val reactHost: ReactHost
        get() = getDefaultReactHost(applicationContext, reactNativeHost)

    override fun onCreate() {
        super.onCreate()
        SoLoader.init(this, false)
        
        // Initialize Timber for logging (required by Matrix SDK2)
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
         
        // Initialize Matrix SDK
        initializeMatrix()
        
        if (BuildConfig.IS_NEW_ARCHITECTURE_ENABLED) {
            load()
        }
    }
    
    // Provide WorkManager configuration - this is called automatically by WorkManager
    // when it needs to be initialized (either by Matrix SDK or other libraries)
    override fun getWorkManagerConfiguration(): Configuration {
        return Configuration.Builder()
            .setMinimumLoggingLevel(
                if (BuildConfig.DEBUG) android.util.Log.DEBUG else android.util.Log.INFO
            )
            .build()
    }
    
    private fun initializeMatrix() {
        val matrixConfiguration = MatrixConfiguration(
            applicationFlavor = "MyTurboProject1",
            roomDisplayNameFallbackProvider = object : RoomDisplayNameFallbackProvider {
                override fun getNameForRoomInvite(): String = "Room Invite"
                override fun getNameForEmptyRoom(isDirect: Boolean, leftMemberNames: List<String>): String =
                    if (isDirect) "Empty Direct Chat" else "Empty Room"
                override fun getNameFor1member(name: String): String = name
                override fun getNameFor2members(name1: String, name2: String): String = "$name1 and $name2"
                override fun getNameFor3members(name1: String, name2: String, name3: String): String =
                    "$name1, $name2 and $name3"
                override fun getNameFor4members(name1: String, name2: String, name3: String, name4: String): String =
                    "$name1, $name2, $name3 and $name4"
                override fun getNameFor4membersAndMore(name1: String, name2: String, name3: String, remainingCount: Int): String =
                    "$name1, $name2, $name3 and $remainingCount others"
            }
        )
        Matrix.initialize(this, matrixConfiguration)
    }
}