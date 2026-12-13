# 图书封面素材（全量 480 本）

给图书借阅管理系统准备的全量封面，用于演示「列表缩略图 / 详情大图 / 编辑页预览」三项渲染效果。

- **全部由本目录的 `make_covers.py` 程序生成**，纯色渐变 + 分类标签 + 书名 + 作者，无第三方图片、无版权问题
- 每张 600×800（3:4）、JPEG，21–43 KB，480 张合计约 **14.2 MB**
- 文件名 = `md5("<书id>:<原始书名>")` + `.jpg`（32 位小写 hex），符合程序要求的 `[a-f0-9]{32}\.(jpg|png)`
- 覆盖 `book` 表全部 480 行：463 本在架 + 17 本软删除（`deleted=1`）。软删除的书也有封面，恢复后不会缺图

## 一、怎么用（顺序不能反）

### 第 1 步：复制图片

把 `covers/` 下 480 个 `.jpg` 全部复制到运行时封面目录：

```
<runtime.root>/data/covers/
```

`runtime.root` 由 `图书借阅管理系统-源代码/config/application.properties` 决定。本机默认是：

```
Library_System/runtime/data/covers/
```

目录不存在就自己建一个。**不要**放在 `web/` 或 `WEB-INF/` 下，那边会随 WAR 打包，和上传逻辑冲突。

### 第 2 步：执行 SQL

```bash
mysql -h127.0.0.1 -P3308 -uroot -p library_db --default-character-set=utf8mb4 < covers-update.sql
```

`--default-character-set=utf8mb4` 不能省，否则中文书名在 Windows 命令行下会乱码，title 校验全部失配。

也可以用 Navicat / Workbench / IDEA Database 打开执行（文件内已有 `SET NAMES utf8mb4;`）。

执行完会输出三个数字：

```
updated_rows   = 480   ← 首次执行；重复执行是 0（值没变，MySQL 不计），正常
with_cover     = 480   ← 有封面的图书数，这个才是判据
title_mismatch = 0     ← id 与书名失配的行数；>0 说明你的库不是种子那套
```

`title_mismatch > 0` 时，对照 `covers-manifest.json` 找出对不上的 id 手工处理。

### 第 3 步：验证

启动 Tomcat，用管理员登录，图书列表应每行都出现 34×44 缩略图，点进详情是 110×150 大图。

**不需要重启 Tomcat**：图片和数据库都是每次请求实时读取的。

## 二、为什么顺序不能反

`book.cover_name` 只存文件名，程序拿它去目录里找同名文件：

```
book 表 id=1  cover_name='9331e784….jpg'
        ↓
GET /library/cover?name=9331e784….jpg
        ↓
读取 runtime/data/covers/9331e784….jpg → 200 image/jpeg
```

先改库后放图，页面会破图（数据库指向不存在的文件）。**图片文件名不能改**，改了就断链；确实要改，必须同步改库。

## 三、SQL 的安全设计

`covers-update.sql` 先把 480 组 `(id, title, cover_name)` 灌进临时表，再用 **id 和 title 同时匹配** 去更新：

```sql
UPDATE book b
  JOIN tmp_cover_seed t ON t.id = b.id AND t.title = b.title
   SET b.cover_name = t.cover_name;
```

所以即使你的库里 id 对应的书不是种子那套（自己加过书、重排过 id），**书对不上的行会被跳过，不会把封面贴到错误的书上**。代价是 `updated_rows` 可能小于 480，此时看 `title_mismatch` 找出失配的 id。

用临时表而不是 480 条 `CASE WHEN`，是为了让脚本短、易读、好 diff；`DROP TEMPORARY TABLE` 收尾，不在库里留下任何东西。前提是 `book` 表由 `数据库脚本/数据库数据初始化.sql` 建立（480 行固定种子）。

## 四、回滚

```sql
UPDATE book SET cover_name = NULL;
```

一条清空全部封面，页面回到「无封面」占位图标。图片文件留在磁盘上不影响（程序按 `cover_name` 取值，没有引用就不读）。

只回滚单本：

```sql
UPDATE book SET cover_name = NULL WHERE id = 1;
```

## 五、文件说明

| 文件 | 用途 |
|---|---|
| `covers/` | 480 张封面图，复制到 `runtime/data/covers/` |
| `covers-update.sql` | 落库脚本：临时表 + UPDATE JOIN + 三条校验查询 |
| `covers-manifest.json` | 480 本的 id / 书名 / 作者 / 分类 / 文件名 / 字节数对照表 |
| `make_covers_all.py` | 全量导出：从数据库读 480 本 → 补画缺图 → 重写 manifest 与 SQL |
| `make_covers.py` | 绘图库（配色、版式、字体）+ 最初 30 本的独立入口 |

### 重新生成

依赖 `Pillow` 和 Windows 自带字体（微软雅黑 `msyhbd.ttc`、等线 `Deng.ttf`、黑体 `simhei.ttf`）：

```bash
pip install Pillow
set LIB_DB_PWD=你的数据库密码
python make_covers_all.py            # 缺图补画，重写 covers-manifest.json 与 covers-update.sql
python make_covers_all.py --redraw   # 强制 480 张全部重画
```

数据库连接可用环境变量覆盖：`LIB_DB_HOST`（默认 127.0.0.1）、`LIB_DB_PORT`（3308）、`LIB_DB_USER`（root）、`LIB_DB_NAME`（library_db）；`mysql` 客户端不在 PATH 时用 `LIB_MYSQL` 指定完整路径。

**同名文件已存在时默认跳过绘制**，所以重跑不会改动任何字节，也不会污染 git 记录。文件名由 `md5("<id>:<书名>")` 决定，同一本书结果逐字节相同。

`make_covers.py` 单独运行只处理文件内 `BOOKS` 列表的 30 本，输出到环境变量 `COVERS_OUT` 或脚本旁的 `covers/`。它的 `CATS` 配色表和 `build()` 版式函数被 `make_covers_all.py` 复用——改配色或版式只需改 `make_covers.py` 一处。

## 六、版式与配色

- 21 个分类各一个主色（Java 暗红、数据库藏蓝、算法墨绿、文学绛紫…），横幅顶部 14px 深色书脊、左上角半透明分类标签、右上角细线装饰、底部同心圆弧
- 书名按宽度自动调号（34–62px），一行放不下折两行；超长书名截断到 26 字加省略号（只影响绘制，文件名仍用完整书名）
- 底部固定水印「馆藏 · 图书借阅管理系统」，与列表缩略图、详情大图同一 3:4 比例，不会变形

库里两本边界数据也有封面：`id=26`（书名就叫「书」）和 `id=27`（书名是 150 字测试串，绘制时按 26 字截断，文件名仍按 150 字原文计算）。这两本是种子脚本自带的，不是后期改坏的。
