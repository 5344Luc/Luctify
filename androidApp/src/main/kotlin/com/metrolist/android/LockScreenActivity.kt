package com.metrolist.android

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.core.content.ContextCompat
import com.metrolist.android.ui.components.LockScreenPlayerOverlay
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.viewmodels.PlayerViewModel
import org.koin.compose.koinInject

internal class LockScreenActivity : ComponentActivity() {
    private var unlockReceiverRegistered = false

    private val unlockReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                if (intent?.action == Intent.ACTION_USER_PRESENT) {
                    finish()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        super.onCreate(savedInstanceState)

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (!Settings.shared.lockScreenPlayer || keyguardManager?.isKeyguardLocked == false) {
            finish()
            return
        }

        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_EXPORTED,
        )
        unlockReceiverRegistered = true

        setContent {
            val colorScheme =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamicDarkColorScheme(this)
                } else {
                    darkColorScheme()
                }
            val playerViewModel: PlayerViewModel = koinInject()
            MaterialTheme(colorScheme = colorScheme) {
                LockScreenPlayerOverlay(
                    viewModel = playerViewModel,
                    onDismiss = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            keyguardManager?.requestDismissKeyguard(
                                this,
                                object : KeyguardManager.KeyguardDismissCallback() {
                                    override fun onDismissSucceeded() {
                                        finish()
                                    }
                                },
                            )
                        } else {
                            finish()
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager?.isKeyguardLocked == false || !Settings.shared.lockScreenPlayer) {
            finish()
        }
    }

    override fun onDestroy() {
        if (unlockReceiverRegistered) {
            runCatching { unregisterReceiver(unlockReceiver) }
            unlockReceiverRegistered = false
        }
        super.onDestroy()
    }
}
