# -*- coding: utf-8 -*-
r"""全量封面：从 library_db 读取图书，为每一本生成 600x800 JPEG 封面，
并导出 covers-manifest.json 与 covers-update.sql。

图片输出到本目录 covers/；文件名 = md5("<id>:<原始书名>") + .jpg，
符合 CoverStorage 的 ^[a-f0-9]{32}\.(jpg|png)$ 与单张 <=2MB 的限制。
同名文件已存在时跳过绘制，所以重跑不会改动任何字节。

数据库连接用环境变量覆盖（默认 127.0.0.1:3308 / root / library_db）：
  LIB_DB_HOST  LIB_DB_PORT  LIB_DB_USER  LIB_DB_PWD  LIB_DB_NAME
mysql 客户端路径可用 LIB_MYSQL 指定（默认从 PATH 找 mysql）。

用法：
  set LIB_DB_PWD=你的密码
  python make_covers_all.py            # 缺图补画 + 重写 manifest / SQL
  python make_covers_all.py --redraw   # 强制全部重画
"""
import hashlib
import json
import os
import re
import subprocess
import sys
from datetime import datetime

sys.stdout.reconfigure(encoding="utf-8")

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "covers")
MANIFEST = os.path.join(HERE, "covers-manifest.json")
SQL_PATH = os.path.join(HERE, "covers-update.sql")

HOST = os.environ.get("LIB_DB_HOST", "127.0.0.1")
PORT = os.environ.get("LIB_DB_PORT", "3308")
USER = os.environ.get("LIB_DB_USER", "root")
DB = os.environ.get("LIB_DB_NAME", "library_db")
MYSQL = os.environ.get("LIB_MYSQL", "mysql")

REDRAW = "--redraw" in sys.argv

sys.path.insert(0, HERE)
import make_covers as mc  # 复用绘图函数与分类配色

# 库里可能存在配色表之外的分类名（旧数据/新建分类），给个中性色兜底
for extra in ("旧版文献", "已撤销分类", "新建空分类"):
    mc.CATS.setdefault(extra, "#5F5B4E")


def query(sql):
    env = dict(os.environ)
    if os.environ.get("LIB_DB_PWD"):
        env["MYSQL_PWD"] = os.environ["LIB_DB_PWD"]
    cmd = [MYSQL, "-h" + HOST, "-P" + PORT, "-u" + USER,
           "--default-character-set=utf8mb4", "-N", "-B", DB, "-e", sql]
    p = subprocess.run(cmd, capture_output=True, env=env)
    if p.returncode != 0:
        sys.exit("查询失败：\n" + p.stderr.decode("utf-8", "replace").strip()
                 + "\n提示：确认 MySQL 已启动，并设置 LIB_DB_PWD 环境变量；"
                   "mysql 客户端不在 PATH 时用 LIB_MYSQL 指定完整路径。")
    return [ln.split("\t") for ln in p.stdout.decode("utf-8").splitlines() if ln.strip()]


def shorten(text, limit):
    text = re.sub(r"[\U00010000-\U0010FFFF]", "", text).strip()
    return text if len(text) <= limit else text[: limit - 1] + "…"


def cover_name(bid, title):
    return hashlib.md5("{}:{}".format(bid, title).encode("utf-8")).hexdigest() + ".jpg"


def sql_text(value):
    return str(value).replace("\\", "\\\\").replace("'", "''")


