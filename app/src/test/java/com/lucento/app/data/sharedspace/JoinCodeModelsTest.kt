package com.lucento.app.data.sharedspace

import com.lucento.app.domain.SpaceRole
import com.lucento.app.feature.sharedspace.closesOnJoin
import com.lucento.app.feature.sharedspace.endedText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lucento Shared codes (docs/shared/JOIN_CODES.md): what the server's answers become in the app. */
class JoinCodeModelsTest {

    private fun parse(json: String) = SharedSpaceSnapshot.fromJson(Json.parseToJsonElement(json).jsonObject)

    @Test
    fun `the Owner's code and the people asking with it are read from the snapshot`() {
        val s = parse(
            """
            {"role":"OWNER","owner_id":"o1","owner_label":"Olivia","owner_email":"olivia@example.com","max_partners":1,
             "members":[],"invites":[],"received":[],"my_requests":[],
             "join_code":{"id":"c1","code":"AbCdEfGhIjKlMnOpQrStUv","created_at":"2026-11-30T10:00:00Z","expires_at":"2026-12-07T10:00:00Z"},
             "join_requests":[{"id":"q1","label":"Pat","email":"pat@example.com","created_at":"2026-11-30T10:01:00Z"},
                              {"id":"q2","label":"","email":"quinn@example.com","created_at":null}]}
            """,
        )
        assertEquals(JoinCode("c1", "AbCdEfGhIjKlMnOpQrStUv", "2026-11-30T10:00:00Z", "2026-12-07T10:00:00Z"), s.joinCode)
        assertEquals(listOf("Pat", "quinn"), s.joinRequests.map { it.displayName })
        assertNull(s.waitingRequest)
    }

    @Test
    fun `the caller's own requests say where each one stands`() {
        val s = parse(
            """
            {"role":null,"max_partners":0,"received":[],
             "my_requests":[{"id":"q2","status":"pending","label":"Pat","owner_label":"Olivia","owner_email_hint":"o•••@example.com"},
                            {"id":"q1","status":"turned_away","label":"Pat","owner_label":"","owner_email_hint":""},
                            {"id":"q0","status":"something_new","label":"Pat","owner_label":"Olivia","owner_email_hint":""}]}
            """,
        )
        assertEquals(listOf(JoinRequestStatus.PENDING, JoinRequestStatus.TURNED_AWAY, JoinRequestStatus.EXPIRED), s.myRequests.map { it.status })
        assertEquals("q2", s.waitingRequest?.id)
        assertEquals("Olivia", s.waitingRequest?.ownerName)
        assertEquals("the person who invited you", s.myRequests[1].ownerName)
        assertNull("no code for anyone but its Owner", s.joinCode)
    }

    @Test
    fun `a server without codes reads as before - nothing new is assumed`() {
        val s = parse("""{"role":"OWNER","owner_id":"o1","members":[],"invites":[],"received":[]}""")
        assertNull(s.joinCode)
        assertTrue(s.joinRequests.isEmpty() && s.myRequests.isEmpty())
    }

    @Test
    fun `a snapshot saved on the phone keeps the code fields, and one saved by an older version still reads`() {
        val json = Json { ignoreUnknownKeys = true }
        val snapshot = SharedSpaceSnapshot(
            role = SpaceRole.OWNER, ownerId = "o1",
            joinCode = JoinCode("c1", "AbCdEfGhIjKlMnOpQrStUv", null, null),
            joinRequests = listOf(JoinRequest("q1", "Pat", "pat@example.com", null)),
            myRequests = listOf(MyJoinRequest("q9", JoinRequestStatus.PENDING, "Me", "Alex", "a•••@example.com", null, null)),
        )
        val back = json.decodeFromString(SharedSpaceSnapshot.serializer(), json.encodeToString(SharedSpaceSnapshot.serializer(), snapshot))
        assertEquals(snapshot, back)

        val older = json.decodeFromString(SharedSpaceSnapshot.serializer(), """{"role":"OWNER","ownerId":"o1"}""")
        assertNull(older.joinCode)
        assertTrue(older.myRequests.isEmpty())
    }

    @Test
    fun `peeking at a code shows the Owner's name and an email hint, and a request already waiting`() {
        val waiting = JoinCodePreview.fromJson(
            "AbCdEfGhIjKlMnOpQrStUv",
            Json.parseToJsonElement(
                """{"owner_label":"Olivia","owner_email_hint":"o•••@example.com","expires_at":"2026-12-07T10:00:00Z","request":{"id":"q1","status":"pending"}}""",
            ).jsonObject,
        )
        assertEquals("Olivia", waiting.ownerName)
        assertEquals("q1", waiting.pendingRequestId)

        val fresh = JoinCodePreview.fromJson("AbCdEfGhIjKlMnOpQrStUv", Json.parseToJsonElement("""{"owner_label":"","request":null}""").jsonObject)
        assertNull(fresh.pendingRequestId)
        assertEquals("the person who invited you", fresh.ownerName)
    }

    @Test
    fun `every refusal around codes has its own plain sentence`() {
        val generic = sharedSpaceMessage("anything else")
        listOf(
            "code_invalid", "own_code", "too_many_requests", "space_not_open", "request_not_found", "request_cancelled",
            "request_expired", "request_admitted", "request_turned_away", "requester_owns_space", "requester_in_other_space",
            "code_limit", "request_limit", NOT_A_CODE, SCANNER_UNAVAILABLE,
        ).forEach { code ->
            val text = sharedSpaceMessage(code, other = "Pat")
            assertTrue(code, text.isNotBlank() && text != generic && !text.contains("lucento_space"))
        }
        assertEquals("Olivia’s Shared Space can’t take anyone new right now.", sharedSpaceMessage("space_not_open", "Olivia"))
        assertEquals("That Shared Space can’t take anyone new right now.", sharedSpaceMessage("space_not_open"))
    }

    @Test
    fun `an Owner's own space closes on joining only when nothing is out - no Partner, invitation or code`() {
        val empty = SharedSpaceSnapshot(role = SpaceRole.OWNER, ownerId = "me")
        assertTrue(empty.closesOnJoin)
        assertFalse(empty.copy(joinCode = JoinCode("c1", "AbCdEfGhIjKlMnOpQrStUv", null, null)).closesOnJoin)
        assertFalse(empty.copy(members = listOf(SpaceMember("p1", "Pat", "pat@example.com", null))).closesOnJoin)
    }

    @Test
    fun `an ended request is told plainly, with or without the Owner's name`() {
        val turnedAway = MyJoinRequest("q1", JoinRequestStatus.TURNED_AWAY, "Pat", "Olivia", "", null, null)
        assertTrue(endedText(turnedAway).startsWith("Olivia didn’t let this account in."))
        assertTrue(endedText(turnedAway.copy(ownerLabel = "")).startsWith("This account wasn’t let in."))
        val expired = turnedAway.copy(status = JoinRequestStatus.EXPIRED)
        assertTrue(endedText(expired).contains("Olivia’s Shared Space"))
        assertTrue(endedText(expired.copy(ownerLabel = "")).contains("join the Shared Space"))
    }
}
