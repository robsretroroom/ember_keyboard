package app.hearth.ember

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Ember's own screen: the setup steps, then the settings. Works with a controller like Hearth does. */
class SettingsActivity : ComponentActivity() {
    lateinit var prefs: Prefs

    /** Goes up whenever something outside Compose may have changed (Android's keyboard list, Hearth's look). */
    var tick by mutableIntStateOf(0)
    var tab by mutableIntStateOf(0)
    var forceSetup by mutableStateOf(false)
    var look by mutableStateOf(Look(palette(ThemeMode.DARK, 0), false, false))

    /** While set, the next press of the bottom or right face button tells Ember which one confirms. */
    var learning by mutableStateOf<((Int) -> Unit)?>(null)

    val imeId: String get() = ComponentName(this, EmberIme::class.java).flattenToShortString()

    fun enabled(): Boolean = getSystemService(InputMethodManager::class.java).enabledInputMethodList.any { it.id == imeId }
    fun selected(): Boolean = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) == imeId

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        refresh()
        setContent { EmberApp(this) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // the keyboard picker is a dialog over this screen: when it closes, check what was chosen
        if (hasFocus) refresh()
    }

    fun refresh() {
        HearthBackup.read(this, prefs, force = true)
        look = resolveLook(this, prefs)
        tick++
    }

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            prefs.hearthFolder = uri.toString()
            HearthBackup.forget()
            refresh()
        }
    }

    /** Android's folder picker, opened at Documents/Hearth. Ember can then read that folder and nothing else. */
    fun pickHearthFolder() {
        try { folderPicker.launch(HearthBackup.initialFolder) } catch (_: Exception) {
            Toast.makeText(this, "No folder picker on this device", Toast.LENGTH_SHORT).show()
        }
    }

    fun openKeyboardSettings() {
        try { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } catch (_: Exception) {}
    }

    fun showPicker() {
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    /** With root, turn Ember on and make it the keyboard in one go. */
    fun useRoot() {
        Thread {
            val ok = try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "ime enable $imeId && ime set $imeId"))
                p.waitFor() == 0
            } catch (_: Exception) {
                false
            }
            runOnUiThread {
                if (!ok) Toast.makeText(this, "Root access was not granted", Toast.LENGTH_SHORT).show()
                refresh()
            }
        }.start()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        learning?.let { done ->
            if (code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_BUTTON_B) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) done(code)
                return true
            }
        }
        val n = look.nintendo
        val confirm = if (n) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val back = if (n) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        when (code) {
            // the confirm button acts like the centre of the D-pad, which every focused control understands
            confirm -> return super.dispatchKeyEvent(
                KeyEvent(event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_DPAD_CENTER, event.repeatCount, event.metaState, event.deviceId, 0, event.flags, event.source),
            )
            back -> {
                if (event.action == KeyEvent.ACTION_UP) onBackPressedDispatcher.onBackPressed()
                return true
            }
            // Start closes the settings from anywhere, like Done
            KeyEvent.KEYCODE_BUTTON_START -> {
                if (event.action == KeyEvent.ACTION_UP) finish()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    val d = if (code == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1
                    tab = (tab + d + TABS.size) % TABS.size
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    companion object {
        val TABS = listOf("Look", "Typing", "Controller", "Sound & feel", "About")
    }
}
