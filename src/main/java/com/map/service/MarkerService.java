package com.map.service;

import com.map.entity.Marker;
import com.map.repo.MarkerRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MarkerService {
    private final MarkerRepo repo;

    public List<Marker> getAll() { return repo.findAll(); }

    public Marker save(String label, double lat, double lng) {
        return repo.save(Marker.builder().label(label).lat(lat).lng(lng).build());
    }

    public void delete(Long id) { repo.deleteById(id); }
}
