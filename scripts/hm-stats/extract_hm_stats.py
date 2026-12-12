"""H&M Personalized Fashion Recommendations(Kaggle, 2022)의 거래 기록에서 3-B 시드 통계값을 뽑는다.

원본(transactions_train.csv)은 저장소에 넣지 않는다. 결과는 통계값만 담은 YAML이다.
실행: python3 scripts/hm-stats/extract_hm_stats.py <transactions_train.csv> <출력 yml> [--nrows N]
"""
import argparse
import sys

import pandas as pd

WEEKS = 8
REFERENCE_DAYS = 14
MARKDOWN_DROP = 0.9
QUANTILES = [0.1, 0.3, 0.5, 0.7, 0.9]
DEPTH_BINS = [10, 20, 30, 40, 50, 60]


def load(path, nrows=None):
    df = pd.read_csv(path, usecols=["t_dat", "article_id", "price"], nrows=nrows,
                     dtype={"article_id": "int64", "price": "float64"})
    df["t_dat"] = pd.to_datetime(df["t_dat"])
    return df


def month_factors(df):
    """달마다 판매 행 수. 처음과 마지막의 덜 찬 달은 빼고, 같은 달끼리 해마다 평균한 뒤 12달 평균이 1이 되게 나눈다."""
    monthly = df.groupby(df["t_dat"].dt.to_period("M")).size()
    if len(monthly) > 12:
        monthly = monthly.iloc[1:-1]
    by_month = monthly.groupby(monthly.index.month).mean()
    by_month = by_month.reindex(range(1, 13)).fillna(by_month.mean())
    return [round(v, 2) for v in (by_month / by_month.mean()).tolist()]


def _launched_inside(df, data_start, data_end, min_days_after_start, min_days_before_end):
    launch = df.groupby("article_id")["t_dat"].min().rename("launch")
    ok = launch[(launch >= data_start + pd.Timedelta(days=min_days_after_start))
                & (launch <= data_end - pd.Timedelta(days=min_days_before_end))]
    return df.join(ok, on="article_id", how="inner")


def launch_week_factors(df, data_start, data_end):
    """데이터 시작 28일 뒤 ~ 끝 8주 전에 처음 팔린 상품만 본다. 주차별 상품당 평균 판매를 7·8주차 평균으로 나눈다."""
    d = _launched_inside(df, data_start, data_end, 28, WEEKS * 7)
    week = (d["t_dat"] - d["launch"]).dt.days // 7
    d = d[week < WEEKS].assign(week=week[week < WEEKS])
    per_week = d.groupby("week").size() / d["article_id"].nunique()
    per_week = per_week.reindex(range(WEEKS)).fillna(0)
    steady = per_week.iloc[-2:].mean()
    return [round(v / steady, 2) for v in per_week.tolist()]


def first_markdowns(df, data_start, data_end):
    """상품마다 첫 14일 판매가 중앙값을 기준으로, 하루 중앙값이 기준의 90% 이하로 처음 내려간 날과 그 폭(10% 단위)."""
    d = _launched_inside(df, data_start, data_end, 28, 120)
    days, depths = [], []
    for _, g in d.groupby("article_id"):
        launch = g["launch"].iloc[0]
        age = (g["t_dat"] - launch).dt.days
        reference = g.loc[age < REFERENCE_DAYS, "price"].median()
        daily = g.loc[age >= REFERENCE_DAYS].groupby("t_dat")["price"].median()
        dropped = daily[daily <= reference * MARKDOWN_DROP]
        if dropped.empty:
            continue
        first_day = dropped.index[0]
        depth = int(round((1 - dropped.iloc[0] / reference) * 10)) * 10
        days.append(int((first_day - launch).days))
        depths.append(min(max(depth, DEPTH_BINS[0]), DEPTH_BINS[-1]))
    return days, depths


def summarize(df):
    data_start, data_end = df["t_dat"].min(), df["t_dat"].max()
    days, depths = first_markdowns(df, data_start, data_end)
    if not days:
        raise SystemExit("첫 할인을 찾은 상품이 없습니다. --nrows를 늘려 다시 실행하세요.")
    quantiles = pd.Series(days).quantile(QUANTILES).round().astype(int).tolist()
    counts = pd.Series(depths).value_counts()
    weights = {b: int(round(counts.get(b, 0) * 100 / len(depths))) for b in DEPTH_BINS}
    return {
        "month_factors": month_factors(df),
        "launch_week_factors": launch_week_factors(df, data_start, data_end),
        "first_markdown_days": quantiles,
        "markdown_depth_weights": {k: v for k, v in weights.items() if v > 0},
        "articles_with_markdown": len(days),
    }


def to_yaml(stats):
    def floats(values):
        return "[" + ", ".join(f"{v:.2f}" for v in values) + "]"

    lines = [
        "# 3-B 시드가 쓰는 판매·할인 통계값. scripts/hm-stats/extract_hm_stats.py가 만든 파일이다.",
        "# 출처: H&M Personalized Fashion Recommendations(Kaggle, 2022) 거래 기록. 원본은 저장소에 넣지 않는다.",
        "fitory:",
        "  insight-seed:",
        "    source: HM_KAGGLE_2022",
        "    # 1월~12월 판매 배율(평균 1)",
        f"    month-factors: {floats(stats['month_factors'])}",
        "    # 출시 뒤 1주차~8주차 판매 배율(7·8주차 평균이 1)",
        f"    launch-week-factors: {floats(stats['launch_week_factors'])}",
        "    # 출시 뒤 첫 할인까지 걸린 날의 10·30·50·70·90% 분위",
        "    first-markdown-days: [" + ", ".join(str(v) for v in stats["first_markdown_days"]) + "]",
        "    # 첫 할인 폭(%)별 비중",
        "    markdown-depth-weights:",
    ]
    lines += [f'      "[{depth}]": {weight}' for depth, weight in stats["markdown_depth_weights"].items()]
    return "\n".join(lines) + "\n"


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("transactions")
    parser.add_argument("output")
    parser.add_argument("--nrows", type=int, default=None, help="앞에서부터 이만큼만 읽는다(시험용)")
    args = parser.parse_args(argv)
    stats = summarize(load(args.transactions, args.nrows))
    with open(args.output, "w", encoding="utf-8") as f:
        f.write(to_yaml(stats))
    print(f"첫 할인을 찾은 상품 {stats['articles_with_markdown']}개. {args.output}에 썼습니다.")


if __name__ == "__main__":
    main(sys.argv[1:])
