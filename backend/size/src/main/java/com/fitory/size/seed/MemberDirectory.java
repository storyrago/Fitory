package com.fitory.size.seed;

import java.util.OptionalLong;

/** 시드가 이메일로 회원 번호를 찾는다. member가 아직 뜨지 않았으면 예외를 던진다. */
public interface MemberDirectory {

    OptionalLong memberIdByEmail(String email);
}
