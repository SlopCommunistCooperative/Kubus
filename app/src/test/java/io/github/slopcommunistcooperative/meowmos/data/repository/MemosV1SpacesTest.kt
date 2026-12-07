package io.github.slopcommunistcooperative.meowmos.data.repository

import com.skydoves.sandwich.ApiResponse
import com.skydoves.sandwich.getOrThrow
import com.skydoves.sandwich.retrofit.adapters.ApiResponseCallAdapterFactory
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import io.github.slopcommunistcooperative.meowmos.data.api.MemosApiPathInterceptor
import io.github.slopcommunistcooperative.meowmos.data.api.MemosV1Api
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.data.model.MemosAccount
import io.github.slopcommunistcooperative.meowmos.data.model.UserRole
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class MemosV1SpacesTest {
    private val family = MemoSpace("spaces/family", "Family")
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test fun listsEveryPageOfSpacesOnCalendarVersionServers() = runTest {
        val repository = repository("modern-spaces") { request ->
            when (request.url.encodedPath) {
                "/notes/api/instance/profile" -> 200 to """{"version":"26.11.2"}"""
                "/notes/api/spaces" -> when (request.url.queryParameter("pageToken")) {
                    null -> 200 to """{"spaces":[{"name":"spaces/family","title":"Family"}],"nextPageToken":"second"}"""
                    "second" -> 200 to """{"spaces":[{"name":"spaces/friends","title":"Friends"}]}"""
                    else -> 400 to "{}"
                }
                else -> 404 to "{}"
            }
        }

        assertEquals(listOf(family, MemoSpace("spaces/friends", "Friends")), repository.listSpaces().getOrThrow())
    }

    @Test fun spaceTimelineIncludesOtherAuthorsAndFollowsEveryPage() = runTest {
        val filters = mutableListOf<String?>()
        val pages = mutableListOf<String?>()
        val repository = repository("space-timeline") { request ->
            when (request.url.encodedPath) {
                "/notes/api/instance/profile" -> 200 to """{"version":"26.11.3"}"""
                "/notes/api/users/member" -> 200 to
                    """{"name":"users/member","username":"member","displayName":"Other member"}"""
                "/notes/api/memos" -> {
                    filters.add(request.url.queryParameter("filter"))
                    val page = request.url.queryParameter("pageToken")
                    pages.add(page)
                    when (page) {
                        null -> 200 to """{"memos":[
                            {"name":"memos/ours","creator":"users/a","space":"spaces/family"},
                            {"name":"memos/other-space","space":"spaces/friends"},
                            {"name":"memos/archived","state":"ARCHIVED","space":"spaces/family"},
                            {"name":"memos/reply","parent":"memos/ours","space":"spaces/family"}],
                            "nextPageToken":"second"}"""
                        "second" -> 200 to """{"memos":[
                            {"name":"memos/theirs","creator":"users/member","space":"spaces/family","visibility":"SPACE"}]}"""
                        else -> 400 to "{}"
                    }
                }
                else -> 404 to "{}"
            }
        }

        val memos = repository.listSpaceMemos(family).getOrThrow()
        assertEquals(listOf("memos/ours", "memos/theirs"), memos.map { it.remoteId })
        assertEquals(MemoVisibility.SPACE, memos.last().visibility)
        assertEquals("Other member", memos.last().creator?.name)
        assertEquals(listOf(null, "second"), pages)
        assertEquals(List(2) { """space == "spaces/family"""" }, filters)
    }

    @Test fun aFailedLaterPageIsNotShownAsACompleteTimeline() = runTest {
        val repository = repository("space-pagination-failure") { request ->
            if (!request.url.encodedPath.endsWith("/memos")) {
                404 to "{}"
            } else if (request.url.queryParameter("pageToken") == null) {
                200 to """{"memos":[{"name":"memos/first","space":"spaces/family"}],"nextPageToken":"second"}"""
            } else {
                403 to "{}"
            }
        }
        assertTrue(repository.listSpaceMemos(family) is ApiResponse.Failure<*>)
    }

    @Test fun olderServerWithoutSpacesStillAllowsPersonalMemos() = runTest {
        val requests = mutableListOf<Request>()
        val repository = repository("legacy-spaces") { request ->
            requests.add(request)
            when (request.url.encodedPath) {
                "/notes/api/v1/memos" -> 200 to """{"name":"memos/note","visibility":"PRIVATE"}"""
                else -> 404 to "{}"
            }
        }

        assertTrue(repository.listSpaces().getOrThrow().isEmpty())
        val memo = repository.createMemo("personal note", MemoVisibility.PRIVATE, emptyList()).getOrThrow()
        assertNull(memo.space)
        assertFalse("space" in body(requests.last()))
    }

    @Test fun postingAndUnassigningSendPlacementAndAudienceTogether() = runTest {
        val requests = mutableListOf<Request>()
        val repository = repository("posting-spaces") { request ->
            requests.add(request)
            when (request.method) {
                "POST" -> 200 to """{"name":"memos/note","space":"spaces/family","visibility":"SPACE"}"""
                "PATCH" -> 200 to """{"name":"memos/note","visibility":"PRIVATE"}"""
                else -> 404 to "{}"
            }
        }

        val created = repository.createMemo("family note", MemoVisibility.SPACE, emptyList(), space = family.name).getOrThrow()
        assertEquals(family.name, created.space)
        val create = body(requests.last())
        assertEquals(family.name, create.getValue("space").jsonPrimitive.content)
        assertEquals("SPACE", create.getValue("visibility").jsonPrimitive.content)

        val removed = repository.updateMemo(created.remoteId, visibility = MemoVisibility.PRIVATE, space = "").getOrThrow()
        assertNull(removed.space)
        val update = requests.last()
        assertEquals(setOf("visibility", "update_time", "space"), update.url.queryParameter("updateMask")?.split(',')?.toSet())
        assertFalse("space" in body(update))
        assertEquals("PRIVATE", body(update).getValue("visibility").jsonPrimitive.content)
    }

    @Test fun currentUserPreservesAdminRoleEvenIfSettingsEndpointFails() = runTest {
        val repository = repository("admin-role") { request ->
            when (request.url.encodedPath) {
                "/notes/api/instance/profile" -> 200 to """{"version":"26.11.2"}"""
                "/notes/api/auth/me" -> 200 to """{"user":{"name":"users/1","username":"admin","displayName":"Admin","role":"ADMIN"}}"""
                "/notes/api/users/1/settings/GENERAL" -> 404 to "{}"
                else -> 404 to "{}"
            }
        }

        val user = repository.getCurrentUser().getOrThrow()
        assertEquals(UserRole.ADMIN, user.role)
        assertEquals(MemoVisibility.PRIVATE, user.defaultVisibility)
    }

    @Test fun getMemoAndUpdateMemoPreserveOtherAuthor() = runTest {
        val repository = repository("admin-edit-other") { request ->
            when {
                request.url.encodedPath == "/notes/api/instance/profile" -> 200 to """{"version":"26.11.2"}"""
                request.url.encodedPath == "/notes/api/users/member" ->
                    200 to """{"name":"users/member","username":"member","displayName":"Other member","role":"USER"}"""
                request.url.encodedPath == "/notes/api/memos/shared" && request.method == "GET" ->
                    200 to """{"name":"memos/shared","creator":"users/member","content":"Original","space":"spaces/family","visibility":"SPACE"}"""
                request.url.encodedPath == "/notes/api/memos/shared" && request.method == "PATCH" ->
                    200 to """{"name":"memos/shared","creator":"users/member","content":"Edited by admin","space":"spaces/family","visibility":"SPACE"}"""
                else -> 404 to "{}"
            }
        }

        val fetched = repository.getMemo("memos/shared").getOrThrow()
        assertEquals("Other member", fetched.creator?.name)
        val updated = repository.updateMemo("memos/shared", content = "Edited by admin").getOrThrow()
        assertEquals("Edited by admin", updated.content)
        assertEquals("Other member", updated.creator?.name)
    }

    private fun body(request: Request) = Buffer().use { buffer ->
        requireNotNull(request.body).writeTo(buffer)
        Json.parseToJsonElement(buffer.readUtf8()).jsonObject
    }

    private fun repository(host: String, respond: (Request) -> Pair<Int, String>): MemosV1Repository {
        val url = "https://$host.test/notes/"
        val mediaType = "application/json".toMediaType()
        val client = OkHttpClient.Builder()
            .addInterceptor(MemosApiPathInterceptor(url))
            .addInterceptor { chain ->
                val request = chain.request()
                val (code, body) = respond(request)
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                    .code(code).message("test").header("Content-Type", mediaType.toString())
                    .body(body.toResponseBody(mediaType)).build()
            }.build()
        val api = Retrofit.Builder().baseUrl(url).client(client)
            .addConverterFactory(json.asConverterFactory(mediaType))
            .addCallAdapterFactory(ApiResponseCallAdapterFactory.create())
            .build().create(MemosV1Api::class.java)
        return MemosV1Repository(api, Account.MemosV1(MemosAccount(host = url, remoteIdentifier = "users/a")))
    }
}
