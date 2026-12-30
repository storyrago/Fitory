package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class DictionaryReaderTest extends IntegrationTest {

    @Autowired
    DictionaryReader reader;

    @Test
    void 사전은_이름을_단어로_나누고_소문자로_바꿔_중복_없이_준다() {
        brand("Northern 웍스");
        brand("노던 웍스");

        List<String> words = reader.words();

        assertThat(words).contains("northern", "노던", "웍스", "린넨")
                .doesNotContain("Northern", "노던 웍스", "")
                .doesNotHaveDuplicates();
    }
}
