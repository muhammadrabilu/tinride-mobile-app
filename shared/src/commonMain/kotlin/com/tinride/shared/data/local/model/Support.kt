package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

// Ride chat (design 28), complaints (30) and help (31). API: docs/api/support.md.

/** The chat for one ride: who it's with, and the messages, oldest first. */
@Serializable
data class ChatThread(
    val with: ChatPeer = ChatPeer(),
    val messages: List<ChatMessage> = emptyList(),
    /** False once the trip has ended: the chat is read-only. */
    val open: Boolean = true,
)

@Serializable
data class ChatPeer(
    val name: String = "",
    /** "Your driver" / "Your passenger" */
    val role: String? = null,
    /** "Corolla PLT 482 JS" */
    val detail: String? = null,
    val phone: String? = null,
)

@Serializable
data class ChatMessage(
    val id: String = "",
    /** Sent by the person reading the thread. */
    val mine: Boolean = false,
    /** TEXT or LOCATION ("Live location shared · 30 min") */
    val kind: String = "TEXT",
    val text: String = "",
    val at: Long = 0,
    /** LOCATION: how long the location is shared for. */
    val minutes: Int? = null,
)

@Serializable
data class SendMessageRequest(val kind: String, val text: String? = null, val minutes: Int? = null)

/** A frequent question and its answer (31). */
@Serializable
data class Faq(val question: String = "", val answer: String = "")

@Serializable
data class AskRequest(val message: String)

@Serializable
data class AskReply(val reply: String = "")

/** A complaint sent to Tin Ride HQ (30); photos and files go with it as multipart parts. */
@Serializable
data class Complaint(
    val id: String = "",
    /** "#C-1042": quoted when HQ replies. */
    val reference: String = "",
)
