package com.resik.api.controller;

import com.resik.api.entity.Masyarakat;
import com.resik.api.repository.UserRepository;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final UserRepository userRepo;

    public LeaderboardController(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    @GetMapping
    public List<Map<String, Object>> getLeaderboard() {
        List<Masyarakat> users = userRepo.findLeaderboardOrderByPoinDesc();
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        for (Masyarakat u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rank", rank++);
            m.put("userId", u.getId());
            m.put("nama", u.getNama());
            m.put("poin", u.getPoinReward() != null ? u.getPoinReward() : 0);
            m.put("saldo", u.getSaldoDompet());
            result.add(m);
        }
        return result;
    }
}
