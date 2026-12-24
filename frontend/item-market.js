/* =====================================================================
 * 工作二：二手物品管理模块 —— 前端逻辑摘录
 * 摘自原项目 src/main/resources/static/app.js（单页应用 SPA）
 *
 * 本文件保留“置换广场 / 分类浏览 / 成色与地点筛选 / 物品详情 /
 * 多图发布与编辑送审 / 我的闲置与收藏 / 上下架与删除 / 举报”相关函数。
 * 原 app.js 为全站单文件，下列函数依赖的公共基础设施（$、main、modal、
 * api()、go()、refresh()、act()、ask()、btn()、status()、safe()、empty()、
 * avatar()、icon()、show()、toast()、logged()、tabs()、input()、area()、
 * upload()、thumbs()、sendFiles()、stars()、opts()、qualities、states、
 * photos、filter、page、tab、user 等）属于全站公共部分或其他模块，
 * 不在本模块重复声明；置换申请与评价相关函数见 trade-notices.js。
 *
 * 对应后端接口（MarketController / MarketService）：
 *   GET  /api/categories             分类列表
 *   GET  /api/items                  关键词、分类、成色、地点组合分页
 *   GET  /api/items/{id}             详情、多图和发布者评价
 *   GET  /api/mine                   个人发布，fav=true 时为收藏
 *   POST /api/publish                新增或修改物品，提交后重新送审
 *   POST /api/manage/{id}/{action}   上架 on / 下架 off / 删除 delete
 *   POST /api/favorite/{id}          切换收藏
 *   POST /api/report/{id}            举报违规物品
 * ===================================================================== */

/* 置换广场：关键词搜索、分类浏览、成色与地点筛选、排序和分页 */
async function home() {
  const result = await api("items?" + new URLSearchParams(filter));
  const labels = [
    "layout-grid",
    "headphones",
    "book-open",
    "bike",
    "shirt",
    "armchair",
    "guitar",
  ];
  if (!result.rows.length && filter.page > 1) {
    filter.page = 1;
    return home();
  }
  const cur = +filter.page || 1,
    n = result.pages;
  main.innerHTML = `<section class="hero">
 <div class="intro"><h1>让闲置，换点新鲜<span>。</span></h1>
 <p>和身边的同学交换好物，发现闲置的下一种可能</p>
 <form data-action="search" class="search">${icon("search")}<input name="q" placeholder="搜索物品名称、描述或换物心愿" value="${safe(filter.q)}"><button class="primary">搜索</button></form></div>
 <img src="/hero.svg" alt=""></section>
 <section class="categories">${[{ id: 0, name: "全部" }, ...cats].map((c) => btn(safe(c.name), `find({category:${c.id}})`, (+filter.category || 0) === c.id ? "selected" : "", labels[c.id] || "tag")).join("")}</section>
 <div class="row between results"><h2>${filter.q || filter.quality || filter.location || filter.category ? "筛选结果" : "新鲜闲置"}<small>共 ${result.total} 件</small></h2>
 <div class="row controls">
 ${Object.values(filter).some(Boolean) ? btn("重置", "filter={};find({})", "plain green") : ""}
 <select aria-label="排序" onchange="find({sort:this.value})"><option value="new">最新发布</option><option value="hot" ${filter.sort === "hot" ? "selected" : ""}>收藏最多</option></select>
 ${btn("筛选", "filters()", filter.quality || filter.location ? "selected" : "", "sliders-horizontal")}</div></div>
 ${cards(result.rows)}
 ${n > 1 ? `<div class="pages">${Array.from({ length: n }, (_, i) => btn(i + 1, `find({page:${i + 1}})`, cur === i + 1 ? "primary" : "")).join("")}</div>` : ""}`;
  icons();
}

/* 修改筛选条件后回到第一页重新查询 */
async function find(changes) {
  filter = { ...filter, page: 1, ...changes };
  modal.close();
  await home();
  if (changes.page) $(".categories").scrollIntoView();
}

/* 筛选弹窗：按成色和见面地点筛选 */
function filters() {
  show(
    "筛选物品",
    `<form data-action="filters"><label>成色<select name="quality"><option value="">不限成色</option>${opts(qualities, filter.quality)}</select></label>
 <label>见面地点<input name="location" value="${safe(filter.location)}" placeholder="例如 东区、图书馆"></label>
 <button class="primary">查看结果</button></form>`,
  );
}

/* 收藏按钮：已收藏显示实心并带 liked 样式 */
function heart(i) {
  return btn(
    "",
    `favorite(${i.id})`,
    "heart " + (i.liked ? "liked" : ""),
    "heart",
  );
}

/* 切换收藏，成功后刷新详情或当前列表 */
async function favorite(id) {
  if (!logged()) return;
  await api("favorite/" + id, {});
  if (modal.open) await detail(id);
  if (page === "home") await home();
  else if (page === "mine") await mine();
  icons();
}

