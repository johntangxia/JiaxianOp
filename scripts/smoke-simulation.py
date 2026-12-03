#!/usr/bin/env python3
"""Verify two staged 1,000-visit simulations through the local community Demo."""
import argparse
import copy
import http.cookiejar
import json
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from uuid import uuid4

ROOT = "/api/community/operations/simulations"


class Client:
    def __init__(self, base):
        self.base = base.rstrip("/")
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.token = None
        viewer = self.request("/api/community/me")
        assert viewer["available"] and viewer["demo"], "请对独立社区 Demo 运行此脚本"
        self.token = viewer["csrfToken"]

    def request(self, path, body=None, run=None, expected=200):
        headers = {}
        if body is not None:
            headers["X-XSRF-TOKEN"] = self.token
            headers["Content-Type"] = "application/json"
        if run is not None:
            headers["X-Simulation-Run"] = run
        req = urllib.request.Request(self.base + path, headers=headers,
                                     data=None if body is None else json.dumps(body).encode())
        try:
            response = self.opener.open(req, timeout=30)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            raw = response.read()
            assert response.status == expected, f"{path}: HTTP {response.status}, expected {expected}"
            return json.loads(raw) if "application/json" in response.headers.get("Content-Type", "") else raw


def wait_for(client, identifier):
    started = time.monotonic()
    while time.monotonic() - started < 300:
        run = client.request(f"{ROOT}/runs/{identifier}")
        if run["status"] == "SUCCEEDED":
            return run, round(time.monotonic() - started, 1)
        assert run["status"] in ("QUEUED", "RUNNING"), run.get("failureMessage")
        time.sleep(1)
    raise AssertionError("模拟任务在 300 秒内未完成")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", default="http://localhost:8092")
    parser.add_argument("--operator-key-file", type=Path, required=True)
    parser.add_argument("--result", type=Path)
    args = parser.parse_args()
    operator, reader = Client(args.url), Client(args.url)
    catalog = reader.request(ROOT + "/scenarios")
    assert not catalog["canOperate"]
    config = next(row["defaults"] for row in catalog["scenarios"] if row["id"] == "IMPROVEMENT")
    request = {"requestKey": str(uuid4()), "config": config}
    reader.request(ROOT + "/runs", request, expected=403)
    operator.request(ROOT + "/operator", {"key": args.operator_key_file.read_text().strip()})
    assert operator.request(ROOT + "/scenarios")["canOperate"]
    first = operator.request(ROOT + "/runs", request)["runId"]
    assert operator.request(ROOT + "/runs", request)["runId"] == first
    before, first_seconds = wait_for(operator, first)

    config_after = copy.deepcopy(config)
    config_after["funnel"]["recommendationClickBps"] = 3000
    second = operator.request(ROOT + "/runs", {"requestKey": str(uuid4()), "config": config_after})["runId"]
    after, second_seconds = wait_for(operator, second)
    assert first != second
    before_metrics, after_metrics = before["resultSummary"], after["resultSummary"]
    assert before_metrics["sources"] == after_metrics["sources"]
    assert before_metrics["sources"]["welink"] == 337 and before_metrics["sources"]["w3"] == 215
    assert before_metrics["sources"]["pending"] == 34
    assert before_metrics["initialExposures"] == after_metrics["initialExposures"] == 1000
    assert before_metrics["impressions"] == after_metrics["impressions"] == 2000
    assert 1000 < before_metrics["pv"] < after_metrics["pv"]
    assert before_metrics["repliedQuestions"] > 0 and before_metrics["returningReaders"] > 0

    dates = {"from": config["from"], "to": config["to"]}
    trend = "/api/analytics/pv/trend?" + urllib.parse.urlencode({**dates, "granularity": "DAY", "forecastPeriods": 0})
    for run, summary in [(first,before_metrics),(second,after_metrics)]:
        rows = reader.request(trend, run=run)["points"]
        assert sum(row["pv"] for row in rows) == summary["pv"]
        flow = "/api/community/operations/visit-flow?" + urllib.parse.urlencode(dates)
        assert reader.request(flow, run=run)["total"] == 1000
        assert reader.request(flow + "&prefix=welink,content", run=run)["total"] == 337
        destinations = reader.request(flow.replace("visit-flow?", "visit-flow/destinations?")
                                      + "&prefix=welink,content,browse,comment", run=run)
        assert any("AI学习" in (row["title"] or "") for row in destinations)
        channel_cockpit = reader.request("/api/channels/cockpit?" + urllib.parse.urlencode(dates), run=run)
        assert isinstance(channel_cockpit,dict)
        export = "/api/creators/ranking/export?" + urllib.parse.urlencode({**dates, "simulationRun": run})
        assert "模拟专家" in reader.request(export).decode("utf-8-sig")
        leader = reader.request("/api/leaderboard/month?limit=10&period=" + config["to"][:7], run=run)
        assert "模拟" in json.dumps(leader, ensure_ascii=False)
        reader.request("/api/community/operations/simulations/runs", run=run, expected=400)
        reader.request(trend, run=str(uuid4()), expected=404)

    comparison = reader.request(ROOT + "/compare?" + urllib.parse.urlencode({"baselineRunId": first,"variantRunId": second}))
    assert [row["field"] for row in comparison["changes"]] == ["funnel.recommendationClickBps"]
    metrics = {row["key"]: row for row in comparison["metrics"]}
    assert metrics["continueRate"]["delta"] > 0
    assert reader.request(trend)["points"] != reader.request(trend, run=first)["points"]
    evidence = {"baseline": before, "variant": after, "elapsedSeconds": [first_seconds,second_seconds], "metrics": metrics}
    if args.result:
        args.result.write_text(json.dumps(evidence, ensure_ascii=False, indent=2) + "\n")
    print(f"全模拟通过：两组各 1,000 次访问，PV {before_metrics['pv']} → {after_metrics['pv']}，"
          f"继续浏览 {before_metrics['continuingVisits']} → {after_metrics['continuingVisits']}，"
          f"耗时 {first_seconds}s / {second_seconds}s。")


if __name__ == "__main__":
    main()
