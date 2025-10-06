package com.myturboproject1.turbomodule

import com.facebook.react.TurboReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider

class MatrixModulePackage : TurboReactPackage() {
    
    override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? {
        return if (name == MatrixModule.NAME) {
            MatrixModule(reactContext)
        } else {
            null
        }
    }

    override fun getReactModuleInfoProvider(): ReactModuleInfoProvider {
        return ReactModuleInfoProvider {
            mapOf(
                MatrixModule.NAME to ReactModuleInfo(
                    MatrixModule.NAME,
                    MatrixModule.NAME,
                    false,
                    false,
                    true,
                    true
                )
            )
        }
    }
}