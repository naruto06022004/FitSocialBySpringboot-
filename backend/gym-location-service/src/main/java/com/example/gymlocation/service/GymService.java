package com.example.gymlocation.service;

import com.example.gymlocation.domain.Gym;
import com.example.gymlocation.integration.GymEvent;
import com.example.gymlocation.integration.GymKafkaPublisher;
import com.example.gymlocation.integration.RedisAuditLogger;
import com.example.gymlocation.repo.GymRepository;
import com.example.gymlocation.security.JwtStaff;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GymService implements ApplicationRunner {
    private final GymRepository repo;
    private final RedisAuditLogger audit;
    private final GymKafkaPublisher kafka;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repo.count() > 0) return;
        Instant t = Instant.now();
        repo.save(Gym.builder().name("Fitnet Gym Q1").address("Quận 1, TP.HCM").latitude(10.78).longitude(106.70).createdAt(t).build());
        repo.save(Gym.builder().name("Fitnet Gym Thủ Đức").address("TP. Thủ Đức").latitude(10.85).longitude(106.73).createdAt(t).build());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        return repo.findAll().stream().map(this::toMap).toList();
    }

    @Transactional
    public Map<String, Object> create(Jwt jwt, String name, String address, Double lat, Double lng) {
        if (!JwtStaff.isAdminOrStaff(jwt)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Instant t = Instant.now();
        Gym g = Gym.builder().name(name).address(address).latitude(lat).longitude(lng).createdAt(t).build();
        g = repo.save(g);
        audit.append("GYM_CREATED", JwtStaff.sub(jwt), Map.of("id", g.getId()));
        kafka.send(GymEvent.builder().type("GYM_CREATED").gymId(g.getId()).actor(JwtStaff.sub(jwt)).ts(t.toEpochMilli()).build());
        return toMap(g);
    }

    private Map<String, Object> toMap(Gym g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId().intValue());
        m.put("name", g.getName());
        m.put("address", g.getAddress() != null ? g.getAddress() : "");
        if (g.getLatitude() != null) m.put("latitude", g.getLatitude());
        if (g.getLongitude() != null) m.put("longitude", g.getLongitude());
        return m;
    }
}
