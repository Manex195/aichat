package com.example.aichat.data.repository

import com.example.aichat.BuildConfig
import com.example.aichat.data.model.Message
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ChatRepository {
  private val firestore = FirebaseFirestore.getInstance()
  private val auth = FirebaseAuth.getInstance()

  private val generativeModel = GenerativeModel(
    modelName = "gemini-pro",
    apiKey = BuildConfig.GEMINI_API_KEY,
    generationConfig = generationConfig {
      temperature = 0.7f
      topK = 40
      topP = 0.95f
      maxOutputTokens = 1024
    }
  )

  init {
    if (auth.currentUser == null) {
      auth.signInAnonymously()
    }
  }

  suspend fun sendMessageToGemini(message: String): String {
    return try {
      val response = generativeModel.generateContent(message)
      response.text ?: "Sorry, I couldn't generate a response."
    } catch (e: Exception) {
      "Error: ${e.message}"
    }
  }

  suspend fun saveMessage(message: Message) {
    try {
      val userId = auth.currentUser?.uid ?: return
      val messageWithUserId = message.copy(userId = userId, id = UUID.randomUUID().toString())

      firestore.collection("messages")
        .document(messageWithUserId.id)
        .set(messageWithUserId)
        .await()
    } catch (e: Exception) {
      throw e
    }
  }

  fun getMessagesFlow(): Flow<List<Message>> = callbackFlow {
    val userId = auth.currentUser?.uid ?: ""
    val listener = firestore.collection("messages")
      .whereEqualTo("userId", userId)
      .orderBy("timestamp", Query.Direction.ASCENDING)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          close(error)
          return@addSnapshotListener
        }

        val messages = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(Message::class.java)?.copy(id = doc.id)
        } ?: emptyList()

        trySend(messages)
      }

    awaitClose { listener.remove() }
  }
}