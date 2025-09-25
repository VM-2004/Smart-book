package com.smart.dao;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.smart.entities.Contact;

@Repository
public interface ContactRepository extends JpaRepository<Contact, Integer> {

    // Non-paginated method to get all contacts by user ID
    List<Contact> findByUserId(int userId);

    // Paginated method using derived query
    Page<Contact> findByUserId(int userId, Pageable pageable);

    // JPQL query for paginated contacts (PRIMARY METHOD)
    @Query("SELECT c FROM Contact c WHERE c.user.id = :userId ORDER BY c.name ASC")
    Page<Contact> findContactsByUser(@Param("userId") Integer userId, Pageable pageable);

    // JPQL query for all contacts (alternative approach)
    @Query("SELECT c FROM Contact c WHERE c.user.id = :userId ORDER BY c.name ASC")
    List<Contact> findAllContactsByUser(@Param("userId") Integer userId);

    // Find by user ID with sorting (for non-paginated)
    @Query("SELECT c FROM Contact c WHERE c.user.id = :userId ORDER BY c.name ASC")
    List<Contact> findByUserIdOrderByNameAsc(@Param("userId") Integer userId);
}