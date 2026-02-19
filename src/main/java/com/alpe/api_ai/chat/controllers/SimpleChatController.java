package com.alpe.api_ai.chat.controllers;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alpe.api_ai.chat.dtos.ChatRequest;
import com.alpe.api_ai.chat.dtos.ChatResponseDTO;
import com.alpe.api_ai.chat.services.SimpleChatService;

@RestController
@RequestMapping("v1/chat")
public class SimpleChatController {
  private final SimpleChatService chatService;

  public SimpleChatController(SimpleChatService chatService) {
    this.chatService = chatService;
  }

  @PostMapping
  public ChatResponseDTO chat(@RequestBody ChatRequest request) {
    return new ChatResponseDTO(this.chatService.chat(request.message()));
  }
}
