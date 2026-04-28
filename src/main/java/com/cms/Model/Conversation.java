package com.cms.Model;

import com.cms.Enum.ConversationStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class Conversation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int conversationId;

    @ManyToOne
    @JoinColumn(name = "initiator_id", foreignKey = @ForeignKey(name = "fk_conversation_initiator",
            foreignKeyDefinition = "FOREIGN KEY (initiator_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User initiator;

    @ManyToOne
    @JoinColumn(name = "responder_id", foreignKey = @ForeignKey(name = "fk_conversation_responder",
            foreignKeyDefinition = "FOREIGN KEY (responder_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User responder;

    @Enumerated(EnumType.STRING)
    private ConversationStatus status;

    @Column(name = "created_at")
    private LocalDateTime startedAt;

    @Column(name = "is_active")
    private boolean isActive;

    // Handles Conversation.
    public Conversation() {
        this.startedAt = LocalDateTime.now();
        this.isActive = true;
    }

    // Gets Conversation Id.
    public int getConversationId() {
        return conversationId;
    }

    // Sets Conversation Id.
    public void setConversationId(int conversationId) {
        this.conversationId = conversationId;
    }

    // Gets Initiator.
    public User getInitiator() {
        return initiator;
    }

    // Sets Initiator.
    public void setInitiator(User initiator) {
        this.initiator = initiator;
    }

    // Gets Responder.
    public User getResponder() {
        return responder;
    }

    // Sets Responder.
    public void setResponder(User responder) {
        this.responder = responder;
    }

    // Gets Status.
    public ConversationStatus getStatus() {
        return status;
    }

    // Sets Status.
    public void setStatus(ConversationStatus status) {
        this.status = status;
    }

    // Gets Started At.
    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    // Sets Started At.
    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    // Checks is Active.
    public boolean isActive() {
        return isActive;
    }

    // Sets Active.
    public void setActive(boolean active) {
        isActive = active;
    }
}
