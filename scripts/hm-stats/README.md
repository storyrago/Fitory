# H&M 통계값 추출

3-B 시드(`backend/product/src/main/resources/seed-hm-stats.yml`)의 판매·할인 통계값을 H&M 공개 거래 기록에서 다시 만든다.
원본 데이터는 저장소에 넣지 않는다. 결과 파일에는 월별 계수, 출시 뒤 주차별 계수, 첫 할인 시점 분위, 할인 폭 비중만 들어간다.

## 1. 대회 규칙 확인 (먼저)

https://www.kaggle.com/competitions/h-and-m-personalized-fashion-recommendations/rules 에서 데이터 사용 조건을 읽는다.
공개 저장소에 데이터에서 뽑은 통계값을 넣어도 되는지 분명하지 않거나 막혀 있으면 이 스크립트를 돌리지 않는다.
그때는 `seed-hm-stats.yml`의 `source: HYPOTHESIS`(가설값)를 그대로 쓰고 README의 "할인 사유 > 한계"에 적는다.

## 2. 내려받기

Kaggle 계정과 API 토큰(`~/.kaggle/kaggle.json`)이 필요하다. 대회 페이지에서 규칙에 동의한 뒤:

    pip install --user kaggle pandas
    mkdir -p scripts/hm-stats/data
    kaggle competitions download -c h-and-m-personalized-fashion-recommendations -f transactions_train.csv -p scripts/hm-stats/data
    unzip scripts/hm-stats/data/transactions_train.csv.zip -d scripts/hm-stats/data

`scripts/hm-stats/data/`는 `.gitignore`에 들어 있다.

## 3. 실행

    python3 -I scripts/hm-stats/extract_hm_stats.py scripts/hm-stats/data/transactions_train.csv \
        backend/product/src/main/resources/seed-hm-stats.yml

약 3,100만 행이라 메모리 4GB 이상, 몇 분이 걸린다. 먼저 `--nrows 2000000`으로 시험해 볼 수 있다.

## 4. 확인

    cd backend/product && ./gradlew test --tests 'com.fitory.product.seed.*'

시나리오와 비율 테스트(`InsightSeederTest`)가 통과하면 `seed-hm-stats.yml`을 커밋한다.
비율 테스트가 실패하면 기준이 아니라 `application.yml`의 시드 가설값(`supply-days-median`, `markdown-age-max-days`)을 조정한다.

## 테스트

    cd scripts/hm-stats && python3 -m unittest test_extract_hm_stats -v
