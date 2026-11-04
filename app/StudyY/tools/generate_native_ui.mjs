import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const projectRoot = fileURLToPath(new URL("..", import.meta.url));
const geometryRoot = path.join(projectRoot, "design", "geometry");
const inventoryPath = path.join(projectRoot, "design", "figma-inventory.json");
const layoutRoot = path.join(projectRoot, "app", "src", "main", "res", "layout");
const drawableRoot = path.join(projectRoot, "app", "src", "main", "res", "drawable");
const assetRoot = path.join(projectRoot, "app", "src", "main", "res", "drawable-nodpi");
const registryPath = path.join(projectRoot, "app", "src", "main", "assets", "screen_registry.json");
const registryOnly = process.argv.includes("--registry-only");

const inventory = JSON.parse(fs.readFileSync(inventoryPath, "utf8"));
const screenNames = new Map(inventory.screens.map(screen => [screen.id, screen.name]));
const geometryFiles = fs.readdirSync(geometryRoot).filter(file => file.endsWith(".json"));
const visibleIds = new Set(inventory.screens.map(screen => screen.id));
const extraGeometryId = "422:2201";
const knownIds = new Set([...visibleIds, extraGeometryId]);
const overlayIds = new Set(["422:300", extraGeometryId]);
const sheetIds = new Set(["422:4205", "422:4357", "422:4516", "422:4669", "422:4821", "422:5383"]);
const assetsPath = path.join(projectRoot, "design", "assets-map.json");
const assets = fs.existsSync(assetsPath) ? JSON.parse(fs.readFileSync(assetsPath, "utf8")) : { screens: {} };
let screenAssets = {};

fs.mkdirSync(layoutRoot, { recursive: true });
fs.mkdirSync(drawableRoot, { recursive: true });
fs.mkdirSync(assetRoot, { recursive: true });

function xmlEscape(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&apos;");
}

function androidText(value) {
  return xmlEscape(String(value ?? "").replaceAll("\\", "\\\\").replaceAll("\n", "\\n").replaceAll("\r", "").replaceAll("'", "\\'").replaceAll('"', '\\"'));
}

function resourceSuffix(value) {
  return String(value).replaceAll(/[^A-Za-z0-9_]/g, "_").toLowerCase();
}

function nodeId(node) {
  return `node_${resourceSuffix(node.id)}`;
}

function drawableId(node) {
  return `bg_${resourceSuffix(node.id)}`;
}

function color(value) {
  if (!value || value === "#00ffffff" || value === "#00000000") {
    return null;
  }
  if (/^#[0-9a-f]{8}$/i.test(value) && value.slice(1, 3).toLowerCase() === "00") {
    return null;
  }
  return value;
}

function dp(value) {
  const rounded = Math.round(Number(value || 0) * 100) / 100;
  return `${rounded}dp`;
}

function textSize(value) {
  const rounded = Math.round(Number(value || 14) * 100) / 100;
  return `${rounded}sp`;
}

function isText(node) {
  return node.t === "TEXT" && typeof node.text === "string";
}

function isInput(node) {
  if (!["FRAME", "RECTANGLE", "INSTANCE"].includes(node.t)) {
    return false;
  }
  return /^(input|search|composer|answer input$|question input|field)(?!s)/i.test(node.n || "") && node.w >= 30 && node.h >= 25 && !/bắt đầu|kết thúc|số thành viên|input \/ mật khẩu$/i.test(node.n || "") || node.n === "Input / Mật khẩu" && node.w >= 30 && !node.ch?.some(child => /checkbox/i.test(child.n));
}

function isSwitch(node) {
  return /switch|toggle/i.test(node.n || "") && node.w >= 30 && node.h >= 20;
}

function isCheckBox(node) {
  return /checkbox|correct answer|component \/ checkbox|tick/i.test(node.n || "") && node.w <= 30 && node.h <= 30;
}

function hasRoute(node) {
  return Array.isArray(node.routes) && node.routes.length > 0;
}

function firstText(node) {
  const queue = [...(node.ch || [])];
  while (queue.length) {
    const candidate = queue.shift();
    if (isText(candidate) && candidate.text.trim()) {
      return candidate.text.trim();
    }
    if (candidate.ch) {
      queue.push(...candidate.ch);
    }
  }
  return "";
}

