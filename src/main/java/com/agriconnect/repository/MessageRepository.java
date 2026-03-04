package com.agriconnect.repository;

import com.agriconnect.entity.Message;
import com.agriconnect.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
        SELECT m FROM Message m JOIN FETCH m.sender JOIN FETCH m.receiver
        WHERE (m.sender = :u1 AND m.receiver = :u2)
           OR (m.sender = :u2 AND m.receiver = :u1)
        ORDER BY m.createdAt ASC
        """)
    List<Message> findConversation(@Param("u1") User u1, @Param("u2") User u2);

    // FIX: Hibernate 6 cannot cast entity type in CASE WHEN SELECT clause
    // Split into two queries and union in Java
    @Query("SELECT DISTINCT m.receiver FROM Message m WHERE m.sender = :user")
    List<User> findReceiversOf(@Param("user") User user);

    @Query("SELECT DISTINCT m.sender FROM Message m WHERE m.receiver = :user")
    List<User> findSendersTo(@Param("user") User user);
}
