#!/usr/bin/env python3
"""为面试题库按方向 / 岗位 / 难度 / 轮次补齐题目并写入 seed SQL。

目标：每个方向下默认岗位，basic/advanced × 初试/复试，各 10 题。
用法：
  python scripts/seed/generate_interview_questions.py --apply

环境变量（可写入 backend/.env.local）：
  AI_BASE_URL / AI_API_KEY / AI_MODEL
"""
import argparse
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
OUTPUT = ROOT / "scripts" / "sql" / "seed-interview-questions-extra.sql"
USER = "yunshu_app"
PASSWORD = "yunshu_dev_app_2026"
DB = "yunshu_zhixue"
TARGET = 10
DIFFICULTIES = ["basic", "advanced"]
ROUNDS = ["初试", "复试"]
DIFFICULTY_LABELS = {"basic": "基础", "advanced": "进阶"}
MAX_TOKENS = 8000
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


def load_directions():
    out = mysql("SELECT id, name FROM learning_direction WHERE status='online' ORDER BY id;")
    return [{"id": int(line.split("\t")[0]), "name": line.split("\t")[1]}
            for line in out.strip().splitlines() if line.strip()]


def load_positions():
    out = mysql("""
        SELECT direction_id, position, COUNT(*) AS c
        FROM interview_question
        WHERE status='online'
        GROUP BY direction_id, position
        ORDER BY direction_id, c DESC;
    """)
    positions = {}
    for line in out.strip().splitlines():
        if not line.strip():
            continue
        direction_id, position, count = line.split("\t")[:3]
        positions.setdefault(int(direction_id), position)
    return positions


def existing_counts(direction_id, position):
    out = mysql(f"""
        SELECT difficulty, round, COUNT(*)
        FROM interview_question
        WHERE status='online' AND direction_id={direction_id}
          AND position='{sql_escape(position)}'
        GROUP BY difficulty, round;
    """)
    counts = Counter()
    for line in out.strip().splitlines():
        if not line.strip():
            continue
        difficulty, round_name, count = line.split("\t")[:3]
        counts[(difficulty, round_name)] = int(count)
    return counts


def existing_texts(direction_id):
    out = mysql(f"SELECT question_text FROM interview_question WHERE direction_id={direction_id};")
    return {normalize(line) for line in out.splitlines() if line.strip()}


def normalize(text):
    return re.sub(r"\s+", "", text or "").lower()


def prompt(direction, position, difficulty, round_name, count):
    return f"""
你是「云枢智学」的资深技术面试官。请为以下面试配置出题：
方向：{direction}
岗位：{position}
难度：{DIFFICULTY_LABELS.get(difficulty, difficulty)}
轮次：{round_name}

请生成 {count} 道面试题。要求：
1. 题目必须贴合该方向、岗位、难度和轮次；初试偏基础与项目经历，复试偏深度与系统设计。
2. 每题给出题目、参考答案和追问方向。
3. 参考答案 150-400 字，覆盖关键知识点或项目回答框架；追问方向是一句具体的追问。
4. 题目彼此不重复，避免空泛。
5. 只输出 JSON 对象：{{"questions":[{{"question_text":"...","reference_answer":"...","follow_up_hint":"..."}}]}}
   不要 Markdown 代码块，不要解释。所有文字使用中文（技术名词可保留英文）。
""".strip()


