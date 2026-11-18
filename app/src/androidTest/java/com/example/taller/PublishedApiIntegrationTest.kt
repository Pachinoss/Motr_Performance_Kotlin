package com.example.taller

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taller.data.ApiException
import com.example.taller.data.HttpTallerRepository
import com.example.taller.data.json
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Prueba real de la API publicada; no registra cuentas ni cambia datos del taller. */
@RunWith(AndroidJUnit4::class)
class PublishedApiIntegrationTest {
    @Test
    fun websiteSessionAndAuthenticationWorkFromAndroid() = runBlocking {
        assumeTrue(BuildConfig.API_BASE_URL == "https://tallermotor.loveslife.biz/")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = HttpTallerRepository(context)

        val session = repository.get("session") as JSONObject
        assertTrue(session.getString("csrf").matches(Regex("[a-fA-F0-9]{64}")))
        assertTrue(session.getString("role") in listOf("guest", "client", "admin"))

        // Un usuario inexistente debe llegar a la web y recibir 401, no un fallo de red o CSRF.
        val email = "android-check-${UUID.randomUUID()}@example.invalid"
        try {
            repository.change("login", json("email" to email, "password" to "NotARealAccount2026"))
            fail("El servidor no debe autenticar una cuenta inexistente.")
        } catch (error: ApiException) {
            assertEquals(401, error.code)
        }

        val roleAfterAttempt = (repository.get("session") as JSONObject).getString("role")
        assertEquals(session.getString("role"), roleAfterAttempt)
        if (roleAfterAttempt != "admin") {
            try {
                repository.get("adminDashboard")
                fail("El panel solo puede consultarlo una sesión de administrador.")
            } catch (error: ApiException) {
                assertEquals(403, error.code)
            }
        }
    }
}