function descendants(node, result = []) {
  result.push(node);
  for (const child of node.ch || []) {
    descendants(child, result);
  }
  return result;
}

function addDrawable(node) {
  if (Number(node.o) === 0) {
    return;
  }
  const fill = color(node.c);
  const stroke = color(node.s);
  if (!fill && !stroke) {
    return;
  }
  const name = drawableId(node);
  const file = path.join(drawableRoot, `${name}.xml`);
  if (fs.existsSync(file)) {
    return;
  }
  const radius = Math.max(0, Number(node.r || 0));
  const shape = node.t === "ELLIPSE" ? "oval" : "rectangle";
  const lines = [`<?xml version="1.0" encoding="utf-8"?>`, `<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="${shape}">`];
  if (fill) {
    lines.push(`    <solid android:color="${fill}" />`);
  }
  if (stroke) {
    lines.push(`    <stroke android:width="${dp(Math.max(1, Number(node.sw || 1)))}" android:color="${stroke}" />`);
  }
  if (shape === "rectangle" && radius > 0) {
    lines.push(`    <corners android:radius="${dp(radius)}" />`);
  }
  lines.push(`</shape>`);
  fs.writeFileSync(file, `${lines.join("\n")}\n`);
}

function backgroundAttribute(node) {
  if (Number(node.o) === 0 || (!color(node.c) && !color(node.s))) {
    return "";
  }
  addDrawable(node);
  return ` android:background="@drawable/${drawableId(node)}"`;
}

function commonAttributes(node) {
  const id = nodeId(node);
  const width = Math.max(0, Number(node.w || 0));
  const height = Math.max(0, Number(node.h || 0));
  const attributes = [
    `android:id="@+id/${id}"`,
    `android:layout_width="${dp(width)}"`,
    `android:layout_height="${dp(height)}"`,
    `android:layout_marginStart="${dp(node.x)}"`,
    `android:layout_marginTop="${dp(node.y)}"`,
    `android:tag="${xmlEscape(node.id)}"`
  ];
  return attributes.join(" ");
}

function routeTarget(route) {
  const destination = route?.action?.destinationId || route?.actions?.[0]?.destinationId || "";
  return knownIds.has(destination) ? destination : "";
}

function routeAction(route) {
  const navigation = route?.action?.navigation || route?.actions?.[0]?.navigation || "";
  const type = route?.action?.type || route?.actions?.[0]?.type || "";
  if (routeTarget(route)) {
    return "navigate";
  }
  if (navigation === "CLOSE" || type === "CLOSE") {
    return "close";
  }
  if (type === "BACK") {
    return "back";
  }
  return "toggle";
}

function routeActionForNode(node, route) {
  if (routeTarget(route)) {
    return "navigate";
  }
  const label = `${node.n || ""} ${node.text || ""}`.toLowerCase();
  if (/\bback\b|quay lại|đóng|close|hủy|cancel/.test(label)) {
    return "back";
  }
  return routeAction(route);
}

function routeLabel(node) {
  const label = String(node.n || node.text || "Thao tác").replaceAll(/\s+/g, " ").trim();
  return label.length > 96 ? label.slice(0, 96) : label;
}

function moduleFor(id, name) {
  const match = String(name).match(/(?:SCREEN|STATE)[^0-9]*(\d+)/i);
  if (match) {
    return Number(match[1]);
  }
  if (id === "422:2715") {
    return 12;
  }
  if (id === extraGeometryId) {
    return 10;
  }
  return 12;
}

function backgroundFor(root) {
  return color(root.c) || "#fff6f8fd";
}

