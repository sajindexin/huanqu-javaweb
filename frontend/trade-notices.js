/* =====================================================================
 * 工作三：物品置换与交易管理模块 —— 前端逻辑摘录
 * 摘自原项目 src/main/resources/static/app.js（单页应用 SPA）
 *
 * 本文件仅保留“置换申请 / 置换订单 / 交易评价 / 消息通知”相关的前端函数，
 * 供对照后端接口阅读。原 app.js 为全站单文件，下列函数依赖的公共基础设施
 * （api()、go()、refresh()、act()、ask()、btn()、status()、safe()、
 *  empty()、avatar()、icon()、states、user、tradeData、tab、page 等）
 * 属于全站公共部分，不在本模块重复列出。
 *
 * 对应后端接口（TradeController / AccountController）：
 *   GET  /api/trades            申请、订单、评价汇总
 *   POST /api/offers            发起置换申请
 *   POST /api/offers/{id}/{action}  处理申请 accept / reject / withdraw
 *   POST /api/deals/{id}/{action}   订单 confirm / cancel / review
 *   GET  /api/notices           站内信列表
 *   GET  /api/unread            未读消息数
 *   POST /api/read              全部标为已读
 * ===================================================================== */

/* 评分星级展示：n 星实心，其余空心 */
const stars = (n) => "★".repeat(n) + "☆".repeat(5 - n);

/* 收到的评价展示（个人中心 / 物品详情复用） */
function reviews(rows) {
  return rows.length
    ? `<h3>收到的评价</h3>${rows.map((r) => `<p><strong>${safe(r.nickname)}</strong> <span class="stars">${stars(r.stars)}</span>　${safe(r.content)}</p>`).join("")}`
    : "";
}

/* 发起置换申请：选择自己的一件可置换物品，填写留言 */
async function offer(id) {
  if (!logged()) return;
  const items = (await api("mine")).filter((i) => i.status === "LIVE");
  show(
    "申请置换",
    items.length
      ? `<form data-action="offers"><input type="hidden" name="wanted" value="${id}">
 <label>用我的哪件物品交换<select name="offered">${items.map((i) => `<option value="${i.id}">${safe(i.title)}</option>`).join("")}</select></label>
 ${area("置换留言（建议说明见面时间和地点）", "note", 240)}<button class="primary">发出申请</button></form>`
      : `<p>请先发布一件物品，审核通过后就能申请置换。</p>${btn("发布闲置", "edit()", "primary")}`,
  );
}

/* 置换中心：收到的申请 / 发出的申请 / 进行中订单 / 交易历史 */
async function trades() {
  tradeData = await api("trades");
  tab = tab || "in";
  const { offers, deals } = tradeData;
  const incoming = offers.filter((o) => o.receiver === user.id),
    outgoing = offers.filter((o) => o.sender === user.id);
  const active = deals.filter((o) => o.status === "ACTIVE");
  const list = {
    in: incoming,
    out: outgoing,
    active,
    history: deals.filter((o) => o.status !== "ACTIVE"),
  }[tab];
  main.innerHTML = `<h1>置换中心</h1>${tabs({ in: "收到的申请 " + incoming.filter((o) => o.status === "WAITING").length, out: "发出的申请", active: "进行中 " + active.length, history: "交易历史" }, tab)}
 ${list.map(tradeCard).join("") || empty()}`;
}

