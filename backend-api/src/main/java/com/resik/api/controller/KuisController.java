package com.resik.api.controller;

import com.resik.api.service.KuisService;
import com.resik.api.security.Akses;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/kuis")
public class KuisController {

    private final KuisService kuis;

    public KuisController(KuisService kuis) { this.kuis = kuis; }

    @GetMapping
    public Map<String, Object> mulai(Authentication auth) { return kuis.mulai(Akses.userId(auth)); }

    @PostMapping("/hasil")
    @PreAuthorize("hasRole('MASYARAKAT')")
    public Map<String, Object> hasil(@RequestBody KuisService.Jawaban jawaban, Authentication auth) { return kuis.nilai(Akses.userId(auth), jawaban); }
}
