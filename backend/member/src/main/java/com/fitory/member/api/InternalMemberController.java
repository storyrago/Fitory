package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** order와 size의 시드가 시연 회원의 번호를 찾을 때 부른다. nginx가 /internal/ 주소를 외부에 전달하지 않는다. */
@Hidden
@RestController
public class InternalMemberController {

    record MemberIdResponse(long id) {}

    private final MemberService memberService;

    public InternalMemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/internal/members")
    MemberIdResponse findByEmail(@RequestParam String email) {
        return new MemberIdResponse(memberService.findActiveIdByEmail(email));
    }
}