function textAttributes(node) {
  const gravity = node.a === "CENTER" ? "center" : node.a === "RIGHT" ? "end" : "start";
  const fontWeight = /bold|semi/i.test(node.font?.style || "") ? "700" : /medium/i.test(node.font?.style || "") ? "500" : "400";
  const explicitLineHeight = node.lh?.unit === "PIXELS" && Number.isFinite(Number(node.lh.value));
  const lineHeight = explicitLineHeight ? Number(node.lh.value) : 0;
  const attributes = [
    `android:text="${androidText(node.text)}"`,
    `android:textSize="${textSize(node.fs)}"`,
    `android:textColor="${color(node.c) || "#ff18233c"}"`,
    `android:gravity="${gravity}|center_vertical"`,
    `android:includeFontPadding="false"`,
    `android:letterSpacing="0"`,
    `android:fontFamily="@font/${node.font?.family === "Inter" ? "inter" : "roboto"}"`,
    `android:fontVariationSettings="&apos;wght&apos; ${fontWeight}"`,
    `android:textStyle="${fontWeight === "700" ? "bold" : "normal"}"`,
    `android:ellipsize="none"`,
    `android:singleLine="false"`,
    `android:breakStrategy="simple"`,
    `android:hyphenationFrequency="none"`
  ];
  if (explicitLineHeight) {
    attributes.push(`app:lineHeight="${dp(lineHeight)}"`);
  }
  return attributes.join(" ");
}

function inputAttributes(node) {
  const hint = node.inputText || firstText(node);
  const password = /password|mật khẩu/i.test(node.n || "");
  const multiline = /composer|description|mô tả|question input|answer input/i.test(node.n || "");
  const inputType = password ? "textPassword" : multiline ? "textMultiLine" : "text";
  return [
    `${/nhập|tìm|search|thêm|viết|soạn|nội dung/i.test(hint) || !hint ? "android:hint" : "android:text"}="${androidText(password && /•/.test(hint) ? "password" : hint)}"`,
    `android:textColor="#ff18233c"`,
    `android:textColorHint="#ff5f6b84"`,
    `android:textSize="14sp"`,
    `android:letterSpacing="0"`,
    `android:gravity="center_vertical${multiline ? "|start" : ""}"`,
    `android:paddingStart="15dp"`,
    `android:paddingEnd="15dp"`,
    `android:paddingTop="0dp"`,
    `android:paddingBottom="0dp"`,
    `android:includeFontPadding="false"`,
    `android:fontFamily="@font/roboto"`,
    `android:backgroundTint="@null"`,
    `android:inputType="${inputType}"`,
    `android:singleLine="${multiline ? "false" : "true"}"`,
    `android:saveEnabled="true"`,
    `android:importantForAutofill="no"`
  ].join(" ");
}

function widgetXml(node, rootId) {
  const attributes = commonAttributes(node);
  const background = backgroundAttribute(node);
  if (node.id === rootId) {
    return "";
  }
  const asset = screenAssets[node.id];
  if (asset) {
    return `    <ImageView ${attributes} android:src="@drawable/${asset.resource}" android:scaleType="fitXY" android:contentDescription="${xmlEscape(node.n)}" />`;
  }
  if (isText(node)) {
    return `    <com.google.android.material.textview.MaterialTextView ${attributes} ${textAttributes(node)} />`;
  }
  if (isInput(node)) {
    return `    <EditText ${attributes}${background} ${inputAttributes(node)} />`;
  }
  if (isSwitch(node)) {
    return `    <Switch ${attributes} android:showText="false" android:text="" android:contentDescription="${xmlEscape(node.n)}" />`;
  }
  if (isCheckBox(node)) {
    return `    <CheckBox ${attributes} android:buttonTint="@color/study_purple" android:text="" android:contentDescription="${xmlEscape(node.n)}" />`;
  }
  if (node.img) {
    return `    <ImageView ${attributes}${background} android:scaleType="centerInside" android:contentDescription="${xmlEscape(node.n)}" />`;
  }
  if (["FRAME", "RECTANGLE", "ELLIPSE", "INSTANCE"].includes(node.t) && (color(node.c) || color(node.s) || hasRoute(node))) {
    return `    <View ${attributes}${background} android:clickable="${hasRoute(node) ? "true" : "false"}" android:focusable="${hasRoute(node) ? "true" : "false"}" />`;
  }
  if (hasRoute(node)) {
    return `    <View ${attributes} android:background="#00000000" android:clickable="true" android:focusable="true" />`;
  }
  return "";
}

