const $ = (s) => document.querySelector(s),
  main = $("#main"),
  modal = $("#modal");
let user = null,
  cats = [],
  page = "home",
  filter = {},
  tab = "",
  adminData,
  tradeData,
  photos = [],
  busy = false;
const qualities = ["全新", "几乎全新", "九成新", "八成新", "有使用痕迹"];
const states = {
  LIVE: "可置换",
  PENDING: "待审核",
  REJECTED: "已退回",
  OFF: "已下架",
  LOCKED: "置换中",
  SWAPPED: "已换出",
  WAITING: "待回应",
  ACCEPTED: "已同意",
  REFUSED: "已拒绝",
  EXPIRED: "已失效",
  WITHDRAWN: "已撤销",
  ACTIVE: "待确认",
  CANCELLED: "已取消",
  DONE: "已完成",
  DISMISSED: "未采纳",
  UPHELD: "已采纳",
  OPEN: "待处理",
};
const safe = (x) =>
  String(x ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
const icon = (n) => `<i data-lucide="${n}"></i>`;
const icons = () => lucide.createIcons();
const btn = (title, act, cls = "", ic = "") =>
  `<button type="button" class="${cls}" ${!title || cls.includes("bell") ? 'aria-label="' + ({ heart: "收藏或取消收藏", bell: "消息通知", x: "关闭" }[ic] || "操作") + '"' : ""} onclick="${act}">${ic ? icon(ic) : ""}${title}</button>`;
const status = (s) => `<span class="tag ${s}">${states[s]}</span>`;
const empty = (t = "这里暂时没有记录") =>
  `<div class="empty">${icon("inbox")}${t}</div>`;
const avatar = (u) =>
  u.avatar
    ? `<img class="ava" src="${u.avatar}">`
    : `<span class="ava c${(u.owner_id || u.id) % 4}">${safe([...u.nickname][0])}</span>`;
const opts = (arr, v) =>
  arr
    .map((t) => `<option ${t === v ? "selected" : ""}>${safe(t)}</option>`)
    .join("");
let timer;
function toast(msg) {
  const e = $("#toast");
  e.textContent = msg;
  e.style.display = "block";
  clearTimeout(timer);
  timer = setTimeout(() => (e.style.display = "none"), 3000);
}
function show(title, body, wide = false) {
  modal.className = wide ? "wide" : "";
  modal.innerHTML = `<div class="row between"><h2>${title}</h2>${btn("", "modal.close()", "plain", "x")}</div>${body}`;
  if (!modal.open) modal.showModal();
  modal.scrollTop = 0;
  icons();
}
modal.addEventListener("click", (e) => {
  const r = modal.getBoundingClientRect();
  if (
    e.clientX < r.left ||
    e.clientX > r.right ||
    e.clientY < r.top ||
    e.clientY > r.bottom
  )
    if (e.target === modal) modal.close();
});
function alertUser(msg) {
  if (modal.open) {
    let el = modal.querySelector(".error");
    if (!el) {
      el = document.createElement("p");
      el.className = "error";
      modal.append(el);
    }
    el.textContent = msg;
    el.scrollIntoView({ block: "nearest" });
  } else toast(msg);
}
window.onunhandledrejection = (e) => alertUser(e.reason.message || "操作失败");
async function api(path, data) {
  const headers = {};
  if (sessionStorage.token)
    headers.Authorization = "Bearer " + sessionStorage.token;
  let body = data;
  if (data && !(data instanceof FormData)) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(data);
  }
  const r = await fetch("/api/" + path, {
    headers,
    body,
    method: data ? "POST" : "GET",
  });
  if (r.status === 401) {
    sessionStorage.removeItem("token");
    user = null;
    modal.close();
    await go("home");
    auth();
  }
  const text = await r.text(),
    result = text ? JSON.parse(text) : {};
  if (!r.ok) throw Error(result.message || "请求未成功，请刷新后重试");
  return result;
}
/* 任一后台角色：管理员 / 审核员 / 运营人员。 */
const staff = () => user && (user.admin || user.auditor || user.operator);
async function refresh() {
  user = sessionStorage.token ? await api("me") : null;
  cats = await api("categories");
  const links = { home: "置换广场", trades: "置换中心", mine: "我的闲置" };
  if (staff() && typeof admin === "function") links.admin = "管理后台";
  $("#header").innerHTML =
    `<div class="wrap top"><a class="logo" href="#home" onclick="event.preventDefault();filter={};go('home')"><img src="/mark.svg">换趣</a>
 <nav>${Object.entries(links)
   .map(([k, t]) => btn(t, `go('${k}')`, "nav " + (page === k ? "active" : "")))
   .join("")}</nav>
 <div class="actions">${user ? btn("发布闲置", "edit()", "primary", "plus") : ""}
 ${user ? btn(user.unread ? `<b>${user.unread}</b>` : "", "go('notices')", "plain bell", "bell") + btn(avatar(user) + `<span class="nickname">${safe(user.nickname)}</span>`, "go('profile')", "plain personal") : btn("登录 / 注册", "auth()", "login")}</div></div>`;
  icons();
}
function logged() {
  if (!user) auth();
  return !!user;
}
async function go(p = "home", t = "", keep = false) {
  if (!["home", "mine", "trades", "profile", "notices", "admin"].includes(p)) p = "home";
  if (p !== "home" && !sessionStorage.token) {
    auth();
    return;
  }
  modal.close();
  page = p;
  tab = t;
  if (p === "admin" && user && !staff()) {
    toast("仅后台人员可访问");
    return go("home");
  }
  if (!keep) {
    if (p === "home" && location.hash === "#home") filter = {};
    window.scrollTo(0, 0);
  }
  history.replaceState(null, "", "#" + p);
  await refresh();
  if (p === "home") await home();
  if (p === "mine") await mine();
  if (p === "profile") profile();
  if (p === "trades") await trades();
  if (p === "notices") await notices();
  if (p === "admin") { if (!staff() || typeof admin !== "function") return go("home"); await admin(); }
  icons();
}
window.onhashchange = () => go(location.hash.slice(1) || "home");
async function act(
  url,
  data = {},
  message = "操作成功",
  target = page,
  t = tab,
) {
  await api(url, data);
  await go(target, t, true);
  toast(message);
}
function ask(url, data, msg, target = page, t = tab) {
  if (confirm(msg)) return act(url, data, "操作成功", target, t);
}
function tabs(arr, sel) {
  return `<div class="tabs">${Object.entries(arr)
    .map(([k, v]) =>
      btn(v, `go('${page}','${k}',true)`, k === sel ? "selected" : ""),
    )
    .join("")}</div>`;
}
function auth(reg = false) {
  show(
    reg ? "注册换趣" : "欢迎回来",
    `<form data-action="${reg ? "register" : "login"}">
 ${reg ? input("昵称", "nickname", "", 24) : ""}
 ${input("账号", "username", "", 24, "text", "3 至 24 位字母、数字或下划线")}
 ${input("密码", "password", "", 64, "password", "至少 8 位")}
 <button class="primary">${reg ? "注册并登录" : "登录"}</button>
 ${btn(reg ? "已有账号，去登录" : "还没有账号？立即注册", `auth(${!reg})`, "plain green")}
 </form>`,
  );
}
function input(title, name, v = "", max = 48, type = "text", hint = "") {
  return `<label>${title}<input required name="${name}" type="${type}" value="${safe(v)}" maxlength="${max}" placeholder="${hint}"></label>`;
}
function area(title, name, max, v = "", required = true) {
  return `<label>${title}<textarea ${required ? "required" : ""} name="${name}" maxlength="${max}" rows="3">${safe(v)}</textarea></label>`;
}
function upload(single = false) {
  return `<label>${single ? "更换头像" : "物品图片（1 至 5 张，首张作为封面）"}
 <input type="file" accept="image/jpeg,image/png" ${single ? "" : "multiple"} onchange="sendFiles(this,${single})"></label>
 <small>JPG / PNG，每张不超过 5 MB。点击缩略图可移除。</small><div id="thumb" class="thumbs"></div>`;
}
function thumbs() {
  $("#thumb").innerHTML = photos
    .map(
      (p, i) =>
        `<img title="移除" src="${p}" onclick="photos.splice(${i},1);thumbs()">`,
    )
    .join("");
}
async function sendFiles(el, single) {
  const form = el.form;
  if (!single && photos.length + el.files.length > 5) {
    el.value = "";
    throw Error("最多 5 张图片");
  }
  form.querySelector("button").disabled = true;
  try {
    for (const file of el.files) {
      const body = new FormData();
      body.set("file", file);
      const r = await api("upload", body);
      if (!form.isConnected) return;
      if (single) photos = [];
      photos.push(r.url);
      thumbs();
    }
  } finally {
    el.value = "";
    form.querySelector("button").disabled = false;
  }
}
function profile() {
  main.innerHTML = `<h1>个人中心</h1><section class="panel"><div class="row">${avatar(user)}<h2>${safe(user.nickname)}</h2>@${safe(user.username)}</div>
 <p>${safe(user.bio) || "还没有填写个人简介"}</p>
 <div class="row wrapline">${btn("编辑资料", "profileEdit()", "primary") + btn("修改密码", "password()") + btn("退出登录", "logout()", "danger")}</div>
 ${reviews(user.reviews)}</section>`;
}
function profileEdit() {
  photos = user.avatar ? [user.avatar] : [];
  show(
    "编辑资料",
    `<form data-action="profile">${input("昵称", "nickname", user.nickname, 24)}${area("个人简介", "bio", 160, user.bio, false)}${upload(true)}<button class="primary">保存</button></form>`,
  );
  thumbs();
}
function password() {
  show(
    "修改密码",
    `<form data-action="password">${input("原密码", "old", "", 64, "password")}${input("新密码", "password", "", 64, "password", "至少 8 位")}<button class="primary">保存并重新登录</button></form>`,
  );
}
async function logout() {
  await api("logout", {});
  sessionStorage.removeItem("token");
  await go("home");
}
document.addEventListener("submit", async (e) => {
  e.preventDefault();
  if (busy) return;
  const f = e.target,
    url = f.dataset.action,
    d = Object.fromEntries(new FormData(f));
  busy = true;
  try {
    if (url === "login" || url === "register") {
      sessionStorage.token = (await api(url, d)).token;
      await go("home");
      toast("欢迎，" + user.nickname);
      return;
    }
    if (url === "password") {
      await api(url, d);
      sessionStorage.removeItem("token");
      await go("home");
      auth();
      return;
    }
    if (url === "publish") {
      d.images = photos;
      await act(url, d, "已提交审核", "mine", "mine");
      return;
    }
    if (url === "offers") {
      await act(url, d, "申请已发出", "trades", "out");
      return;
    }
    if (url === "profile") d.avatar = photos[0] || "";
    await act(url, d);
  } finally {
    busy = false;
  }
});
const start = location.hash.slice(1);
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
go(
  sessionStorage.token &&
    ["mine", "profile", "trades", "notices", "admin"].includes(start)
    ? start
    : "home",
);
