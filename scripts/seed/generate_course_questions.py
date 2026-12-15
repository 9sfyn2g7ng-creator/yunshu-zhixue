#!/usr/bin/env python3
"""为在线课程生成练习题并写入 seed SQL。

按题型分批调用模型（默认 3 门课并发），避免单次生成 20 题导致超时。
用法：
  python scripts/seed/generate_course_questions.py --course-ids 6 --apply
  python scripts/seed/generate_course_questions.py --apply

环境变量（可写入 backend/.env.local）：
  AI_BASE_URL / AI_API_KEY / AI_MODEL
"""
import argparse
import concurrent.futures
import json
import os
import re
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ENV_FILE = ROOT / "backend" / ".env.local"
OUTPUT = ROOT / "scripts" / "sql" / "seed-questions-extra.sql"
USER = "yunshu_app"
PASSWORD = "yunshu_dev_app_2026"
DB = "yunshu_zhixue"
QUOTAS = {"judgment": 4, "single": 8, "multiple": 4, "short": 4}
TYPE_LABELS = {"judgment": "判断题", "single": "单选题", "multiple": "多选题", "short": "简答题"}
MAX_TOKENS = {"judgment": 6000, "single": 8000, "multiple": 6000, "short": 7000}
TOTAL = 20
PRINT_LOCK = threading.Lock()


def log(*args):
    with PRINT_LOCK:
        print(*args, flush=True)


def load_env():
    if not ENV_FILE.exists():
        return
    for line in ENV_FILE.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        os.environ.setdefault(key.strip(), value.strip())


def mysql(sql):
    result = subprocess.run(
        ["docker", "exec", "-i", "yunshu-mysql", "mysql", "-N",
         "--default-character-set=utf8mb4", f"-u{USER}", f"-p{PASSWORD}", DB, "-e", sql],
        capture_output=True, text=True, encoding="utf-8")
    if result.returncode != 0:
        raise RuntimeError(result.stderr)
    return result.stdout


def load_courses(course_ids):
    sql = """
        SELECT c.id, d.name, s.name, c.name
        FROM course c
        JOIN learning_stage s ON s.id = c.stage_id
        JOIN learning_direction d ON d.id = s.direction_id
        WHERE c.status = 'online'
        ORDER BY d.sort_order, s.sort_order, c.sort_order
    """
    rows = [line.split("\t") for line in mysql(sql).strip().splitlines() if line.strip()]
    if course_ids:
        wanted = set(str(x) for x in course_ids)
        rows = [row for row in rows if row[0] in wanted]
    return [{"id": int(r[0]), "direction": r[1], "stage": r[2], "course": r[3]} for r in rows]


def existing_stems(course_id):
    out = mysql(f"SELECT stem FROM question WHERE course_id={course_id} AND status='online';")
    return {normalize(item) for item in out.splitlines() if item.strip()}


def normalize(text):
    return re.sub(r"\s+", "", text or "").lower()


def prompt(course, qtype, count):
    label = TYPE_LABELS[qtype]
    return f"""
你是「云枢智学」的课程题库编辑。为下面这门课生成 {count} 道{label}：
方向：{course['direction']}
阶段：{course['stage']}
课程：{course['course']}

要求：
1. 题目必须围绕该课程的核心知识，具体、可作答，避免与其他课程或本课程已有题目重复。
2. 题干、解析、答案使用中文；代码 / 技术名词可以保留英文。
3. 难度约 70% basic、30% advanced。
4. {"判断题 options 固定为 [\"正确\",\"错误\"]，answer 为 0 或 1。" if qtype == "judgment" else ""}
{"单选题 options 为 4 个选项，answer 为 0-3 的选项下标。" if qtype == "single" else ""}
{"多选题 options 为 4 个选项，answer 为 2-3 个选项下标的数组。" if qtype == "multiple" else ""}
{"简答题 options 为 null，answer 为参考答案，score_points 为 3-5 个得分点字符串。" if qtype == "short" else ""}
5. 只输出一个 JSON 对象：{{"questions":[{{"type":"{qtype}","stem":"...","options":... ,"answer":...,"explanation":"...","difficulty":"basic|advanced","score_points":...}}]}}
   不要 Markdown 代码块，不要解释。
""".strip()


