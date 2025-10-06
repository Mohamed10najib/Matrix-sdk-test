package com.myturboproject1.turbomodule

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.annotations.ReactModule
import com.myturboproject1.turbomodule.NativeMathModuleSpec
@ReactModule(name = MathModule.NAME)
class MathModule(reactContext: ReactApplicationContext) :
    NativeMathModuleSpec(reactContext) {

    companion object {
        const val NAME = "MathModule"
    }

    override fun getName(): String = NAME

    // Implement methods from the spec
    override fun add(a: Double, b: Double): Double {
        return a + b
    }

    override fun multiply(a: Double, b: Double): Double {
        return a * b
    }

    override fun calculateFactorial(n: Double, promise: Promise) {
        try {
            val num = n.toInt()
            if (num < 0) {
                promise.reject("ERROR", "Negative numbers not allowed")
                return
            }
            
            var result = 1L
            for (i in 2..num) {
                result *= i
            }
            
            promise.resolve(result.toDouble())
        } catch (e: Exception) {
            promise.reject("ERROR", e.message)
        }
    }

    override fun greet(name: String): String {
        return "Hello, $name! 👋"
    }
}