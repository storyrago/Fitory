import { cookies } from 'next/headers';
import { redirect } from 'next/navigation';
import { ApiError, memberApi } from './server-api';
import type { Member } from './types';

/** 상단 표시용. member 서비스가 내려가 있어도 화면은 떠야 하므로 어떤 오류든 비로그인으로 본다. */
export async function currentMember(): Promise<Member | null> {
  if (!(await cookies()).has('access_token')) {
    return null;
  }
  try {
    return await memberApi<Member>('/api/members/me');
  } catch {
    return null;
  }
}

/** 로그인이 필요한 화면에서 쓴다. 비로그인이거나 만료됐으면 로그인 화면으로 보내고, 로그인 후 path로 돌아온다. */
export async function requireMember(path: string): Promise<Member> {
  try {
    return await memberApi<Member>('/api/members/me');
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) {
      redirect(`/login?redirect=${encodeURIComponent(path)}`);
    }
    throw e;
  }
}

/** 관리자 화면에서 쓴다. 비로그인이면 로그인 화면으로, 관리자가 아니면 홈으로 보낸다. */
export async function requireAdmin(path: string): Promise<Member> {
  const member = await requireMember(path);
  if (member.role !== 'ADMIN') {
    redirect('/');
  }
  return member;
}
