package com.example.taller.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.taller.data.ApiException
import com.example.taller.data.HttpTallerRepository
import com.example.taller.data.TallerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import org.json.JSONObject

data class RequestState(val loading: Boolean = false, val error: String? = null)


class TallerViewModel(application: Application) : AndroidViewModel(application) {
    val repository: TallerRepository = HttpTallerRepository(application)
    private val _request = MutableStateFlow(RequestState())
    val request = _request.asStateFlow()
    private val _signedIn = MutableStateFlow(false)
    val signedIn = _signedIn.asStateFlow()
    private val _admin = MutableStateFlow(false)
    val admin = _admin.asStateFlow()


    init {
        // La portada se puede visitar sin conexión; los formularios muestran sus propios errores.
        viewModelScope.launch {
            try {
                val session = repository.get("session") as JSONObject
                setRole(session.optString("role"))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                setRole("guest")
            }
        }
    }

    fun setRole(role: String) {
        _signedIn.value = role == "client"
        _admin.value = role == "admin"
    }

    fun setSignedIn(value: Boolean) {
        setRole(if (value) "client" else "guest")
    }

    fun run(action: suspend () -> Unit) {
        if (_request.value.loading) return
        _request.value = RequestState(loading = true)
        viewModelScope.launch {
            try {
                action()
                _request.value = RequestState()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error is ApiException && (error.code == 401 || (error.code == 403 && _admin.value))) {
                    setRole("guest")
                }
                val message = when (error) {
                    is SSLException -> "No se pudo verificar la conexión segura con el taller."
                    is ConnectException, is UnknownHostException, is SocketTimeoutException -> "No se pudo conectar con el taller. Comprueba tu conexión e inténtalo de nuevo."
                    else -> error.message ?: "No se pudo completar la solicitud."
                }
                _request.value = RequestState(error = message)
            }
        }
    }

    fun clearError() {
        if (!_request.value.loading) _request.value = RequestState()
    }
}

