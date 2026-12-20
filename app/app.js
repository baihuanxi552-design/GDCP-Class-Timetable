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
function enlarge() {
  byId("zoom-title").textContent = byId("caption").textContent;
  byId("zoom-image").src = byId("screen").src;
  byId("zoom-image").alt = byId("screen").alt;
  zoom.showModal();
  zoom.scrollTop = 0;
}
byId("phone").addEventListener("click", enlarge);
byId("enlarge").addEventListener("click", enlarge);
byId("close").addEventListener("click", () => zoom.close());
zoom.addEventListener("click", event => {
  if (event.target !== zoom) return;
  const rect = zoom.getBoundingClientRect();
  if (event.clientX < rect.left || event.clientX > rect.right ||
      event.clientY < rect.top || event.clientY > rect.bottom) zoom.close();
});
