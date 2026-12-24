function reason(url, action, title) {
  show(
    title,
    `<form data-action="admin/${url}"><input type="hidden" name="action" value="${action}">${area("处理说明", "reason", 160)}<button class="primary">确认提交</button></form>`,
  );
}
function category(id = 0) {
  show(
    id ? "编辑分类" : "新增分类",
    `<form data-action="admin/categories/${id}"><input type="hidden" name="action" value="${id ? "edit" : "add"}">${input("分类名称", "name", cats.find((c) => c.id === id)?.name, 14)}<button class="primary">保存</button></form>`,
  );
}
async function admin() {
  const { users, items, reports, done, active, offers } = (adminData =
    await api("admin/dashboard"));
  cats = adminData.categories;
  const pending = items.filter((i) => i.status === "PENDING");
  const visible = {
    items: user?.auditor,
    users: user?.admin,
    reports: user?.auditor,
    categories: user?.operator,
    stats: user?.operator,
  };
  const names = {
    items: "物品审核 " + pending.length,
    users: "用户管理",
    reports: "举报处理 " + reports.filter((r) => r.status === "OPEN").length,
    categories: "分类管理",
    stats: "数据统计",
  };
  const first = Object.keys(names).find((k) => visible[k]);
  tab = visible[tab] ? tab : first;
  const metrics = {
    注册用户: users.length,
    上架物品: items.filter((i) => i.status === "LIVE").length,
    置换申请: offers,
    进行中订单: active,
    已完成交易: done,
  };
  const line = (label, controls) =>
    `<div class="line row between"><div>${label}</div><div class="row wrapline">${controls}</div></div>`;
  const action = (title, type, id, key, cls = "") =>
    btn(
      title,
      `ask('admin/${type}/${id}',{action:'${key}'},'确认${title}？')`,
      cls,
    );
  let rows = "";
  if (tab === "stats") {
    const count = items.filter((i) => i.status === "LIVE").length;
    rows =
      "<h2>在架物品分类分布</h2>" +
      cats
        .map((c) => {
          const num = items.filter(
            (i) => i.category_id === c.id && i.status === "LIVE",
          ).length;
          return `<div class="chart"><span>${safe(c.name)}</span><progress value="${num}" max="${count || 1}"></progress><strong>${num} 件</strong></div>`;
        })
        .join("") +
      `<p>已完成交易 ${done} 笔，置换物品共 ${done * 2} 件。另有 ${pending.length} 件物品等待审核。</p>`;
  }
  if (tab === "users")
    rows = users
      .map((u) =>
        line(
          `${safe(u.nickname)}　@${safe(u.username)}　${u.enabled ? "正常" : "已禁用"}`,
          u.admin
            ? "管理员"
            : action(
                u.enabled ? "禁用" : "启用",
                "users",
                u.id,
                u.enabled ? "disable" : "enable",
              ),
        ),
      )
      .join("");
  if (tab === "categories")
    rows =
      btn("新增分类", "category()", "primary") +
      cats
        .map((c) =>
          line(
            safe(c.name),
            btn("编辑", `category(${c.id})`) +
              action("删除", "categories", c.id, "delete", "danger"),
          ),
        )
        .join("");
  if (tab === "reports")
    rows = reports
      .map((r) =>
        line(
          `${status(r.status)} ${safe(r.title)}<p>${safe(r.nickname)} 举报　${safe(r.reason)}</p>${safe(r.reply)}`,
          btn("查看", `auditDetail(${r.item_id})`) +
            (r.status === "OPEN"
              ? btn("驳回", `reason('reports/${r.id}','dismiss','驳回举报')`) +
                btn(
                  "采纳并下架",
                  `reason('reports/${r.id}','remove','采纳举报')`,
                  "danger",
                )
              : ""),
        ),
      )
      .join("");
  if (tab === "items")
    rows = items
      .map((i) =>
        line(
          `<div class="row"><img src="${i.cover}">${status(i.status)} <span>${safe(i.title)}　<small>${safe(i.nickname)}</small></span></div>`,
          btn("查看", `auditDetail(${i.id})`) +
            (i.status === "PENDING"
              ? action("通过", "items", i.id, "approve", "primary")
              : "") +
            (["LIVE", "PENDING"].includes(i.status)
              ? btn(
                  i.status === "LIVE" ? "下架" : "退回",
                  `reason('items/${i.id}','reject','下架或退回物品')`,
                  "danger",
                )
              : ""),
        ),
      )
      .join("");
  main.innerHTML = `<div class="row between"><h1>管理后台</h1><a class="green" href="/doc.html" target="_blank" rel="noopener">接口文档 ↗</a></div><div class="metrics">${Object.entries(
    metrics,
  )
    .map(([k, v]) => `<div>${k}<strong>${v}</strong></div>`)
    .join("")}</div>
 ${tabs(Object.fromEntries(Object.entries(names).filter(([k]) => visible[k])), tab)}<section class="panel">${rows || empty()}</section>`;
}

function auditDetail(id) {
  const item = adminData.items.find(i => i.id === id);
  if (!item) return toast("该物品已删除");
  show("审核详情", `<h2>${safe(item.title)}</h2>
    <img style="max-width:100%;max-height:240px" src="${safe(item.cover)}" alt="物品封面">
    <p>${safe(item.nickname)} · ${safe(item.category)} · ${safe(item.quality)}</p>
    <p>${safe(item.description)}</p><p>交换心愿　${safe(item.wish)}</p>
    <p>见面地点　${safe(item.location)}</p>`);
}
