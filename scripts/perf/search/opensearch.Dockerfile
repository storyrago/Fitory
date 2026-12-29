# 검색 속도 비교용 OpenSearch. 한국어 형태소 분석기(nori) 플러그인을 넣는다.
FROM opensearchproject/opensearch:3.10.1
RUN /usr/share/opensearch/bin/opensearch-plugin install --batch analysis-nori