def call_model(course, qtype, count):
    base = os.environ.get("AI_BASE_URL", "").rstrip("/")
    key = os.environ.get("AI_API_KEY", "")
    model = os.environ.get("AI_MODEL", "")
    if not (base and key and model):
        raise RuntimeError("缺少 AI_BASE_URL / AI_API_KEY / AI_MODEL")
    body = {
        "model": model,
        "messages": [
            {"role": "system", "content": "你是严谨的技术课程题库编辑，只输出合法 JSON。"},
            {"role": "user", "content": prompt(course, qtype, count)},
        ],
        "max_tokens": MAX_TOKENS.get(qtype, 3000),
        "temperature": 0.4,
        "response_format": {"type": "json_object"},
    }
    request = urllib.request.Request(
        base + "/chat/completions",
        data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
        headers={"Authorization": "Bearer " + key, "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=90) as response:
        data = json.load(response)
    content = data["choices"][0]["message"].get("content") or ""
    return parse_items(content)


def parse_items(content):
    text = content.strip()
    if text.startswith("```"):
        text = re.sub(r"^```[a-zA-Z]*\s*", "", text)
        text = re.sub(r"\s*```$", "", text)
    start, end = text.find("{"), text.rfind("}")
    if start >= 0 and end > start:
        text = text[start:end + 1]
    parsed = json.loads(text)
    if isinstance(parsed, dict):
        parsed = parsed.get("questions") or parsed.get("data") or []
    if not isinstance(parsed, list):
        raise ValueError("JSON 不是题目数组")
    return parsed


def validate_item(item, expected_type):
    qtype = item.get("type")
    if qtype != expected_type:
        return None
    stem = (item.get("stem") or "").strip()
    explanation = (item.get("explanation") or "").strip()
    difficulty = item.get("difficulty")
    if not stem or not explanation or difficulty not in ("basic", "advanced"):
        return None
    options = item.get("options")
    answer = item.get("answer")
    score_points = item.get("score_points")
    if qtype == "judgment":
        if (options != ["正确", "错误"] or not isinstance(answer, int)
                or isinstance(answer, bool) or answer not in (0, 1)):
            return None
    elif qtype in ("single", "multiple"):
        if not isinstance(options, list) or len(options) != 4:
            return None
        if qtype == "single":
            if not isinstance(answer, int) or isinstance(answer, bool) or not 0 <= answer < 4:
                return None
        else:
            if (not isinstance(answer, list) or not 2 <= len(set(answer)) <= 3
                    or any(not isinstance(i, int) or isinstance(i, bool) or not 0 <= i < 4 for i in answer)):
                return None
            answer = sorted(set(answer))
            options = [str(x) for x in options]
    else:
        if options not in (None, []):
            return None
        if not isinstance(answer, str) or not answer.strip():
            return None
        if (not isinstance(score_points, list) or not 3 <= len(score_points) <= 5
                or any(not isinstance(p, str) or not p.strip() for p in score_points)):
            return None
        options = None
    return {
        "type": qtype,
        "stem": stem,
        "options": options,
        "answer": answer,
        "explanation": explanation,
        "difficulty": difficulty,
        "score_points": score_points,
    }


def generate_type(course, qtype, target, seen):
    accepted = []
    for attempt in range(1, 5):
        need = target - len(accepted)
        if need <= 0:
            break
        try:
            items = call_model(course, qtype, need)
        except Exception as ex:
            log(f"  [{course['id']}] {qtype} attempt {attempt} error: {type(ex).__name__}: {str(ex)[:140]}")
            time.sleep(2)
            continue
        added = 0
        for item in items:
            normalized = validate_item(item, qtype)
            if not normalized:
                continue
            key = normalize(normalized["stem"])
            if key in seen:
                continue
            seen.add(key)
            accepted.append(normalized)
            added += 1
            if len(accepted) >= target:
                break
        log(f"  [{course['id']}] {qtype} +{added} ({len(accepted)}/{target})")
    return accepted


def generate_course(course):
    log(f"\n[{course['id']}] {course['course']}")
    seen = existing_stems(course["id"])
    result = []
    for qtype in QUOTAS:
        result.extend(generate_type(course, qtype, QUOTAS[qtype], seen))
    counts = Counter(item["type"] for item in result)
    log(f"[{course['id']}] done {dict(counts)} total={len(result)}")
    return result


def sql_escape(text):
    return text.replace("\\", "\\\\").replace("'", "''")


def sql_value(value):
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return "1" if value else "0"
    if isinstance(value, (list, dict)):
        return "'" + sql_escape(json.dumps(value, ensure_ascii=False)) + "'"
    if isinstance(value, int):
        return str(value)
    return "'" + sql_escape(str(value)) + "'"


def json_value(value):
    if value is None:
        return "NULL"
    return "'" + sql_escape(json.dumps(value, ensure_ascii=False)) + "'"


def build_sql(courses, generated):
    lines = [
        "-- 由 scripts/seed/generate_course_questions.py 生成",
        "-- 目标：每门在线课程至少 20 道题（判断 4 / 单选 8 / 多选 4 / 简答 4），可重复执行。",
        "SET NAMES utf8mb4;",
        "START TRANSACTION;",
        "",
    ]
    for course in courses:
        items = generated.get(course["id"], [])
        if not items:
            continue
        lines.append(f"-- course {course['id']}: {course['course']} ({len(items)} questions)")
        for item in items:
            stem = sql_escape(item["stem"])
            lines.append(
                "INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status)\n"
                f"SELECT {course['id']}, {sql_value(item['type'])}, {sql_value(item['stem'])}, "
                f"{json_value(item['options'])}, {json_value(item['answer'])}, {sql_value(item['explanation'])}, "
                f"{sql_value(item['difficulty'])}, {json_value(item['score_points'])}, 'online'\n"
                f"WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id={course['id']} AND stem='{stem}');"
            )
        lines.append("")
    lines.append("COMMIT;")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--course-ids", help="逗号分隔的课程 ID；不填则全部在线课程")
    parser.add_argument("--apply", action="store_true", help="生成后直接导入数据库")
    parser.add_argument("--workers", type=int, default=3)
    parser.add_argument("--output", default=str(OUTPUT))
    args = parser.parse_args()
    load_env()
    ids = [x.strip() for x in args.course_ids.split(",")] if args.course_ids else None
    courses = load_courses(ids)
    if not courses:
        raise SystemExit("没有匹配的在线课程")

    generated = {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=max(1, args.workers)) as executor:
        futures = {executor.submit(generate_course, course): course for course in courses}
        for future in concurrent.futures.as_completed(futures):
            course = futures[future]
            try:
                generated[course["id"]] = future.result()
            except Exception as ex:
                log(f"[{course['id']}] FAILED: {type(ex).__name__}: {str(ex)[:200]}")
                generated[course["id"]] = []

    sql = build_sql(courses, generated)
    output = Path(args.output)
    output.write_text(sql, encoding="utf-8")
    total = sum(len(v) for v in generated.values())
    short = [(cid, len(items)) for cid, items in generated.items() if len(items) < TOTAL]
    log(f"\n已生成 {total} 道题，SQL: {output}")
    if short:
        log(f"未满 20 题的课程：{short}")
    if args.apply:
        with output.open("rb") as stdin:
            result = subprocess.run(
                ["docker", "exec", "-i", "yunshu-mysql", "mysql",
                 "--default-character-set=utf8mb4", f"-u{USER}", f"-p{PASSWORD}", DB],
                stdin=stdin, capture_output=True, text=True, encoding="utf-8")
        if result.returncode != 0:
            print(result.stderr, file=sys.stderr)
            raise SystemExit(result.returncode)
        log("已导入数据库")


if __name__ == "__main__":
    main()