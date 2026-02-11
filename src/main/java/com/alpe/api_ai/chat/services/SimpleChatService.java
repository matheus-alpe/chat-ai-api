package com.alpe.api_ai.chat.services;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SimpleChatService {
  private final ChatClient chatClient;

  public SimpleChatService(ChatClient.Builder chatBuilder) {
    this.chatClient = chatBuilder.build();
  }

  public String chat(String message) {
    if (message == null || message.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be null or blank");
    }

    try {
      return this.chatClient.prompt()
          .user(message)
          .call()
          .content();
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error while processing the chat message", e);
    }
  }
}
