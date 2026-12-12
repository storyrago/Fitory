package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import com.fitory.member.domain.Member;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 다른 서비스가 부르는 회원 조회. order와 size의 시드는 이메일로 번호를 찾고, review는 번호로 작성자 이름을 찾는다.
 * nginx가 /internal/ 주소를 외부에 전달하지 않는다.
 */
@Hidden
@RestController
public class InternalMemberController {

    record MemberIdResponse(long id) {}

    record MemberNameResponse(long id, String name) {}

    private final MemberService memberService;

    public InternalMemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/internal/members")
    MemberIdResponse findByEmail(@RequestParam String email) {
        return new MemberIdResponse(memberService.findActiveIdByEmail(email));
    }

    @GetMapping("/internal/members/{memberId}")
    MemberNameResponse findById(@PathVariable long memberId) {
        Member member = memberService.findActive(memberId);
        return new MemberNameResponse(member.getId(), member.getName());
    }
}
