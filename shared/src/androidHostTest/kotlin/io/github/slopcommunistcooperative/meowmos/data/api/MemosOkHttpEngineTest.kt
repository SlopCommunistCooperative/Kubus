package io.github.slopcommunistcooperative.meowmos.data.api

import com.sun.net.httpserver.HttpServer
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MemosOkHttpEngineTest {
    @Test
    fun calVerProfileWorksWithOkHttpEngine() = runTest {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/instance/profile") { exchange ->
            val body = """{"version":"26.11.2"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/api/v1/instance/profile") { exchange ->
            val body = """{"message":"gone"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(410, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val host = "http://127.0.0.1:${server.address.port}"
            val client = createMemosHttpClient(
                engine = createAndroidKtorEngine(OkHttpClient()),
                host = host,
                accessToken = null,
                enableCalVerPathRewrite = true,
            )
            val api = MemosV1ApiClient(client)
            val result = api.getProfile()
            println("calVerProfile result = $result")
            assertTrue(result is ApiResult.Success, "Expected success, got $result")
            assertEquals("26.11.2", result.data.version)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun v1ProfileWorksWithOkHttpEngine() = runTest {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/instance/profile") { exchange ->
            val body = """{"message":"not found"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(404, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/api/v1/instance/profile") { exchange ->
            val body = """{"version":"0.27.1"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val host = "http://127.0.0.1:${server.address.port}"
            val client = createMemosHttpClient(
                engine = createAndroidKtorEngine(OkHttpClient()),
                host = host,
                accessToken = null,
                enableCalVerPathRewrite = true,
            )
            val api = MemosV1ApiClient(client)
            val result = api.getProfile()
            println("v1Profile result = $result")
            assertTrue(result is ApiResult.Success, "Expected success, got $result")
            assertEquals("0.27.1", result.data.version)
        } finally {
            server.stop(0)
        }
    }
}
