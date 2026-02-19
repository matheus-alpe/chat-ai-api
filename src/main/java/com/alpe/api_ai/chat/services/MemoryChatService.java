package com.alpe.api_ai.chat.services;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.stereotype.Service;

import com.alpe.api_ai.chat.domains.Chat;
import com.alpe.api_ai.chat.domains.ChatMessage;
import com.alpe.api_ai.chat.dtos.ChatStartResponse;
import com.alpe.api_ai.chat.repositories.ChatMemoryIdRepository;

@Service
public class MemoryChatService {
  private static final String DEFAULT_USER_ID = "default-user";
  private static final String DESCRIPTION_PROMPT = "Generate a concise description for this chat based on the initial message, limiting the description to 30 characters: \"%s\"";

  private final ChatClient chatClient;
  private final ChatMemoryIdRepository chatMemoryRepository;

  public MemoryChatService(
      ChatClient.Builder chatClientBuilder,
      JdbcChatMemoryRepository jdbcChatMemoryRepository,
      ChatMemoryIdRepository chatMemoryRepository) {
    this.chatMemoryRepository = chatMemoryRepository;

    ChatMemory chatMemory = MessageWindowChatMemory.builder()
        .chatMemoryRepository(jdbcChatMemoryRepository)
        .maxMessages(10)
        .build();

    this.chatClient = chatClientBuilder
        .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
        .build();
  }

  /**
   * Retrieves all chat conversations for display in the sidebar
   * 
   * @return List of Chat objects with id and description
   */
  public List<Chat> getAllChats() {
    return this.chatMemoryRepository.getAllChatsForUser(DEFAULT_USER_ID);
  }

  /**
   * Loads the complete message history for a specific chat
   * 
   * Called when user clicks on a chat in the sidebar.
   * Retrieves all USER and ASSISTANT messages in chronological order.
   * 
   * @param chatId The conversation_id to load
   * @return List of ChatMessage objects
   */
  public List<ChatMessage> getChatMessages(String chatId) {
    return this.chatMemoryRepository.getChatMessages(chatId);
  }

  /**
   * Continues an existing conversation with a new message
   * 
   * This is the core chat method that:
   * 1. Validates the chat exists (security + error prevention)
   * 2. Sends the message to AI with conversation context
   * 3. The MessageChatMemoryAdvisor automatically:
   * - Retrieves previous messages from database
   * - Injects them into the AI prompt
   * - Stores the new user message
   * - Stores the AI response
   * 
   * The critical part: .advisors(a -> a.param(ChatMemory.CONVERSATION_ID,
   * chatId))
   * This tells Spring AI which conversation this message belongs to,
   * ensuring isolated memory contexts between different chats.
   * 
   * @param chatId  The UUID of the existing conversation
   * @param message The new user message
   * @return The AI's response as a String
   */
  public String chat(String chatId, String message) {
    if (!this.chatMemoryRepository.chatIdExists(chatId)) {
      throw new IllegalArgumentException("Chat ID does not exist: " + chatId);
    }

    return this.chatClient.prompt()
        .user(message)
        .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, chatId))
        .call()
        .content();
  }

  /**
   * Creates a new chat conversation with the user's first message
   * 
   * This orchestrates multiple operations:
   * 1. Uses AI to generate a descriptive title from the user's message
   * 2. Creates a new chat entry in our database with that description
   * 3. Sends the message to AI and gets the response
   * 4. Returns everything the frontend needs (chatId, response, description)
   * 
   * Why generate descriptions?
   * - Users can easily identify conversations in the sidebar
   * - Better than "Chat 1", "Chat 2", etc.
   * - The AI creates meaningful titles like "Recipe for chocolate cake"
   * 
   * @param message The user's first message
   * @return ChatStartResponse with chatId, AI response, and generated description
   */
  public ChatStartResponse createChatWithResponse(String message) {
    String description = this.generateDescription(message);
    String chatId = this.chatMemoryRepository.generateChatId(DEFAULT_USER_ID, description);
    String response = this.chat(chatId, message);
    return new ChatStartResponse(chatId, response, description);
  }

  /**
   * Uses AI to generate a descriptive title for the chat
   * 
   * Called when starting a new conversation.
   * Example: User message "I want to plan a trip to Japan"
   * Generated description: "Trip planning to Japan"
   * 
   * Note: This is a separate AI call without memory context.
   * We limit to 30 characters to fit nicely in the sidebar.
   * 
   * @param message The user's first message
   * @return A short descriptive title (max 30 chars)
   */
  private String generateDescription(String message) {
    String prompt = String.format(DESCRIPTION_PROMPT, message);

    return this.chatClient.prompt()
        .user(prompt)
        .call()
        .content();
  }
}