def call_model(direction, position, difficulty, round_name, count):
    base = os.environ.get("AI_BASE_URL", "").rstrip("/")
    key = os.environ.get("AI_API_KEY", "")
    model = os.environ.get("AI_MODEL", "")
    if not (base and key and model):
        raise RuntimeError("缺少 AI_BASE_URL / AI_API_KEY / AI_MODEL")
    body = {
        "model": model,
        "messages": [
            {"role": "system", "content": "你是严谨的技术面试官，只输出合法 JSON。"},
            {"role": "user", "content": prompt(direction, position, difficulty, round_name, count)},
        ],
        "max_tokens": MAX_TOKENS,
        "temperature": 0.5,
        "response_format": {"type": "json_object"},
    }
    request = urllib.request.Request(
        base + "/chat/completions",
        data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
        headers={"Authorization": "Bearer " + key, "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=120) as response:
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


def validate_item(item):
    question = (item.get("question_text") or "").strip()
    reference = (item.get("reference_answer") or "").strip()
    hint = (item.get("follow_up_hint") or "").strip()
    if not question or not reference:
        return None
    if len(question) > 2000 or len(reference) > 5000 or len(hint) > 1000:
        return None
    return {"question_text": question, "reference_answer": reference, "follow_up_hint": hint}


def generate_bucket(direction, position, difficulty, round_name, need, seen):
    accepted = []
    for attempt in range(1, 5):
        remaining = need - len(accepted)
        if remaining <= 0:
            break
        try:
            items = call_model(direction["name"], position, difficulty, round_name, remaining)
        except Exception as ex:
            log(f"  [{direction['id']}/{difficulty}/{round_name}] attempt {attempt} error: "
                f"{type(ex).__name__}: {str(ex)[:120]}")
            time.sleep(2)
            continue
        added = 0
        for item in items:
            normalized = validate_item(item)
            if not normalized:
                continue
            key = normalize(normalized["question_text"])
            if key in seen:
                continue
            seen.add(key)
            accepted.append(normalized)
            added += 1
            if len(accepted) >= need:
                break
        log(f"  [{direction['id']}/{difficulty}/{round_name}] +{added} ({len(accepted)}/{need})")
    return accepted


def sql_escape(text):
    return text.replace("\\", "\\\\").replace("'", "''")


def sql_value(value):
    if value is None:
        return "NULL"
    return "'" + sql_escape(str(value)) + "'"


def build_sql(rows):
    lines = [
        "-- 由 scripts/seed/generate_interview_questions.py 生成",
        "-- 目标：每方向默认岗位 basic/advanced × 初试/复试 各 10 题，可重复执行。",
        "SET NAMES utf8mb4;",
        "START TRANSACTION;",
        "",
    ]
    for row in rows:
        question = sql_escape(row["question_text"])
        lines.append(
            "INSERT INTO interview_question "
            "(direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status)\n"
            f"SELECT {row['direction_id']}, {sql_value(row['position'])}, {sql_value(row['difficulty'])}, "
            f"{sql_value(row['round'])}, {sql_value(row['question_text'])}, "
            f"{sql_value(row['reference_answer'])}, {sql_value(row['follow_up_hint'])}, 'online'\n"
            f"WHERE NOT EXISTS (SELECT 1 FROM interview_question WHERE direction_id={row['direction_id']} "
            f"AND question_text='{question}');"
        )
    lines.append("COMMIT;")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--workers", type=int, default=3)
    parser.add_argument("--output", default=str(OUTPUT))
    args = parser.parse_args()
    load_env()
    directions = load_directions()
    positions = load_positions()
    jobs = []
    for direction in directions:
        position = positions.get(direction["id"])
        if not position:
            log(f"方向 {direction['id']} 没有已上架面试题，跳过")
            continue
        counts = existing_counts(direction["id"], position)
        for difficulty in DIFFICULTIES:
            for round_name in ROUNDS:
                need = max(0, TARGET - counts.get((difficulty, round_name), 0))
                jobs.append((direction, position, difficulty, round_name, need))

    seen_by_direction = {d["id"]: existing_texts(d["id"]) for d in directions}
    rows = []
    for direction, position, difficulty, round_name, need in jobs:
        if need <= 0:
            continue
        items = generate_bucket(direction, position, difficulty, round_name,
                                need, seen_by_direction[direction["id"]])
        for item in items:
            rows.append({
                "direction_id": direction["id"],
                "position": position,
                "difficulty": difficulty,
                "round": round_name,
                **item,
            })
    sql = build_sql(rows)
    output = Path(args.output)
    output.write_text(sql, encoding="utf-8")
    log(f"\n已生成 {len(rows)} 道面试题，SQL: {output}")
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