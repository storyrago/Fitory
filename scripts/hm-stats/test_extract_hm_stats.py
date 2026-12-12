"""extract_hm_stats의 계산을 작은 가짜 거래 기록으로 확인한다. 실행: python3 -m unittest discover scripts/hm-stats"""
import unittest

import pandas as pd

import extract_hm_stats as hm


def frame(rows):
    df = pd.DataFrame(rows, columns=["t_dat", "article_id", "price"])
    df["t_dat"] = pd.to_datetime(df["t_dat"])
    return df


class MonthFactorsTest(unittest.TestCase):
    def test_평균이_1이_되게_나눈다(self):
        rows = []
        # 2019-01 ~ 2019-12, 12월만 두 배
        for month in range(1, 13):
            count = 20 if month == 12 else 10
            rows += [(f"2019-{month:02d}-15", 1, 0.05)] * count
        factors = hm.month_factors(frame(rows))
        self.assertEqual(len(factors), 12)
        self.assertAlmostEqual(sum(factors) / 12, 1.0, places=1)
        self.assertGreater(factors[11], factors[0])


class FirstMarkdownTest(unittest.TestCase):
    def test_첫_14일_중앙값보다_10퍼센트_이상_내려간_첫날을_찾는다(self):
        rows = [("2019-01-01", 7, 0.05)]
        rows += [(f"2019-01-{d:02d}", 7, 0.05) for d in range(2, 20)]
        rows += [("2019-02-10", 7, 0.035)]  # 30% 할인, 출시 40일째
        days, depths = hm.first_markdowns(frame(rows), data_start=pd.Timestamp("2018-09-20"),
                                          data_end=pd.Timestamp("2020-09-22"))
        self.assertEqual(days, [40])
        self.assertEqual(depths, [30])


class YamlTest(unittest.TestCase):
    def test_시드가_읽는_형식으로_쓴다(self):
        text = hm.to_yaml({
            "month_factors": [1.0] * 12, "launch_week_factors": [1.0] * 8,
            "first_markdown_days": [10, 20, 30, 40, 50], "markdown_depth_weights": {10: 60, 20: 40},
        })
        self.assertIn("source: HM_KAGGLE_2022", text)
        self.assertIn('"[10]": 60', text)
        self.assertIn("first-markdown-days: [10, 20, 30, 40, 50]", text)


if __name__ == "__main__":
    unittest.main()