def main():
    # 含 deleted=1 的软删除图书：它们同样有 cover_name 和图片文件，
    # 一并导出可保证清单/图片/数据库三方 1:1，恢复删除后封面不会丢。
    rows = query(
        "SELECT b.id, b.title, b.author, c.name FROM book b "
        "JOIN book_category c ON c.id = b.category_id "
        "WHERE b.id > 0 ORDER BY b.id;"
    )
    if not rows:
        sys.exit("没有读到图书，检查数据库名与初始化脚本是否已执行。")
    print("读到 {} 本".format(len(rows)))

    os.makedirs(OUT, exist_ok=True)
    manifest, drawn = [], 0
    for n, (bid, title, author, cat) in enumerate(rows, 1):
        bid = int(bid)
        name = cover_name(bid, title)
        path = os.path.join(OUT, name)
        if not REDRAW and os.path.exists(path):
            item = {"id": bid, "title": title, "author": author,
                    "category": cat, "cover_name": name,
                    "bytes": os.path.getsize(path)}
        else:
            item = mc.build((bid, title, author, cat),
                            display=shorten(title, 26),
                            display_author=shorten(author, 12))
            drawn += 1
        if item["cover_name"] != name:
            sys.exit("第 {} 本文件名不一致：{} != {}".format(bid, item["cover_name"], name))
        manifest.append(item)
        if n % 100 == 0:
            print("  已处理 {}/{}".format(n, len(rows)))

    sizes = [m["bytes"] for m in manifest]
    print("共 {} 张，本次新画 {} 张，合计 {:.0f} KB，最大 {:.1f} KB".format(
        len(manifest), drawn, sum(sizes) / 1024, max(sizes) / 1024))

    with open(MANIFEST, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)

    stamp = datetime.now().strftime("%Y-%m-%d %H:%M")
    lines = [
        "-- 全量封面落库脚本（{} 本）".format(len(manifest)),
        "-- 由 make_covers_all.py 生成于 {}. 重跑脚本会重写本文件，勿手工编辑。".format(stamp),
        "--",
        "-- 用法：",
        "--   1) 先把 covers/ 下 {} 个 .jpg 全部复制到 <runtime.root>/data/covers/".format(len(manifest)),
        "--   2) mysql -h127.0.0.1 -P3308 -uroot -p library_db \\",
        "--        --default-character-set=utf8mb4 < covers-update.sql",
        "--",
        "-- 安全设计：UPDATE 的 JOIN 条件同时比对 id 与 title，",
        "-- 库里 id 与书名对不上的行会被跳过，不会把封面贴错书。",
        "-- 回滚：UPDATE book SET cover_name = NULL;",
        "",
        "SET NAMES utf8mb4;",
        "START TRANSACTION;",
        "",
        "DROP TEMPORARY TABLE IF EXISTS tmp_cover_seed;",
        "CREATE TEMPORARY TABLE tmp_cover_seed (",
        "  id         INT          NOT NULL PRIMARY KEY,",
        "  title      VARCHAR(200) NOT NULL,",
        "  cover_name VARCHAR(80)  NOT NULL",
        ") ENGINE=MEMORY DEFAULT CHARSET=utf8mb4;",
        "",
        "INSERT INTO tmp_cover_seed (id, title, cover_name) VALUES",
    ]
    values = ["({}, '{}', '{}')".format(m["id"], sql_text(m["title"]), m["cover_name"])
              for m in manifest]
    lines.append(",\n".join(values) + ";")
    lines += [
        "",
        "UPDATE book b",
        "  JOIN tmp_cover_seed t ON t.id = b.id AND t.title = b.title",
        "   SET b.cover_name = t.cover_name;",
        "",
        "SELECT ROW_COUNT() AS updated_rows;  -- 首次 {}；重复执行为 0（值未变，MySQL 不计）".format(len(manifest)),
        "SELECT COUNT(*) AS with_cover FROM book WHERE cover_name IS NOT NULL AND cover_name <> '';",
        "SELECT COUNT(*) AS title_mismatch FROM tmp_cover_seed t JOIN book b ON b.id = t.id "
        "WHERE t.title <> b.title;  -- >0 说明库里的书与种子不一致，对应行未被更新",
        "",
        "DROP TEMPORARY TABLE tmp_cover_seed;",
        "COMMIT;",
        "",
    ]
    with open(SQL_PATH, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
    print("清单已写入:", MANIFEST)
    print("SQL 已写入:", SQL_PATH)


if __name__ == "__main__":
    main()
