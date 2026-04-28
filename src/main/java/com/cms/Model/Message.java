package com.cms.Model;

import com.cms.Enum.MessageStatus;
import com.cms.Enum.MessageType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int messageId;

    @ManyToOne
    @JoinColumn(name = "sender_id", foreignKey = @ForeignKey(name = "fk_message_sender",
            foreignKeyDefinition = "FOREIGN KEY (sender_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User sender;

    @ManyToOne
    @JoinColumn(name = "receiver_id", foreignKey = @ForeignKey(name = "fk_message_receiver",
            foreignKeyDefinition = "FOREIGN KEY (receiver_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User receiver;

    @ManyToOne
    @JoinColumn(name = "conversation_id", foreignKey = @ForeignKey(name = "fk_message_conversation",
            foreignKeyDefinition = "FOREIGN KEY (conversation_id) REFERENCES conversation(conversation_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private Conversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type")
    private MessageType messageType;  

    @Column(name = "content", nullable = false)
    private String content;

    @Column(name = "timestamp")
    private LocalDateTime sentAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private MessageStatus status;  

    @Column(name = "is_read")
    private boolean isRead;

    // Handles Message.
    public Message() {
        this.sentAt = LocalDateTime.now();
        this.status = MessageStatus.SENT;
        this.isRead = false;
    }

    // Gets Message Id.
    public int getMessageId() {
        return messageId;
    }

    // Sets Message Id.
    public void setMessageId(int messageId) {
        this.messageId = messageId;
    }

    // Gets Sender.
    public User getSender() {
        return sender;
    }

    // Sets Sender.
    public void setSender(User sender) {
        this.sender = sender;
    }

    // Gets Receiver.
    public User getReceiver() {
        return receiver;
    }

    // Sets Receiver.
    public void setReceiver(User receiver) {
        this.receiver = receiver;
    }

    // Gets Conversation.
    public Conversation getConversation() {
        return conversation;
    }

    // Sets Conversation.
    public void setConversation(Conversation conversation) {
        this.conversation = conversation;
    }

    // Gets Message Type.
    public MessageType getMessageType() {
        return messageType;
    }

    // Sets Message Type.
    public void setMessageType(MessageType messageType) {
        this.messageType = messageType;
    }

    // Gets Content.
    public String getContent() {
        return content;
    }

    // Sets Content.
    public void setContent(String content) {
        this.content = content;
    }

    // Gets Sent At.
    public LocalDateTime getSentAt() {
        return sentAt;
    }

    // Sets Sent At.
    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    // Gets Status.
    public MessageStatus getStatus() {
        return status;
    }

    // Sets Status.
    public void setStatus(MessageStatus status) {
        this.status = status;
    }

    // Checks is Read.
    public boolean isRead() {
        return isRead;
    }

    // Sets Read.
    public void setRead(boolean read) {
        isRead = read;
    }
}
