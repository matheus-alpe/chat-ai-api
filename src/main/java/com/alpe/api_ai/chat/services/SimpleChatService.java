package com.alpe.api_ai.chat.services;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SimpleChatService {

  private final ChatClient chatClient;

  public SimpleChatService(ChatClient.Builder chatBuilder, ChatMemory chatMemory) {
    this.chatClient = chatBuilder
        .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
        .build();
  }

  public String chat(String message) {
    if (message == null || message.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be null or blank");
    }

    return this.chatClient.prompt()
        .user(message)
        .call()
        .content();
  }
}
