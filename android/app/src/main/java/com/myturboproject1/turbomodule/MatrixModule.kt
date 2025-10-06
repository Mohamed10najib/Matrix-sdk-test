package com.myturboproject1.turbomodule

import android.util.Log
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.annotations.ReactModule
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.matrix.android.sdk.api.Matrix
import org.matrix.android.sdk.api.session.Session
import org.matrix.android.sdk.api.session.sync.SyncState
import org.matrix.android.sdk.api.session.room.timeline.Timeline
import org.matrix.android.sdk.api.session.room.timeline.TimelineEvent
import org.matrix.android.sdk.api.auth.data.HomeServerConnectionConfig
import org.matrix.android.sdk.api.auth.data.LoginFlowTypes
import kotlinx.coroutines.await
@ReactModule(name = MatrixModule.NAME)
class MatrixModule(private val reactContext: ReactApplicationContext) : NativeMatrixModuleSpec(reactContext) {

    companion object {
        const val NAME = "MatrixModule"
        private const val TAG = "MatrixModule"
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    @Volatile
    private var session: Session? = null

    override fun getName(): String = NAME
override fun login(homeserver: String, username: String, password: String, promise: Promise) {
    scope.launch(Dispatchers.IO) {
        try {
            // Input validation
            if (username.isEmpty() || password.isEmpty()) {
                withContext(Dispatchers.Main) {
                    promise.reject("VALIDATION_ERROR", "Username and password are required")
                }
                return@launch
            }

            val matrixInstance = Matrix.getInstance(reactContext.applicationContext)
            if (matrixInstance == null) {
                withContext(Dispatchers.Main) {
                    promise.reject("INIT_ERROR", "Matrix SDK not initialized")
                }
                return@launch
            }

            val authService = matrixInstance.authenticationService()

            // Build homeserver connection config
            val homeServerConfig = try {
                HomeServerConnectionConfig.Builder()
                    .withHomeServerUri(homeserver)
                    .withAllowedFingerPrints(emptyList())
                    .withShouldAcceptTlsExtensions(true)
                    .build()
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("CONFIG_ERROR", "Invalid homeserver URL: ${e.message}", e)
                }
                return@launch
            }

            // Reset auth state
            try { 
                authService.reset() 
            } catch (e: Exception) {
                Log.w("MatrixModule", "Failed to reset auth state: ${e.message}")
            }

            // Get login flow
            val loginFlow = try {
                authService.getLoginFlow(homeServerConfig)
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject(
                        "NETWORK_ERROR",
                        "Cannot reach server or invalid homeserver: ${e.message}",
                        e
                    )
                }
                return@launch
            }

            if (!loginFlow.supportedLoginTypes.contains(LoginFlowTypes.PASSWORD)) {
                withContext(Dispatchers.Main) {
                    promise.reject("LOGIN_ERROR", "Password login not supported by homeserver")
                }
                return@launch
            }

            val loginWizard = authService.getLoginWizard()
            if (loginWizard == null) {
                withContext(Dispatchers.Main) {
                    promise.reject("LOGIN_ERROR", "Failed to initialize login wizard")
                }
                return@launch
            }

            // Perform login
            val newSession = try {
                loginWizard.login(username, password, "Android App")
            } catch (e: Exception) {
                val errorMsg = when {
                    e.message?.contains("403") == true || e.message?.contains("M_FORBIDDEN") == true ->
                        "Invalid username or password"
                    e.message?.contains("M_USER_DEACTIVATED") == true ->
                        "This account has been deactivated"
                    e.message?.contains("429") == true || e.message?.contains("M_LIMIT_EXCEEDED") == true ->
                        "Too many login attempts. Try again later."
                    else -> "Login failed: ${e.message}"
                }
                withContext(Dispatchers.Main) { 
                    promise.reject("LOGIN_ERROR", errorMsg, e) 
                }
                return@launch
            }

            // Open session and start sync - wrapped separately for better error tracking
            try {
                newSession.open()
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("SESSION_ERROR", "Failed to open session: ${e.message}", e)
                }
                return@launch
            }

            try {
                newSession.startSync(true)
            } catch (e: Exception) {
                Log.w("MatrixModule", "Failed to start sync: ${e.message}")
                // Don't fail login if sync fails - it can be retried later
            }

            // Assign to class property
            this@MatrixModule.session = newSession

            // Build session data safely
            val sessionData = try {
                JSONObject().apply {
                    put("userId", newSession.myUserId)
                    put("deviceId", newSession.sessionParams?.deviceId ?: "")
                    put("accessToken", newSession.sessionParams?.credentials?.accessToken ?: "")
                    put("homeserver", homeserver)
                }.toString()
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("DATA_ERROR", "Failed to build session data: ${e.message}", e)
                }
                return@launch
            }

