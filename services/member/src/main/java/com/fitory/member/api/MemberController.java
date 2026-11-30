package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "회원가입", description = "가입과 이메일 중복 확인. 로그인 없이 호출한다")
@RestController
@RequestMapping("/api/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @Operation(summary = "회원가입")
    @PostMapping
    ResponseEntity<Map<String, Long>> signUp(@Valid @RequestBody SignUpRequest req) {
        long id = memberService.signUp(req.email(), req.password(), req.name(), req.phone(), req.termsAgreed());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @Operation(summary = "이메일 중복 확인")
    @GetMapping("/email-availability")
    Map<String, Boolean> emailAvailability(@RequestParam String email) {
        return Map.of("available", memberService.isEmailAvailable(email));
    }
}
