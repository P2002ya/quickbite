package com.quickbite.repository;

import com.quickbite.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for saved customer delivery addresses.
 */
public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {

    List<CustomerAddress> findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(Long userId);

    Optional<CustomerAddress> findByIdAndUser_Id(Long id, Long userId);

    Optional<CustomerAddress> findByUser_IdAndDefaultAddressTrue(Long userId);

    long countByUser_Id(Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CustomerAddress a SET a.defaultAddress = false WHERE a.user.id = :userId AND a.defaultAddress = true")
    int clearDefaultForUser(@Param("userId") Long userId);
}
