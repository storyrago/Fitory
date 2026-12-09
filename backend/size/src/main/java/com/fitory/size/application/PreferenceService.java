package com.fitory.size.application;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.FitPreferenceRepository;
import com.fitory.size.domain.FitPreferenceSetting;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceService {

    private final FitPreferenceRepository preferences;

    public PreferenceService(FitPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    /** 근소할 때 고른 딱 맞게(SNUG) / 넉넉하게(ROOMY). 카테고리마다 하나이고 다시 고르면 바꾼다. */
    @Transactional
    public void save(long memberId, Category category, FitPreference preference) {
        preferences.findByMemberIdAndCategory(memberId, category).ifPresentOrElse(
                setting -> setting.change(preference),
                () -> preferences.save(new FitPreferenceSetting(memberId, category, preference)));
    }
}
