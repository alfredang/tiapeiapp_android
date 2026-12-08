package com.tertiaryinfotech.tiapei

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Who is signed in and which view (student or teacher) they are using. */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = TokenStore(app)
    val api = Api(store) { viewModelScope.launch { signOut() } }

    var user by mutableStateOf<User?>(null); private set
    var role by mutableStateOf("student"); private set
    var checking by mutableStateOf(true); private set
    /** Bumped when the view changes, so screens reload. */
    var epoch by mutableIntStateOf(0); private set
    /** The class page that is open, or null. */
    var openClassId by mutableStateOf<Int?>(null)

    /** Debug builds only: the tab and class section to open first (store screenshots). */
    var debugTab: String? = null
    var debugClassTab = 0

    private var started = false

    /** Debug builds only (MainActivity): sign in with a token instead of the email code. */
    fun debugSignIn(token: String, wantedRole: String?) {
        store.token = token
        if (wantedRole != null) store.role = wantedRole
    }

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            if (store.token != null) {
                try {
                    adopt(User.from(api.get("me").getJSONObject("user")))
                } catch (e: ApiException) {
                    if (e.status == 401 || e.status == 403) signOut()
                    // Offline: keep the token and show the app; screens offer "Try again".
                    else store.userJson?.let { adopt(User.from(JSONObject(it))) }
                }
            }
            checking = false
        }
    }

    suspend fun sendCode(email: String) { api.post("auth/send-code", JSONObject().put("email", email)) }

    suspend fun verify(email: String, code: String) {
        val reply = api.post("auth/verify", JSONObject().put("email", email).put("code", code))
        store.token = reply.getString("token")
        adopt(User.from(reply.getJSONObject("user")))
    }

    private fun adopt(u: User) {
        val options = u.appRoles
        val saved = store.role
        role = when {
            saved != null && saved in options -> saved
            u.activeRole in options -> u.activeRole
            else -> options.firstOrNull() ?: "student"
        }
        store.role = role
        store.userJson = u.toJson()
        user = u
    }

    fun switchRole(next: String) {
        if (next == role || user?.appRoles?.contains(next) != true) return
        role = next
        store.role = next
        openClassId = null
        epoch++
    }

    fun signOut() {
        store.clear()
        openClassId = null
        user = null
    }
}

/** A value loaded from the server, with its loading and error state. */
class Loader<T>(private val scope: CoroutineScope, private val fetch: suspend () -> T) {
    var value by mutableStateOf<T?>(null); private set
    var loading by mutableStateOf(true); private set
    var refreshing by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    fun load(pulled: Boolean = false) {
        scope.launch {
            error = null
            if (pulled) refreshing = true else if (value == null) loading = true
            try { value = fetch() } catch (e: ApiException) { error = e.message }
            loading = false
            refreshing = false
        }
    }
}
