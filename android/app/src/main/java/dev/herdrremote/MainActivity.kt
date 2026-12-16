package dev.herdrremote

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dev.herdrremote.ui.AppModel
import dev.herdrremote.ui.HerdrRemoteUi
import dev.herdrremote.ui.LockedScreen
import dev.herdrremote.watch.WatchService

class MainActivity : FragmentActivity() {
    companion object {
        const val EXTRA_ADDRESS = "address"
    }

    private var locked by mutableStateOf(Gate.locked)
    private var gateNote by mutableStateOf<String?>(null)
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nothing from this app in the recents screen. Screenshots are allowed (ADR 0024). Before
        // Android 13 only FLAG_SECURE blanks the recents card, so it also blocks screenshots there.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            setRecentsScreenshotEnabled(false)
        else
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        // A notification's agent, once: a recreation (savedInstanceState) does not open it again.
        if (savedInstanceState == null) model.pending = intent.getStringExtra(EXTRA_ADDRESS)
        setContent {
            // The screens' saved state sits above the lock: a relock or a recreation keeps the
            // drafts, scrolls and folds. While locked, no screen is composed, only the lock
            // (SR-11).
            // A new pairing generation starts an empty holder.
            val holder = key(model.gen) { rememberSaveableStateHolder() }
            if (locked) LockedScreen(note = gateNote, onUnlock = { authenticate() })
            else HerdrRemoteUi(app = application as HerdrRemoteApp, holder = holder)
        }
    }

    /** A notification tapped while the app runs (singleTask): its agent opens after the unlock. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_ADDRESS)?.let { model.pending = it }
    }

    /**
     * The process observer in [HerdrRemoteApp] has run by now: Android sends its ON_START during
     * the activity's start.
     */
    override fun onResume() {
        super.onResume()
        locked = Gate.locked
        if (locked) authenticate()
        val app = application as HerdrRemoteApp
        if (app.store.paired) app.repository.start()
        // Android 17 skipped MY_PACKAGE_REPLACED after an update: opening the app starts watching
        // again. A service that runs already ignores this.
        if (app.store.paired && app.store.watch) WatchService.start(this)
    }

    private fun authenticate() {
        val auth = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        val status = BiometricManager.from(this).canAuthenticate(auth)
        when (Gate.check(status)) {
            Gate.Check.PROMPT -> {}
            Gate.Check.OPEN -> {
                // No biometric and no screen lock: there is nothing to ask for.
                gateNote = "This phone has no screen lock, so the app cannot ask for one."
                Gate.unlock()
                locked = false
                return
            }
            Gate.Check.ERROR -> {
                // Stay locked. The Unlock button on the locked screen tries again.
                gateNote =
                    "The screen lock cannot be checked right now (code $status). Tap Unlock to try again."
                return
            }
        }
        val prompt =
            BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(this),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        Gate.unlock()
                        locked = false
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        gateNote = errString.toString()
                    }
                },
            )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Herdr Remote")
                .setSubtitle("Unlock to see your agents")
                .setAllowedAuthenticators(auth)
                .build()
        )
    }
}
