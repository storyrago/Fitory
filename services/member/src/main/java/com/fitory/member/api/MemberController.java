package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping
    ResponseEntity<Map<String, Long>> signUp(@Valid @RequestBody SignUpRequest req) {
        long id = memberService.signUp(req.email(), req.password(), req.name(), req.phone(), req.termsAgreed());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @GetMapping("/email-availability")
    Map<String, Boolean> emailAvailability(@RequestParam String email) {
        return Map.of("available", memberService.isEmailAvailable(email));
    }
}
