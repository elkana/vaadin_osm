package com.map.repo;

import com.map.entity.Marker;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarkerRepo extends JpaRepository<Marker, Long> {}