/* 申请 / 订单卡片：同意、拒绝、撤销、确认收到、取消交易、评价入口 */
function tradeCard(o) {
  const sender = user.id === o.sender,
    deal = !!o.offer_id;
  let controls = "";
  const op = (title, action, cls = "", target = tab) =>
    btn(
      title,
      `ask('${deal ? "deals" : "offers"}/${o.id}/${action}',{},'${action === "confirm" ? "已当面收到并检查了物品？" : "确定" + title + "？"}','trades','${target}')`,
      cls,
    );
  if (o.status === "WAITING")
    controls = sender
      ? op("撤销申请", "withdraw")
      : op("拒绝", "reject") + op("同意置换", "accept", "primary", "active");
  if (o.status === "WAITING")
    controls =
      btn("查看对方物品", `detail(${sender ? o.wanted : o.offered})`) +
      controls;
  if (o.status === "ACTIVE")
    controls =
      op("取消交易", "cancel", "danger", "history") +
      ((sender ? o.a_ok : o.b_ok)
        ? "等待对方确认"
        : op("确认收到", "confirm", "primary"));
  if (o.status === "DONE" && !o.reviews.some((r) => r.author === user.id))
    controls = btn("评价对方", `review(${o.id})`, "primary");
  function item(side, name, ok) {
    return `<div class="row side"><img src="${o[side + "_img"]}"><div><strong>${safe(o[side + "_title"])}</strong><p>${safe(name)}　${deal ? (ok ? "已确认" : "未确认") : ""}</p><small>${safe(o[side + "_place"])}</small></div></div>`;
  }
  return `<section class="panel"><div class="row between"><small>${deal ? "订单" : "申请"} #${o.id}　${String(o.created).replace("T", " ").slice(0, 16)}</small>${status(o.status)}</div>
 <div class="exchange">${item("give", o.sender_name, o.a_ok)}${icon("arrow-left-right")}${item("want", o.receiver_name, o.b_ok)}</div>
 <div class="row between wrapline"><div>留言　${safe(o.note)}</div><div class="row wrapline">${controls}</div></div>
 ${(o.reviews || []).map((r) => `<p>${r.author === user.id ? "我的" : "对方"}评价　<span class="stars">${stars(r.stars)}</span>　${safe(r.content)}</p>`).join("")}${o.finished ? `<small>结束时间　${String(o.finished).replace("T", " ").slice(0, 16)}</small>` : ""}</section>`;
}

/* 提交交易评价：1~5 星 + 文字内容 */
function review(id) {
  show(
    "评价对方",
    `<form data-action="deals/${id}/review"><label>评分<select name="stars">${[5, 4, 3, 2, 1].map((v) => `<option value="${v}">${stars(v)}</option>`).join("")}</select></label>${area("评价内容", "content", 240)}<button class="primary">提交评价</button></form>`,
  );
}

/* 消息通知：站内信列表 + 全部已读 */
async function notices() {
  const list = await api("notices");
  main.innerHTML = `<div class="row between"><h1>消息通知</h1>${btn("全部已读", "act('read')")}</div>
 ${list.map((n) => `<div class="panel"><small>${String(n.created).replace("T", " ").slice(0, 16)}</small>　${n.seen ? "" : status("OPEN").replace("待处理", "未读")}<p>${safe(n.body)}</p></div>`).join("") || empty()}`;
}

/* ---------------------------------------------------------------------
 * 以下为 app.js 全局事件 / 路由 / 轮询中与本模块相关的片段
 * ------------------------------------------------------------------- */

/* 路由分发：go() 中进入置换中心与通知页的分支（原 app.js 第 159-160 行）
 *   if (p === "trades") await trades();
 *   if (p === "notices") await notices();
 */

/* 表单提交事件：发起置换申请后的跳转（原 app.js 提交监听中的 offers 分支）
 *   if (url === "offers") {
 *     await act(url, d, "申请已发出", "trades", "out");
 *     return;
 *   }
 */

/* 未读消息数定时轮询（每 15 秒，更新铃铛上的未读角标） */
setInterval(async () => {
  if (!user || document.hidden || busy || modal.open) return;
  try {
    const n = (await api("unread")).count;
    if (n !== user?.unread && user) {
      user.unread = n;
      const el = $(".bell");
      if (el) {
        el.innerHTML = icon("bell") + (n ? `<b>${n}</b>` : "");
        icons();
      }
    }
  } catch (e) {
    if (!sessionStorage.token) return;
  }
}, 15000);
