const byId = id => document.getElementById(id);
const schools = [...document.querySelectorAll("[data-school]")];
const views = [...document.querySelectorAll("[data-view]")];
const labels = ["a-title", "a-info", "b-title", "b-info", "explainer"];
const week = labels.map(id => byId(id).textContent);
const content = {
  week,
  "week-dark": [...week.slice(0, 4), "切到深色模式，英语课仍是蓝色，思政实践课仍是绿色。浅色文字在夜里也看得清。"],
  ask: ["暂不同步", "先看本地课表", "立即同步", "保留自建课程", "从桌面打开应用，先由你决定要不要同步。从小部件查看课程时，直接进入课表。"],
  options: ["七种时长", "从仅这次到永久", "随时恢复", "在基础设置中开启", "隐藏提醒后，已开启的自动同步仍会在打开应用时检查，距离上次尝试至少 6 小时。"]
};

// The five original PNGs follow the simulator-proof manifest from Actions run 50731405073.
const iosViews = [...document.querySelectorAll("[data-ios]")];
const iosDescriptions = {
  welcome: "选择校区后，可以从教务系统导入课表、恢复 JSON 备份，或手动添加第一门课。",
  day: byId("ios-description").textContent,
  week: "第 17 周的周一，Studio 排在第 1–2 节。日课表和周课表里，同一门课用同一种颜色。",
  "select-week": "切到第 16 周，日期随之变为 12 月 14 日至 20 日。点“回到今天”即可返回当前周。",
  "edited-course": "自建课已改名为 Studio2。课程详情里可以核对时间和周次，也可以继续编辑或删除。"
};

function selectIOS(target) {
  const view = target.dataset.ios;
  const caption = "广交 iOS 版 · " + target.textContent.trim();
  byId("ios-screen").src = target.href;
  byId("ios-screen").alt = caption + "，" + iosDescriptions[view];
  byId("ios-description").textContent = iosDescriptions[view];
  byId("ios-caption").textContent = caption;
  byId("ios-phone").setAttribute("aria-label", "放大查看" + caption);
}

function select(group, target) {
  group.forEach(button => button.setAttribute("aria-pressed", String(button === target)));
  const school = schools.find(button => button.matches("[aria-pressed=true]")).dataset.school;
  const active = views.find(button => button.matches("[aria-pressed=true]"));
  const view = active.dataset.view;
  const gdcp = school === "gdcp";
  const caption = (gdcp ? "广交版" : "广大版") + " · " + active.textContent;
  byId("school-name").textContent = gdcp ? "广东交通职业技术学院" : "广州大学";
  byId("gdcp-access").hidden = !gdcp;
  byId("gzhu-access").hidden = gdcp;
  byId("example").dataset.mode = view;
  labels.forEach((id, i) => byId(id).textContent = content[view][i]);
  byId("screen").src = "assets/" + school + "-" + view + ".png";
  byId("screen").alt = caption + "示例，" + content[view][4];
  byId("caption").textContent = caption;
  byId("phone").setAttribute("aria-label", "放大查看" + caption);
}

for (const group of [schools, views]) {
  group.forEach((button, index) => {
    button.addEventListener("click", () => select(group, button));
    button.addEventListener("keydown", event => {
      if (!["ArrowLeft", "ArrowRight"].includes(event.key)) return;
      event.preventDefault();
      const offset = event.key === "ArrowLeft" ? -1 : 1;
      const next = group[(index + offset + group.length) % group.length];
      next.focus();
      select(group, next);
    });
  });
}
byId("back-to-download").addEventListener("click", () => select(schools, schools[0]));

const zoom = byId("zoom");
function bindZoom(prefix) {
  const screen = byId(prefix + "screen");
  function enlarge() {
    const image = byId("zoom-image");
    byId("zoom-title").textContent = byId(prefix + "caption").textContent;
    image.width = Number(screen.getAttribute("width"));
    image.height = Number(screen.getAttribute("height"));
    image.src = screen.src;
    image.alt = screen.alt;
    zoom.showModal();
    zoom.scrollTop = 0;
  }
  byId(prefix + "phone").addEventListener("click", enlarge);
  byId(prefix + "enlarge").addEventListener("click", enlarge);
  return enlarge;
}
bindZoom("");
const enlargeIOS = bindZoom("ios-");
// The gallery links still open the original PNG without JavaScript or dialog support.
iosViews.forEach((link, index) => {
  link.addEventListener("click", event => {
    if (event.button || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey ||
        typeof zoom.showModal !== "function") return;
    event.preventDefault();
    selectIOS(link);
    enlargeIOS();
  });
  link.addEventListener("keydown", event => {
    if (!["ArrowLeft", "ArrowRight"].includes(event.key)) return;
    event.preventDefault();
    const offset = event.key === "ArrowLeft" ? -1 : 1;
    const next = iosViews[(index + offset + iosViews.length) % iosViews.length];
    next.focus();
    selectIOS(next);
  });
});
byId("close").addEventListener("click", () => zoom.close());
zoom.addEventListener("click", event => {
  if (event.target !== zoom) return;
  const rect = zoom.getBoundingClientRect();
  if (event.clientX < rect.left || event.clientX > rect.right ||
      event.clientY < rect.top || event.clientY > rect.bottom) zoom.close();
});
