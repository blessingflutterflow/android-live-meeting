package church.wdf.nosipho.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import church.wdf.nosipho.data.AuthRepository
import church.wdf.nosipho.data.explainAuthError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AuthMode { SignUp, SignIn }

data class AuthFormState(
    val mode: AuthMode = AuthMode.SignUp,
    val name: String = "",
    val phone: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val error: String? = null,
    val invalidField: String? = null,
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _form = MutableStateFlow(AuthFormState())
    val form: StateFlow<AuthFormState> = _form.asStateFlow()

    fun switchMode(next: AuthMode) {
        _form.value = _form.value.copy(mode = next, error = null, invalidField = null)
    }

    fun setName(v: String) { _form.value = _form.value.copy(name = v) }
    fun setPhone(v: String) { _form.value = _form.value.copy(phone = v) }
    fun setPassword(v: String) { _form.value = _form.value.copy(password = v) }

    fun submit() {
        val current = _form.value
        _form.value = current.copy(busy = true, error = null, invalidField = null)
        viewModelScope.launch {
            try {
                if (current.mode == AuthMode.SignIn) {
                    repository.login(current.phone.trim(), current.password)
                } else {
                    repository.register(
                        name = current.name.trim(),
                        phone = current.phone.trim(),
                        password = current.password,
                    )
                }
                _form.value = _form.value.copy(busy = false)
            } catch (t: Throwable) {
                val (message, field) = explainAuthError(t)
                _form.value = _form.value.copy(busy = false, error = message, invalidField = field)
            }
        }
    }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository) as T
    }
}