function layoutFor(root, screenId) {
  screenAssets = assets.screens[screenId] || {};
  const visibleNodes = descendants(root).filter(node => node.id !== root.id);
  const suppressed = new Set();
  for (const image of visibleNodes.filter(node => screenAssets[node.id])) {
    for (const child of descendants(image).slice(1)) {
      suppressed.add(child.id);
    }
  }
  for (const input of visibleNodes.filter(isInput)) {
    const candidates = visibleNodes.filter(node => isText(node) && node.x >= input.x && node.y >= input.y && node.x + node.w <= input.x + input.w + 2 && node.y + node.h <= input.y + input.h + 2);
    const mainText = candidates.find(node => node.text.length > 2) || candidates[0];
    if (mainText) {
      input.inputText = mainText.text;
      for (const candidate of candidates) {
        suppressed.add(candidate.id);
      }
    }
  }
  if (screenId === "422:300") {
    for (const label of visibleNodes.filter(node => ["422:336", "422:338"].includes(node.id))) {
      label.x = root.x + 24;
      label.w = root.w - 48;
      label.a = "CENTER";
    }
  }
  for (const label of visibleNodes.filter(node => ["422:3484", "422:3527"].includes(node.id))) {
    label.w = 220;
  }
  const scrollSections = visibleNodes.filter(node => node.n === "Scroll Content" && node.clip);
  const scrollChildren = new Set(scrollSections.flatMap(section => descendants(section).slice(1).map(node => node.id)));
  const contentHeight = Math.max(root.h, ...visibleNodes.filter(node => !scrollChildren.has(node.id))
    .map(node => Number(node.y || 0) - root.y + Number(node.h || 0)));
  const rootBackground = backgroundAttribute(root);
  const lines = [
    `<?xml version="1.0" encoding="utf-8"?>`,
    `<com.doan.studyy.ui.DesignLayout xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto"`,
    `    android:id="@+id/screen_root_${resourceSuffix(screenId)}"`,
    `    android:layout_width="match_parent"`,
    `    android:layout_height="wrap_content"`,
    `    android:background="${rootBackground ? `@drawable/${drawableId(root)}` : backgroundFor(root)}"`,
    `    android:clipChildren="true"`,
    `    android:clipToPadding="true"`,
    `    android:focusableInTouchMode="true"`,
    `    app:designWidth="${root.w}"`,
    `    app:designHeight="${contentHeight}">`
  ];
  for (const node of visibleNodes) {
    if (suppressed.has(node.id) || scrollChildren.has(node.id)) {
      continue;
    }
    if (scrollSections.includes(node)) {
      const children = descendants(node).slice(1);
      const scrollHeight = Math.max(node.h, ...children.map(child => child.y - node.y + child.h)) + 16;
      lines.push(`    <ScrollView ${commonAttributes({ ...node, x: node.x - root.x, y: node.y - root.y })}${backgroundAttribute(node)} android:fillViewport="true" android:scrollbars="none">`);
      lines.push(`        <com.doan.studyy.ui.DesignLayout android:layout_width="match_parent" android:layout_height="wrap_content" app:designWidth="${node.w}" app:designHeight="${scrollHeight}">`);
      for (const child of children) {
        if (!suppressed.has(child.id)) {
          const childXml = widgetXml({ ...child, x: child.x - node.x, y: child.y - node.y }, root.id);
          if (childXml) {
            lines.push(childXml);
          }
        }
      }
      lines.push(`        </com.doan.studyy.ui.DesignLayout>`, `    </ScrollView>`);
      continue;
    }
    const xml = widgetXml({ ...node, x: node.x - root.x, y: node.y - root.y }, root.id);
    if (xml) {
      lines.push(xml);
    }
  }
  lines.push(`</com.doan.studyy.ui.DesignLayout>`);
  return `${lines.join("\n")}\n`;
}