/* 物品卡片：封面、成色标签、收藏按钮、换物心愿、发布者、地点；我的发布带管理按钮 */
function cards(list) {
  if (!list.length)
    return empty(
      page === "home" ? "没有匹配的物品，试试其他条件" : "还没有物品",
    );
  return `<section class="grid">${list
    .map(
      (i) => `<article>
 <div class="photo"><button class="cover" onclick="detail(${i.id})"><img src="${i.cover}" alt="${safe(i.title)}"></button>
 <span class="condition">${i.status === "LIVE" ? i.quality : states[i.status]}</span>${heart(i)}</div>
 <div class="desc"><button class="name" onclick="detail(${i.id})">${safe(i.title)}</button>
 <div class="wish">${icon("arrow-left-right")}想换 <strong>${safe(i.wish)}</strong></div>
 <div class="row between info"><span>${avatar(i)}${safe(i.nickname)}</span><span>${icon("map-pin")}${safe(i.location)}</span></div>
 ${page === "mine" && tab !== "fav" ? manage(i) : ""}</div></article>`,
    )
    .join("")}</section>`;
}

/* 我的发布管理：编辑、上架/下架、删除；展示审核退回原因 */
function manage(i) {
  if (["LOCKED", "SWAPPED"].includes(i.status)) return "";
  return `<div class="manage">${btn("编辑", `edit(${i.id})`)}
 ${["OFF", "LIVE"].includes(i.status) ? btn(i.status === "LIVE" ? "下架" : "上架", `ask('manage/${i.id}/${i.status === "LIVE" ? "off" : "on"}',{},'确定变更上架状态？下架会使待处理申请失效。')`) : ""}
 ${btn("删除", `ask('manage/${i.id}/delete',{},'删除物品并终止相关申请？')`, "danger")}</div>${i.reason ? `<p class="error">${safe(i.reason)}</p>` : ""}`;
}

/* 我的闲置：我的发布 / 我的收藏两个标签页 */
async function mine() {
  main.innerHTML = `<div class="row between"><h1>我的闲置</h1></div>${tabs({ mine: "我的发布", fav: "我的收藏" }, tab || "mine")}${cards(await api("mine?fav=" + (tab === "fav")))}`;
}

/* 物品详情：多图切换、成色、分类、换物心愿、发布者、收藏数、申请入口和评价 */
async function detail(id) {
  const i = await api("items/" + id);
  show(
    "物品详情",
    `<section class="detail"><div><img class="large" src="${i.cover}"><div class="thumbs">${i.images.map((url) => `<img onclick="$('.large').src=this.src" src="${url}">`).join("")}</div></div>
 <div>${status(i.status)}　${safe(i.category)}　${i.quality}
 <h2>${safe(i.title)}</h2><div class="wish">${icon("arrow-left-right")}想换 <strong>${safe(i.wish)}</strong></div>
 <p class="multiline">${safe(i.description)}</p>
 <p class="row">${icon("map-pin")}${safe(i.location)}</p>
 <p class="row">${avatar(i)}${safe(i.nickname)}　${i.likes} 人收藏</p>
 <div class="row">${i.owner_id === user?.id ? btn("管理我的闲置", "go('mine')", "primary") : i.status === "LIVE" ? btn("申请置换", `offer(${id})`, "primary", "arrow-left-right") + heart(i) + btn("举报", `report(${id})`, "plain", "flag") : ""}</div>
 ${reviews(i.reviews)}</div></section>`,
    true,
  );
}

/* 举报违规物品 */
function report(id) {
  if (logged())
    show(
      "举报物品",
      `<form data-action="report/${id}">${area("请描述违规情况", "reason", 240)}<button class="primary">提交举报</button></form>`,
    );
}

/* 发布 / 编辑物品：名称、分类、成色、描述、换物心愿、见面地点、1 至 5 张图片；编辑后重新送审 */
async function edit(id) {
  if (!logged()) return;
  const i = id ? await api("items/" + id) : {};
  photos = i.images || [];
  show(
    id ? "编辑物品" : "发布闲置",
    `<form data-action="publish">
 ${id ? `<input type="hidden" name="id" value="${id}">` : ""}
 ${input("物品名称", "title", i.title)}
 <div class="pair"><label>分类<select name="category_id" required>${cats.map((c) => `<option value="${c.id}" ${i.category_id === c.id ? "selected" : ""}>${safe(c.name)}</option>`).join("")}</select></label>
 <label>成色<select name="quality">${opts(qualities, i.quality)}</select></label></div>
 ${area("物品描述（请说明使用情况和瑕疵）", "description", 800, i.description)}
 ${input("想换什么", "wish", i.wish, 80)}${input("见面地点", "location", i.location, 36)}${upload()}
 ${id ? "<small>提交后重新审核，相关待处理申请将失效。</small>" : ""}
 <button class="primary">提交审核</button></form>`,
  );
  thumbs();
}
