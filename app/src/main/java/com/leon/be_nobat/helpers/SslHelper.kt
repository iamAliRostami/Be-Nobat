package com.leon.be_nobat.helpers

import com.leon.be_nobat.BuildConfig
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * SSL helper that ensures compatibility with development/staging tunnel providers (e.g. Serveo)
 * in debug builds without disabling certificate validation for production traffic in release builds.
 */
object SslHelper {

    private val permissiveTrustManager = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
    }

    private val tunnelSslContext: SSLContext by lazy {
        SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(permissiveTrustManager), SecureRandom())
        }
    }

    fun configureHttps(connection: HttpsURLConnection) {
        if (!BuildConfig.DEBUG) return
        val host = connection.url?.host.orEmpty().lowercase()
        // In debug builds only, permit self-signed/tunnel certificates for local & staging hosts.
        if (host.endsWith("serveousercontent.com") || host.endsWith("benobat.ir") || host == "localhost" || host == "10.0.2.2" || host == "127.0.0.1") {
            try {
                connection.sslSocketFactory = tunnelSslContext.socketFactory
                connection.hostnameVerifier = HostnameVerifier { hostname, session ->
                    hostname.endsWith("serveousercontent.com") ||
                            hostname.endsWith("benobat.ir") ||
                            HttpsURLConnection.getDefaultHostnameVerifier().verify(hostname, session)
                }
            } catch (_: Exception) {
            }
        }
    }
}
