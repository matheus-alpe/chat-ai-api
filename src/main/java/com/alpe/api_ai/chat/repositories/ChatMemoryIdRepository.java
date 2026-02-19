package com.alpe.api_ai.chat.repositories;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.alpe.api_ai.chat.domains.Chat;
import com.alpe.api_ai.chat.domains.ChatMessage;

@Repository
public class ChatMemoryIdRepository {

  private final JdbcTemplate jdbcTemplate;

  public ChatMemoryIdRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * Creates a new chat session with metadata
   * 
   * @param userId      The user who owns this chat
   * @param description A friendly name for the chat (e.g., "Trip planning to
   *                    Japan")
   * @return The generated conversation_id (UUID) for this chat
   * 
   *         Why we need this:
   *         - Creates a new entry in our chat_memory table
   *         - Generates a unique UUID that Spring AI will use to store messages
   *         - Links the chat to a user and gives it a descriptive name
   *         - PostgreSQL's RETURNING clause gives us the generated UUID
   *         immediately
   */
  public String generateChatId(String userId, String description) {
    String sql = "INSERT INTO chat_memory (user_id, description) VALUES (?, ?) RETURNING conversation_id";
    return jdbcTemplate.queryForObject(sql, String.class, userId, description);
  }

  /**
   * Validates if a chat exists before using it
   * 
   * @param chatId The conversation_id to check
   * @return true if the chat exists, false otherwise
   * 
   *         Why we need this:
   *         - Prevents errors when continuing non-existent conversations
   *         - Security check to ensure valid chat IDs
   *         - Used before loading messages or sending new messages
   *         - The ?::uuid cast ensures PostgreSQL treats the parameter as a UUID
   *         type
   */
  public boolean chatIdExists(String chatId) {
    String sql = "SELECT EXISTS (SELECT 1 FROM chat_memory WHERE conversation_id = ?::uuid)";
    Boolean exists = jdbcTemplate.queryForObject(sql, Boolean.class, chatId);
    return Boolean.TRUE.equals(exists);
  }

  /**
   * Retrieves all chats for a specific user (for the sidebar)
   * 
   * @param userId The user whose chats to retrieve
   * @return List of Chat objects with id and description
   * 
   *         Why we need this:
   *         - Powers the chat list in the Angular sidebar
   *         - Shows most recent chats first (ORDER BY DESC)
   *         - Provides the friendly description for each chat
   *         - Maps database rows to our Chat record using a lambda
   */
  public List<Chat> getAllChatsForUser(String userId) {
    String sql = "SELECT conversation_id, description FROM chat_memory WHERE user_id = ? ORDER BY conversation_id DESC";
    return jdbcTemplate.query(sql,
        (rs, rowNum) -> new Chat(rs.getString("conversation_id"), rs.getString("description")),
        userId);
  }

  /**
   * Retrieves message history for a specific chat
   * 
   * @param chatId The conversation_id to get messages for
   * @return List of ChatMessage objects in chronological order
   * 
   *         Why we need this:
   *         - Displays conversation history when switching between chats
   *         - Queries Spring AI's spring_ai_chat_memory table directly
   *         - Orders by timestamp to show messages in the correct sequence
   *         - Extracts both USER and ASSISTANT messages
   * 
   *         Note: This reads from Spring AI's managed table, not our custom
   *         table!
   */
  public List<ChatMessage> getChatMessages(String chatId) {
    String sql = "SELECT content, type FROM spring_ai_chat_memory WHERE conversation_id = ? ORDER BY timestamp ASC";

    return jdbcTemplate.query(sql, (rs, rowNum) -> new ChatMessage(rs.getString("content"), rs.getString("type")),
        chatId);
  }
}
