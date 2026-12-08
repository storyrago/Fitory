import { sizeApi } from './server-api';
import type { SizeOptions, SizeProfile } from './size';

export type SizeFormData = { options: SizeOptions; profile: SizeProfile };

/**
 * 평소 사이즈 양식의 선택지와 저장된 값. 로그인 확인이 끝난 화면에서 부른다.
 * size가 응답하지 않으면 null이고, 화면은 양식 대신 안내를 보여 준다(설계서 9장: 다른 화면은 그대로 뜬다).
 */
export async function loadSizeForm(): Promise<SizeFormData | null> {
  try {
    const [options, profile] = await Promise.all([
      sizeApi<SizeOptions>('/api/sizes/profile/options'),
      sizeApi<SizeProfile>('/api/sizes/profile'),
    ]);
    return { options, profile };
  } catch {
    return null;
  }
}
