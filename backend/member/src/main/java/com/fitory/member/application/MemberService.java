package com.fitory.member.application;

import com.fitory.member.domain.AddressRepository;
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
    private final AddressRepository addresses;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public MemberService(MemberRepository members, AddressRepository addresses, PasswordEncoder encoder, Clock clock) {
        this.members = members;
        this.addresses = addresses;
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

    /** 이메일과 비밀번호가 맞으면 회원을 돌려준다. 어느 쪽이 틀렸는지는 알려 주지 않는다. */
    @Transactional(readOnly = true)
    public Member authenticate(String email, String password) {
        return members.findByEmail(normalize(email))
                .filter(Member::isActive)
                .filter(m -> encoder.matches(password, m.getPasswordHash()))
                .orElseThrow(() -> new ApiException(ErrorCode.LOGIN_FAILED));
    }

    @Transactional(readOnly = true)
    public Member get(long memberId) {
        return members.findById(memberId).filter(Member::isActive)
                .orElseThrow(() -> new ApiException(ErrorCode.LOGIN_REQUIRED));
    }

    /** 다른 서비스의 시드가 이메일로 회원 번호를 찾을 때 쓴다. 탈퇴한 회원은 없는 것으로 본다. */
    @Transactional(readOnly = true)
    public long findActiveIdByEmail(String email) {
        return members.findByEmail(normalize(email))
                .filter(Member::isActive)
                .map(Member::getId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    /** 다른 서비스가 회원 이름을 물을 때 쓴다(review의 작성자 이름). 탈퇴한 회원은 없는 것으로 본다. */
    @Transactional(readOnly = true)
    public Member findActive(long memberId) {
        return members.findById(memberId).filter(Member::isActive)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    /** newPassword가 null이거나 비어 있으면 비밀번호는 바꾸지 않는다. */
    @Transactional
    public Member updateProfile(long memberId, String currentPassword, String name, String phone, String newPassword) {
        Member member = get(memberId);
        checkCurrentPassword(member, currentPassword);
        String hash = member.getPasswordHash();
        if (newPassword != null && !newPassword.isEmpty()) {
            if (!PasswordPolicy.isValid(newPassword)) {
                throw ApiException.field(ErrorCode.INVALID_INPUT, "newPassword", PASSWORD_RULE);
            }
            hash = encoder.encode(newPassword);
        }
        // 값만 바꾼다. 트랜잭션이 끝날 때 JPA가 UPDATE를 실행한다
        member.changeProfile(name, phone, hash);
        return member;
    }

    /** 개인정보를 비우고 배송지를 모두 지운다. 회원 행은 남긴다. */
    @Transactional
    public void withdraw(long memberId, String currentPassword) {
        Member member = get(memberId);
        checkCurrentPassword(member, currentPassword);
        addresses.deleteByMemberId(memberId);
        member.withdraw(clock.instant());
    }

    /** 그 이메일의 회원이 없을 때만 관리자를 만든다. 이미 있으면 역할을 바꾸지 않는다. */
    @Transactional
    public boolean createAdminIfAbsent(String email, String password) {
        String normalized = normalize(email);
        if (members.existsByEmail(normalized)) {
            return false;
        }
        if (!PasswordPolicy.isValid(password)) {
            throw new IllegalArgumentException("관리자 비밀번호가 규칙에 맞지 않습니다. " + PASSWORD_RULE);
        }
        members.save(Member.joinAdmin(normalized, encoder.encode(password), clock.instant()));
        return true;
    }

    private void checkCurrentPassword(Member member, String currentPassword) {
        if (!encoder.matches(currentPassword, member.getPasswordHash())) {
            throw ApiException.field(ErrorCode.WRONG_CURRENT_PASSWORD, "currentPassword",
                    ErrorCode.WRONG_CURRENT_PASSWORD.message());
        }
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException duplicateEmail() {
        return ApiException.field(ErrorCode.EMAIL_ALREADY_EXISTS, "email", ErrorCode.EMAIL_ALREADY_EXISTS.message());
    }
}
