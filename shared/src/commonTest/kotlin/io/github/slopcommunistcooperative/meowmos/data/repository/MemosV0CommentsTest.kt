package io.github.slopcommunistcooperative.meowmos.data.repository

import io.github.slopcommunistcooperative.meowmos.data.api.MemosV0ApiClient
import io.github.slopcommunistcooperative.meowmos.data.api.createMemosHttpClient
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.data.model.MemosAccount
import io.github.slopcommunistcooperative.meowmos.data.model.getOrThrow
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MemosV0CommentsTest {
    @Test fun v021ListsOnlyActiveCommentsTheAccountCanRead() = runTest {
        val wire = Wire { request ->
            when (request.url.encodedPath) {
                "/notes/api/v2/memos/12/comments" -> 200 to """{"memos":[
                    {"name":"memos/31","creator":"users/2","rowStatus":"ACTIVE","visibility":"PRIVATE","content":"not ours"},
                    {"name":"memos/32","creator":"users/1","rowStatus":"ACTIVE","visibility":"PRIVATE","content":"my comment"},
                    {"name":"memos/33","creator":"users/3","rowStatus":"ACTIVE","visibility":"PROTECTED","content":"shared comment"},
                    {"name":"memos/34","creator":"users/2","rowStatus":"ARCHIVED","visibility":"PUBLIC","content":"archived"}
                ]}"""
                "/notes/api/v2/users/1" -> 200 to """{"user":{"username":"writer","nickname":"Writer"}}"""
                "/notes/api/v2/users/3" -> 200 to """{"user":{"username":"member"}}"""
                else -> 404 to "{}"
            }
        }
        val (comments, next) = wire.repository.listComments("12", 3).getOrThrow()
        assertEquals(listOf("my comment", "shared comment"), comments.map { it.content })
        assertEquals(listOf("Writer", "member"), comments.map { it.creator?.name })
        assertNull(next)
        assertTrue(wire.requests.all { it.method == HttpMethod.Get && it.url.encodedQuery.isEmpty() })
    }

    @Test fun v021PostsTextAndAudienceAsNestedFormFields() = runTest {
        val wire = Wire { request ->
            when (request.method.value to request.url.encodedPath) {
                "GET" to "/notes/api/v2/memos/12" -> 200 to """{"memo":{"name":"memos/12","rowStatus":"ACTIVE"}}"""
                "POST" to "/notes/api/v2/memos/12/comments" ->
                    200 to """{"memo":{"name":"memos/35","creator":"users/1","visibility":"PROTECTED"}}"""
                else -> 404 to "{}"
            }
        }
        val text = "你好 + &=\n**Reply**"
        val created = wire.repository.createComment("12", text, MemoVisibility.PROTECTED, null).getOrThrow()
        assertEquals("35", created.remoteId)
        assertEquals(MemoVisibility.PROTECTED, created.visibility)
        val request = wire.requests.single { it.method == HttpMethod.Post }
        val form = request.body as FormDataContent
        assertEquals(
            mapOf("comment.content" to text, "comment.visibility" to "PROTECTED"),
            mapOf(
                "comment.content" to form.formData["comment.content"],
                "comment.visibility" to form.formData["comment.visibility"],
            ),
        )
        assertTrue(request.url.encodedQuery.isEmpty())
    }

    @Test fun v021DoesNotPostToAnUnavailableParent() = runTest {
        val wire = Wire { 404 to "{}" }
        assertTrue(wire.repository.createComment("12", "reply", MemoVisibility.PRIVATE, null) is ApiResult.Failure)
        assertEquals(listOf("GET"), wire.requests.map { it.method.value })
    }

    @Test fun v021KeepsRepliesOutOfTheMemoFeed() = runTest {
        val posts = """[
            {"id":12,"createdTs":1,"updatedTs":1,"creatorId":1,"content":"parent","pinned":false,
              "relationList":[{"memoId":35,"relatedMemoId":12,"type":"COMMENT"}]},
            {"id":35,"createdTs":2,"updatedTs":2,"creatorId":1,"content":"reply","pinned":false,
              "relationList":[{"memoId":35,"relatedMemoId":12,"type":"COMMENT"}]}
        ]"""
        val wire = Wire { request ->
            when (request.url.encodedPath) {
                "/notes/api/v1/memo" -> 200 to posts
                else -> 404 to "{}"
            }
        }
        assertEquals(listOf("parent"), wire.repository.listMemos().getOrThrow().map { it.content })
    }

    private class Wire(respondWith: (HttpRequestData) -> Pair<Int, String>) {
        val requests = mutableListOf<HttpRequestData>()
        private val url = "https://legacy.test/notes/"
        private val engine = MockEngine { request ->
            requests.add(request)
            val (code, body) = respondWith(request)
            respond(
                content = body,
                status = HttpStatusCode.fromValue(code),
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        private val api = MemosV0ApiClient(
            createMemosHttpClient(engine, url, accessToken = null, enableCalVerPathRewrite = false)
        )
        val repository = MemosV0Repository(api, Account.MemosV0(MemosAccount(host = url, remoteIdentifier = "1")))
    }
}
