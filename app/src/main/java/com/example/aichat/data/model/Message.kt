package com.example.aichat.data.model

import com.google.firebase.Timestamp

data class Message(
  val id: String = "",
  val text: String = "",
  val isFromUser: Boolean = true,
  val timestamp: Timestamp = Timestamp.now(),
  val userId: String = ""
) {
  constructor() : this("", "", true, Timestamp.now(), "")
}
