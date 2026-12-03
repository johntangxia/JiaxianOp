#!/usr/bin/env python3
"""Exercise the isolated community Demo; creates one clearly labeled test article."""
import http.cookiejar
import json
import os
import time
import urllib.error
import urllib.request
from datetime import datetime
from uuid import uuid4
from zoneinfo import ZoneInfo

BASE = os.environ.get("COMMUNITY_WEB_URL", "http://localhost:8092").rstrip("/")
TODAY = datetime.now(ZoneInfo("Asia/Shanghai")).date().isoformat()


class Browser:
    def __init__(self):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.token = None
        self.me = self.request("/api/community/me")
        assert self.me["available"] and self.me["demo"] and self.me["canOpenOperations"], "需要独立社区 Demo"
        self.token = self.me["csrfToken"]

    def request(self, path, method="GET", body=None, visit=None, expected=200):
        headers = {}
        if self.token:
            headers["X-XSRF-TOKEN"] = self.token
        if visit:
            headers["X-Community-Visit"] = visit
        if body is not None:
            headers["Content-Type"] = "application/json"
        req = urllib.request.Request(BASE + path, method=method, headers=headers,
                                     data=None if body is None else json.dumps(body).encode())
        try:
            response = self.opener.open(req, timeout=20)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            value = response.read().decode()
            assert response.status == expected, f"{method} {path} returned {response.status}: {value[:320]}"
            if "application/json" in response.headers.get("Content-Type", ""):
                return json.loads(value)
            return value

    def community(self, path, *args, **kwargs):
        return self.request("/api/community" + path, *args, **kwargs)


def key():
    return str(uuid4())


def main():
    author, reader = Browser(), Browser()
    assert author.me["memberId"] != reader.me["memberId"]
    assert len(reader.community("/channels")) == 28
    reader.request("/api/admin/simulator/status", expected=403)
    reader.request("/api/admin/simulator/backfill", "POST", {}, expected=403)
    reader.request("/api/admin/points-config", expected=403)
    print("阶段一通过：28 个频道、独立会话、默认看板读权限、模拟器和管理接口受限")

    title = "社区冒烟验收 " + key()[:8]
    draft = author.community("/drafts", "POST", {
        "channelKey": "ai-learning", "type": "ARTICLE", "title": title,
        "body": "这篇文章是隔离环境中的发布、访问和计数核对样本。"
    })
    path = "/drafts/" + draft["id"]
    reader.community(path, expected=404)
    content = author.community(path + "/publish", "POST")["id"]
    assert author.community(path + "/publish", "POST")["id"] == content
    assert any(item["id"] == content for item in reader.community("/feed?channel=ai-learning")["items"])
    target = next(item["id"] for item in reader.community("/feed?channel=recommended")["items"] if item["id"] != content)
    print("阶段二通过：草稿隔离、幂等发布、已发布内容进入领域频道")

    date_range = f"from={TODAY}&to={TODAY}"
    prefix = "/operations/visit-flow?" + date_range + "&prefix=welink,content,browse,comment"
    expected_path = ["welink", "content", "browse", "comment"]

    def path_count():
        return sum(row["count"] for row in reader.community(prefix)["visits"] if row["path"][:4] == expected_path)

    before = path_count()
    visit = reader.community("/visits", "POST", {"requestId": key(), "source": "welink"})["visitId"]
    original = reader.community("/visits", "POST", {"requestId": key(), "source": "w3", "previousVisitId": visit})
    assert original["visitId"] == visit
    exposure = key()
    for event in [
        {"type": "EXPOSURE", "contentId": content, "channelKey": "ai-learning", "impressionId": exposure},
        {"type": "VIEW", "contentId": content, "channelKey": "ai-learning", "impressionId": exposure},
        {"type": "VIEW", "contentId": target, "step": "browse"},
    ]:
        event.update(eventId=key(), visitId=visit)
        reader.community("/events", "POST", event)
        reader.community("/events", "POST", event)
    comment = {"body": "已核对三步访问路径。", "operationKey": key()}
    first = reader.community(f"/contents/{target}/comments", "POST", comment, visit=visit)
    again = reader.community(f"/contents/{target}/comments", "POST", comment, visit=visit)
    assert first["id"] == again["id"]
    assert path_count() == before + 1

    url = "/api/analytics/pv/trend?granularity=DAY&forecastPeriods=0&" + date_range + "&accountId=" + str(author.me["accountId"])
    for _ in range(30):
        total = sum(point["pv"] for point in reader.request(url)["points"])
        if total:
            break
        time.sleep(1)
    assert total == 1, f"PV 汇总应为 1，实际为 {total}"
    print("阶段三通过：WeLink → 内容详情 → 继续浏览 → 评论；重复事件只记 1 次文章 PV，旧 PV 接口已更新")


if __name__ == "__main__":
    main()
