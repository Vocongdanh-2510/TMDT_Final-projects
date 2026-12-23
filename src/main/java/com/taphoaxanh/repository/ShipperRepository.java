package com.taphoaxanh.repository;

import com.taphoaxanh.model.Shipper;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShipperRepository extends JpaRepository<Shipper, Long> {
    Optional<Shipper> findByUsernameIgnoreCase(String username);
    List<Shipper> findByActiveTrueOrderByFullNameAsc();
    List<Shipper> findAllByOrderByIdDesc();
}