function registryEntry(root) {
  const id = root.id;
  const name = screenNames.get(id) || root.n || id;
  const nodes = descendants(root);
  const routeMap = new Map();
  for (const node of nodes) {
    for (const route of node.routes || []) {
      if (route.trigger?.type !== "ON_CLICK" && route.trigger?.type !== "AFTER_TIMEOUT") {
        continue;
      }
      const action = routeActionForNode(node, route);
      const target = routeTarget(route);
      const key = `${node.id}|${action}|${target}`;
      if (!routeMap.has(key)) {
        routeMap.set(key, { view: nodeId(node), target, action, label: routeLabel(node) });
      }
    }
  }
  const fallbackRoutes = {
    "422:2038": [
      ["422:142", "Mở menu ảnh trong nhóm", /menu|image|ảnh|more/i]
    ],
    "422:2507": [
      ["422:659", "Học ngoài app", /học ngoài|current study|study/i],
      ["422:2656", "Mở menu tài khoản", /avatar|profile|người dùng/i]
    ],
    "422:1251": [
      ["422:1459", "Tham gia phòng học", /explore|khám phá|room|phòng/i]
    ],
    "422:2351": [
      ["422:2450", "Cài đặt thông báo", /setting|cài đặt|more/i]
    ],
    "422:1423": [
      ["422:3245", "Mở thêm quyền thành viên", /more|menu|quyền/i]
    ],
    "422:2959": [
      ["422:4101", "Chỉnh sửa bộ kiểm tra thứ hai", /Card \/ Item 2/i]
    ],
    "422:1033": [
      ["422:300", "Mở xác nhận thoát bài", /back|exit|thoát|quit/i]
    ],
    "422:4516": [
      ["422:5566", "Điều chỉnh mục tiêu", /goal|mục tiêu|item|row/i]
    ]
  }[id] || [];
  for (const [target, label, pattern] of fallbackRoutes) {
    const hasNavigation = node => [...routeMap.values()].some(route =>
      route.view === nodeId(node) && route.action === "navigate");
    const routeNode = nodes.find(node => node.id !== id && pattern.test(node.n || "")
        && node.t !== "TEXT" && !hasNavigation(node))
      || nodes.find(node => node.id !== id && node.t !== "TEXT" && !hasNavigation(node))
      || nodes[0];
    if (routeNode && knownIds.has(target)) {
      routeMap.set(`${routeNode.id}|navigate|${target}`, {
        view: nodeId(routeNode), target, action: "navigate", label
      });
    }
  }
  return {
    id,
    name,
    module: moduleFor(id, name),
    layout: `screen_${resourceSuffix(id)}`,
    background: backgroundFor(root),
    kind: overlayIds.has(id) ? "dialog" : sheetIds.has(id) ? "sheet" : "page",
    routes: [...routeMap.values()],
    primary: visibleIds.has(id),
    designWidth: root.w,
    designHeight: root.h,
    parent: overlayIds.has(id) ? (id === extraGeometryId ? "422:2167" : "422:1033") : sheetIds.has(id) ? "422:2507" : ""
  };
}

const entries = [];
for (const screenId of visibleIds) {
  const file = path.join(geometryRoot, `${resourceSuffix(screenId)}.json`);
  const root = JSON.parse(fs.readFileSync(file, "utf8"));
  const panel = sheetIds.has(screenId) ? root.ch.find(node => /bottom sheet/i.test(node.n)) : overlayIds.has(screenId) ? root.ch.find(node => /hộp thoại/i.test(node.n)) : null;
  const source = panel || root;
  if (!registryOnly) {
    fs.writeFileSync(path.join(layoutRoot, `screen_${resourceSuffix(screenId)}.xml`), layoutFor(source, screenId));
  }
  const entry = registryEntry({ ...source, id: root.id, n: root.n });
  if (panel) {
    entry.background = source.c || "#ffffffff";
  }
  entries.push(entry);
}

const extraPath = path.join(geometryRoot, `${resourceSuffix(extraGeometryId)}.json`);
if (fs.existsSync(extraPath)) {
  const extraRoot = JSON.parse(fs.readFileSync(extraPath, "utf8"));
  if (!registryOnly) {
    fs.writeFileSync(path.join(layoutRoot, `screen_${resourceSuffix(extraGeometryId)}.xml`), layoutFor(extraRoot, extraGeometryId));
  }
  if (!visibleIds.has(extraGeometryId)) {
    entries.push(registryEntry(extraRoot));
  }
}

fs.writeFileSync(registryPath, `${JSON.stringify(entries, null, 2)}\n`);
console.log(JSON.stringify({ screens: entries.filter(entry => entry.primary).length, layouts: entries.length, routes: entries.reduce((total, entry) => total + entry.routes.length, 0), drawables: fs.readdirSync(drawableRoot).length }));
