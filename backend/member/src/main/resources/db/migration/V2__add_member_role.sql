-- 관리자는 취소 신청을 승인하거나 거절한다. 역할을 바꾸는 기능은 아직 없다
ALTER TABLE members
    ADD COLUMN role varchar(10) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN'));