            withContext(Dispatchers.Main) { 
                promise.resolve(sessionData) 
            }

        } catch (e: Exception) {
            // Catch-all for any unexpected errors
            Log.e("MatrixModule", "Unexpected error during login", e)
            withContext(Dispatchers.Main) {
                promise.reject("UNEXPECTED_ERROR", "Unexpected error: ${e.message}", e)
            }
        }
    }
}
     override fun restoreSession(sessionData: String, promise: Promise) {
        scope.launch {
            try {
                val matrixInstance = Matrix.getInstance(reactContext.applicationContext)
                if (matrixInstance == null) {
                    throw Exception("Matrix SDK not initialized")
                }
                
                val restoredSession = matrixInstance.authenticationService()?.getLastAuthenticatedSession()
                    ?: throw Exception("No saved session found")
                
                restoredSession.open()
                restoredSession.startSync(true)
                
                session = restoredSession
                
                Log.d(TAG, "Session restored")
                withContext(Dispatchers.Main) {
                    promise.resolve(true)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Restore session failed", e)
                withContext(Dispatchers.Main) {
                    promise.reject("RESTORE_ERROR", e.message, e)
                }
            }
        }
    }

    override fun logout(promise: Promise) {
        scope.launch {
            try {
                val currentSession = session
                currentSession?.signOut(true)
                session = null
                
                withContext(Dispatchers.Main) {
                    promise.resolve(null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("LOGOUT_ERROR", e.message, e)
                }
            }
        }
    }

    override fun startSync(promise: Promise) {
        scope.launch {
            try {
                session?.startSync(true)
                withContext(Dispatchers.Main) {
                    promise.resolve(null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("SYNC_ERROR", e.message, e)
                }
            }
        }
    }

    override fun stopSync(promise: Promise) {
        scope.launch {
            try {
                session?.stopSync()
                withContext(Dispatchers.Main) {
                    promise.resolve(null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("STOP_SYNC_ERROR", e.message, e)
                }
            }
        }
    }

    override fun getSyncState(promise: Promise) {
        scope.launch {
            try {
                val currentSession = session
                val state = currentSession?.getSyncState()
                val result = JSONObject().apply {
                    put("state", state?.toString() ?: "NO_SESSION")
                    put("isRunning", state is SyncState.Running)
                }.toString()
                
                withContext(Dispatchers.Main) {
                    promise.resolve(result)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Get sync state failed", e)
                withContext(Dispatchers.Main) {
                    promise.reject("SYNC_STATE_ERROR", e.message, e)
                }
            }
        }
    }

    override fun sendMessage(roomId: String, message: String, promise: Promise) {
         val roomIdstatic = "!sijzkNihhdFGCFSlBv:matrix.karaz.org" 
        scope.launch {
            try {
                val currentSession = session ?: throw Exception("No active session")
                val room = currentSession.getRoom(roomIdstatic) ?: throw Exception("Room not found")
                
                Log.d(TAG, "Sending message to room $roomIdstatic")
                val eventId = room.sendTextMessage(message)
                Log.d(TAG, "Message sent: $eventId")
                
                withContext(Dispatchers.Main) {
                    promise.resolve(eventId)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Send message failed", e)
                withContext(Dispatchers.Main) {
                    promise.reject("SEND_ERROR", e.message, e)
                }
            }
        }
    }

    override fun createDirectRoom(userId: String, promise: Promise) {
        scope.launch {
            try {
                val currentSession = session ?: throw Exception("No active session")
                val roomId = currentSession.createDirectRoom(userId)
                
                Log.d(TAG, "Created DM: $roomId")
                withContext(Dispatchers.Main) {
                    promise.resolve(roomId)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Create DM failed", e)
                withContext(Dispatchers.Main) {
                    promise.reject("CREATE_ROOM_ERROR", e.message, e)
                }
            }
        }
    }

    override fun getRoom(roomId: String, promise: Promise) {
        scope.launch {
            try {
                val currentSession = session
                val room = currentSession?.getRoom(roomId)
                val roomSummary = room?.roomSummary()
                
                val result = JSONObject().apply {
                    put("roomId", roomId)
                    put("name", roomSummary?.displayName ?: "")
                    put("isDirect", roomSummary?.isDirect ?: false)
                    put("isEncrypted", room?.isEncrypted() ?: false)
                }.toString()
                
                withContext(Dispatchers.Main) {
                    promise.resolve(result)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Get room failed", e)
                withContext(Dispatchers.Main) {
                    promise.reject("GET_ROOM_ERROR", e.message, e)
                }
            }
        }
    }

    override fun getMessages(roomId: String, limit: Double, promise: Promise) {
        val roomIdstatic = "!sijzkNihhdFGCFSlBv:matrix.karaz.org" 
        scope.launch {
            var timeline: Timeline? = null
            try {
                val currentSession = session ?: throw Exception("No active session")
                val room = currentSession.getRoom(roomIdstatic) ?: throw Exception("Room not found")
                
                val jsonArray = JSONArray()
                val timelineSettings = org.matrix.android.sdk.api.session.room.timeline.TimelineSettings(
                    initialSize = limit.toInt()
                )
                
                timeline = room.createTimeline(null, timelineSettings)
                
                val listener = object : Timeline.Listener {
                    override fun onTimelineUpdated(snapshot: List<TimelineEvent>) {
                        try {
                            val events = snapshot.take(limit.toInt())
                            events.forEach { timelineEvent ->
                                jsonArray.put(JSONObject().apply {
                                    put("eventId", timelineEvent.root.eventId)
                                    put("sender", timelineEvent.root.senderId)
                                    put("body", timelineEvent.root.content?.get("body"))
                                    put("timestamp", timelineEvent.root.originServerTs)
                                })
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error processing timeline events", e)
                        }
                    }

                    override fun onNewTimelineEvents(eventIds: List<String>) {}

                    override fun onTimelineFailure(throwable: Throwable) {
                        Log.e(TAG, "Timeline failure", throwable)
                    }
                }
                
                timeline.addListener(listener)
                timeline.start()
                
                delay(1000)
                
                timeline.removeListener(listener)
                timeline.dispose()
                
                withContext(Dispatchers.Main) {
                    promise.resolve(jsonArray.toString())
                }
            } catch (e: Exception) {
                Log.e(TAG, "Get messages failed", e)
                timeline?.dispose()
                withContext(Dispatchers.Main) {
                    promise.reject("GET_MESSAGES_ERROR", e.message, e)
                }
            }
        }
    }

    override fun loadMoreMessages(roomId: String, limit: Double, promise: Promise) {
        getMessages(roomId, limit, promise)
    }

    override fun isRoomEncrypted(roomId: String, promise: Promise) {
        scope.launch {
            try {
                val currentSession = session
                val isEncrypted = currentSession?.getRoom(roomId)?.isEncrypted() ?: false
                
                withContext(Dispatchers.Main) {
                    promise.resolve(isEncrypted)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Is room encrypted check failed", e)
                withContext(Dispatchers.Main) {
                    promise.reject("IS_ENCRYPTED_ERROR", e.message, e)
                }
            }
        }
    }

    override fun exportKeys(passphrase: String, promise: Promise) {
        scope.launch {
            try {
                val currentSession = session ?: throw Exception("No active session")
                val keys = currentSession.cryptoService()?.exportRoomKeys(passphrase)
                    ?: throw Exception("Failed to export keys")
                
                withContext(Dispatchers.Main) {
                    promise.resolve(String(keys))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("EXPORT_ERROR", e.message, e)
                }
            }
        }
    }

    override fun importKeys(keys: String, passphrase: String, promise: Promise) {
        scope.launch {
            try {
                val currentSession = session ?: throw Exception("No active session")
                currentSession.cryptoService()?.importRoomKeys(keys.toByteArray(), passphrase, null)
                
                withContext(Dispatchers.Main) {
                    promise.resolve(null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    promise.reject("IMPORT_ERROR", e.message, e)
                }
            }
        }
    }

    override fun invalidate() {
        super.invalidate()
        scope.cancel()
        session?.close()
        session = null
    }
}