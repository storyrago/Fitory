package com.fitory.member.application;

import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import com.fitory.member.domain.PasswordPolicy;
import java.time.Clock;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {

    static final String PASSWORD_RULE = "비밀번호는 8자 이상 64자 이하이고 영문, 숫자, 특수문자를 각각 하나 이상 포함해야 합니다.";

    private final MemberRepository members;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public MemberService(MemberRepository members, PasswordEncoder encoder, Clock clock) {
        this.members = members;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Transactional
    public long signUp(String email, String password, String name, String phone, boolean termsAgreed) {
        if (!termsAgreed) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "termsAgreed", "약관에 동의해 주세요.");
        }
        if (!PasswordPolicy.isValid(password)) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "password", PASSWORD_RULE);
        }
        String normalized = normalize(email);
        if (members.existsByEmail(normalized)) {
            throw duplicateEmail();
        }
        try {
            // saveAndFlush는 INSERT를 바로 실행한다. 유일 제약 위반을 이 자리에서 잡기 위해서다
            Member member = Member.join(normalized, encoder.encode(password), name, phone, clock.instant());
            return members.saveAndFlush(member).getId();
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 이메일로 가입해 조회는 통과했지만 DB 유일 제약에 걸린 경우
            throw duplicateEmail();
        }
    }

    @Transactional(readOnly = true)
    public boolean isEmailAvailable(String email) {
        return !members.existsByEmail(normalize(email));
    }

    /** 이메일과 비밀번호가 맞으면 회원 번호를 돌려준다. 어느 쪽이 틀렸는지는 알려 주지 않는다. */
    @Transactional(readOnly = true)
    public long authenticate(String email, String password) {
        return members.findByEmail(normalize(email))
                .filter(Member::isActive)
                .filter(m -> encoder.matches(password, m.getPasswordHash()))
                .orElseThrow(() -> new ApiException(ErrorCode.LOGIN_FAILED))
                .getId();
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException duplicateEmail() {
        return ApiException.field(ErrorCode.EMAIL_ALREADY_EXISTS, "email", ErrorCode.EMAIL_ALREADY_EXISTS.message());
    }
}
